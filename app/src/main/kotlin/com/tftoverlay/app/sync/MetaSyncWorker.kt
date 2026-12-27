package com.tftoverlay.app.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.tftoverlay.app.data.LocalPrefsStore
import com.tftoverlay.app.data.TftRepository
import com.tftoverlay.app.overlay.OverlayStateStore

/**
 * 밤 12시 예약 또는 수동 실행 시 백그라운드에서 최신 패치·메타 데이터를 동기화하는 Worker.
 */
class MetaSyncWorker(
  appContext: Context,
  params: WorkerParameters
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val currentConfig = LocalPrefsStore.loadAutoSyncConfig(applicationContext)
    OverlayStateStore.setMetaSyncing(true)

    val updatedConfig = TftRepository.performFullMetaSync(
      context = applicationContext,
      currentConfig = currentConfig,
      isAutoTrigger = true
    )

    LocalPrefsStore.saveAutoSyncConfig(applicationContext, updatedConfig)
    OverlayStateStore.updateAutoSyncConfig(updatedConfig)
    OverlayStateStore.setMetaSyncing(false)
    OverlayStateStore.bumpDeckDataVersion()

    return Result.success()
  }
}
