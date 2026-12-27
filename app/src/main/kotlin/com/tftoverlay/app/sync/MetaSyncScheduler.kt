package com.tftoverlay.app.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * 매일 밤 12시(00:00) Wi-Fi 또는 인터넷 연결 시 자동 메타 업데이트를 예약하는 WorkManager 스케줄러.
 */
object MetaSyncScheduler {
  private const val UNIQUE_MIDNIGHT_WORK = "tft_midnight_meta_sync"

  fun calculateDelayMillisUntilMidnight(now: LocalDateTime = LocalDateTime.now()): Long {
    val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
    return Duration.between(now, nextMidnight).toMillis().coerceAtLeast(60_000L)
  }

  fun nextMidnightDisplayLabel(now: LocalDateTime = LocalDateTime.now()): String {
    val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
    val fmt = DateTimeFormatter.ofPattern("MM/dd 00:00")
    return nextMidnight.format(fmt)
  }

  fun applySchedule(context: Context, enabled: Boolean, wifiOnly: Boolean) {
    val wm = WorkManager.getInstance(context.applicationContext)
    if (!enabled) {
      wm.cancelUniqueWork(UNIQUE_MIDNIGHT_WORK)
      return
    }

    val constraints = Constraints.Builder()
      .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
      .build()

    val initialDelayMs = calculateDelayMillisUntilMidnight()

    val request = PeriodicWorkRequestBuilder<MetaSyncWorker>(24, TimeUnit.HOURS)
      .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
      .setConstraints(constraints)
      .build()

    wm.enqueueUniquePeriodicWork(
      UNIQUE_MIDNIGHT_WORK,
      ExistingPeriodicWorkPolicy.UPDATE,
      request
    )
  }

  fun triggerImmediateSync(context: Context, wifiOnly: Boolean) {
    val wm = WorkManager.getInstance(context.applicationContext)
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
      .build()
    val req = OneTimeWorkRequestBuilder<MetaSyncWorker>()
      .setConstraints(constraints)
      .build()
    wm.enqueue(req)
  }
}
