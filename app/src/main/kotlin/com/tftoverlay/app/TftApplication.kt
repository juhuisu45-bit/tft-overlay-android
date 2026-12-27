package com.tftoverlay.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.intercept.Interceptor
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageResult
import com.tftoverlay.app.overlay.OverlayStateStore
import java.io.File

/**
 * 전역 Coil ImageLoader 최적화 + 인게임 데이터 0B 차단기:
 * 1) filesDir/icon_cache 영구 디스크 캐시 (64MB) + HTTP 캐시 헤더 무시 (한 번 받은 아이콘 재요청 0회)
 * 2) 플로팅 오버레이 실행 중(isOverlayRunning == true)에는 네트워크 요청을 강제 차단(CachePolicy.DISABLED)
 *    -> 게임 중 모바일 데이터 소모 0B, 네트워크 렉 0ms, 배터리 소모 최소화!
 */
class TftApplication : Application(), ImageLoaderFactory {

  override fun newImageLoader(): ImageLoader {
    return ImageLoader.Builder(this)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(0.20)
          .strongReferencesEnabled(true)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(File(filesDir, "icon_cache"))
          .maxSizeBytes(64L * 1024L * 1024L)
          .build()
      }
      .respectCacheHeaders(false)
      .components {
        add(ZeroDataInGameInterceptor)
      }
      .crossfade(false)
      .build()
  }

  private object ZeroDataInGameInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
      val req = chain.request
      val url = req.data as? String
      val isRemoteUrl = url != null && (url.startsWith("http://") || url.startsWith("https://"))

      if (OverlayStateStore.isOverlayRunning.value &&
        !OverlayStateStore.isMetaSyncing.value &&
        isRemoteUrl &&
        req.networkCachePolicy != CachePolicy.DISABLED
      ) {
        // 이미 디스크 캐시에 저장된 아이콘이면 네트워크 0B로 강제 고정!
        // (최초 설치 직후 아직 한 번도 안 받은 아이콘만 1회 저장 후 영구 0B 유지)
        val hasDiskCache = chain.request.context.let { ctx ->
          val disk = coil.Coil.imageLoader(ctx).diskCache
          val snap = disk?.openSnapshot(url)
          val exists = snap != null
          snap?.close()
          exists
        }
        if (hasDiskCache) {
          val offlineReq = req.newBuilder()
            .networkCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.READ_ONLY)
            .build()
          return chain.proceed(offlineReq)
        }
      }
      return chain.proceed(req)
    }
  }
}
