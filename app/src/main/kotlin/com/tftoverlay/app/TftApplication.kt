package com.tftoverlay.app

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.annotation.ExperimentalCoilApi
import coil.disk.DiskCache
import coil.intercept.Interceptor
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageResult
import coil.request.SuccessResult
import com.tftoverlay.app.overlay.OverlayStateStore
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * 전역 Coil ImageLoader 최적화 + 인게임 데이터 0B 차단기:
 * 1) filesDir/icon_cache 영구 디스크 캐시 (64MB) + HTTP 캐시 헤더 무시
 * 2) 메모리 캐시 25% + RGB_565 기본 디코딩으로 스크롤 시 GPU 업로드 2배 가속
 * 3) 락-프리 RAM Set으로 이미 캐시된 URL을 디스크 락 없이 O(1) 판별 -> 스크롤 잔렉 제거
 * 4) 오버레이 실행 중(업데이트 제외) 캐시된 아이콘은 네트워크 0B 강제 고정
 */
class TftApplication : Application(), ImageLoaderFactory {

  override fun newImageLoader(): ImageLoader {
    return ImageLoader.Builder(this)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(0.25)
          .strongReferencesEnabled(true)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(File(filesDir, "icon_cache"))
          .maxSizeBytes(64L * 1024L * 1024L)
          .build()
      }
      .bitmapConfig(Bitmap.Config.RGB_565)
      .allowHardware(true)
      .respectCacheHeaders(false)
      .components {
        add(ZeroDataInGameInterceptor)
      }
      .crossfade(false)
      .build()
  }

  private object ZeroDataInGameInterceptor : Interceptor {
    private val knownCachedUrls = ConcurrentHashMap.newKeySet<String>()

    @OptIn(ExperimentalCoilApi::class)
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
      val req = chain.request
      val url = req.data as? String
      val isRemoteUrl = url != null && (url.startsWith("http://") || url.startsWith("https://"))

      if (OverlayStateStore.isOverlayRunning.value &&
        !OverlayStateStore.isMetaSyncing.value &&
        isRemoteUrl &&
        req.networkCachePolicy != CachePolicy.DISABLED
      ) {
        val isCached = if (knownCachedUrls.contains(url)) {
          true
        } else {
          val disk = coil.Coil.imageLoader(req.context).diskCache
          val snap = disk?.openSnapshot(url)
          val exists = snap != null
          snap?.close()
          if (exists) knownCachedUrls.add(url)
          exists
        }

        if (isCached) {
          val offlineReq = req.newBuilder()
            .networkCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.READ_ONLY)
            .build()
          return chain.proceed(offlineReq)
        }
      }

      val result = chain.proceed(req)
      if (isRemoteUrl && result is SuccessResult) {
        knownCachedUrls.add(url)
      }
      return result
    }
  }
}
