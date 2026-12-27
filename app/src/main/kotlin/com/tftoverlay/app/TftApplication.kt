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
      // 오버레이가 켜져 있을 때는 로컬 파일이 아닌 원격 URL에 대해 네트워크 통신 완전 차단!
      val isRemoteUrl = (req.data as? String)?.let {
        it.startsWith("http://") || it.startsWith("https://")
      } == true

      if (OverlayStateStore.isOverlayRunning.value &&
        !OverlayStateStore.isMetaSyncing.value &&
        isRemoteUrl &&
        req.networkCachePolicy != CachePolicy.DISABLED
      ) {
        val offlineReq = req.newBuilder()
          .networkCachePolicy(CachePolicy.DISABLED)
          .diskCachePolicy(CachePolicy.READ_ONLY)
          .build()
        return chain.proceed(offlineReq)
      }
      return chain.proceed(req)
    }
  }
}
