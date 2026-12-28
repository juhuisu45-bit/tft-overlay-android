package com.tftoverlay.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.tftoverlay.app.data.LocalPrefsStore
import com.tftoverlay.app.data.TftRepository
import com.tftoverlay.app.overlay.OverlayService
import com.tftoverlay.app.overlay.OverlayStateStore
import com.tftoverlay.app.sync.MetaSyncScheduler
import com.tftoverlay.app.ui.main.DashboardScreen
import com.tftoverlay.app.ui.theme.TFTOverlayTheme
import com.tftoverlay.app.util.CustomIconManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val hasOverlayPermissionState = mutableStateOf(false)
  private val hasNotificationPermissionState = mutableStateOf(true)
  private var lastFreshnessCheckMs = 0L

  private val notificationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasNotificationPermissionState.value = granted
  }

  private val mediaProjectionLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
  ) { result ->
    val data = result.data
    if (result.resultCode == Activity.RESULT_OK && data != null) {
      if (!OverlayStateStore.isOverlayRunning.value && Settings.canDrawOverlays(this)) {
        OverlayService.startOverlay(this)
      }
      OverlayService.startMediaProjection(this, result.resultCode, data)
    }
  }

  private val pickIconImageLauncher = registerForActivityResult(
    ActivityResultContracts.GetContent()
  ) { uri: Uri? ->
    if (uri != null) {
      val result = CustomIconManager.savePickedImage(this, uri)
      if (result.isSuccess) {
        Toast.makeText(this, "아이콘 사진이 적용되었습니다! '홈 아이콘 추가'로 홈 화면 아이콘도 만들 수 있어요.", Toast.LENGTH_LONG).show()
      } else {
        Toast.makeText(this, "사진 적용 실패: ${result.exceptionOrNull()?.message}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // 저장된 설정·캐시 로드 및 밤 12시 자동 업데이트 스케줄 등록
    OverlayStateStore.initFromPrefs(this)
    val syncConfig = LocalPrefsStore.loadAutoSyncConfig(this)
    MetaSyncScheduler.applySchedule(this, syncConfig.enabled, syncConfig.wifiOnly)
    // 자정이 지났는데(절전 모드 등으로) 오늘 아직 동기화 안 됐으면 자동으로 즉시 보완 동기화
    val todayIso = java.time.LocalDate.now().toString()
    if (syncConfig.enabled && syncConfig.lastSyncedDate != todayIso) {
      MetaSyncScheduler.triggerImmediateSync(this, syncConfig.wifiOnly)
    }
    refreshPermissions()

    setContent {
      TFTOverlayTheme {
        DashboardScreen(
          hasOverlayPermission = hasOverlayPermissionState.value,
          hasNotificationPermission = hasNotificationPermissionState.value,
          onRequestOverlayPermission = { openOverlayPermissionSettings() },
          onRequestNotificationPermission = { requestNotificationPermission() },
          onRequestMediaProjection = { requestMediaProjection() },
          onToggleOverlay = {
            if (OverlayStateStore.isOverlayRunning.value) {
              OverlayService.stopOverlay(this)
            } else {
              OverlayService.startOverlay(this)
            }
          },
          onLaunchTftWithOverlay = { launchTftMobileWithOverlay() },
          onTriggerScan = {
            val intent = Intent(this, OverlayService::class.java).apply {
              action = OverlayService.ACTION_TRIGGER_SCAN
            }
            startService(intent)
          },
          onPickCustomIcon = {
            pickIconImageLauncher.launch("image/*")
          },
          onPinHomeScreenIcon = {
            val (_, msg) = CustomIconManager.pinCustomHomeScreenIcon(this)
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
          },
          onResetCustomIcon = {
            CustomIconManager.resetToDefault(this)
            Toast.makeText(this, "기본 아이콘으로 복원되었습니다.", Toast.LENGTH_SHORT).show()
          }
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    refreshPermissions()
    checkRemoteMetaFreshnessIfIdle()
  }

  /**
   * 오버레이가 꺼져 있는 메인 화면 진입 시에만 GitHub에 PC가 새로 올린 메타가 있는지 초경량(ETag) 확인.
   * 인게임(오버레이 실행 중)에는 절대 네트워크를 쓰지 않습니다(0B 유지).
   */
  private fun checkRemoteMetaFreshnessIfIdle() {
    if (OverlayStateStore.isOverlayRunning.value || OverlayStateStore.isMetaSyncing.value) return
    val now = System.currentTimeMillis()
    if (now - lastFreshnessCheckMs < 5 * 60 * 1000L) return
    val syncConfig = LocalPrefsStore.loadAutoSyncConfig(this)
    if (!syncConfig.enabled) return
    if (syncConfig.wifiOnly && !isOnWifi()) return

    lastFreshnessCheckMs = now
    lifecycleScope.launch {
      OverlayStateStore.setMetaSyncing(true)
      try {
        val updated = TftRepository.syncIfRemoteMetaNewer(this@MainActivity, syncConfig)
        if (updated != null) {
          LocalPrefsStore.saveAutoSyncConfig(this@MainActivity, updated)
          OverlayStateStore.updateAutoSyncConfig(updated)
          OverlayStateStore.bumpDeckDataVersion()
          Toast.makeText(this@MainActivity, "최신 추천 덱 메타가 자동 반영되었습니다!", Toast.LENGTH_SHORT).show()
        }
      } finally {
        OverlayStateStore.setMetaSyncing(false)
      }
    }
  }

  private fun isOnWifi(): Boolean {
    val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val active = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
  }

  private fun refreshPermissions() {
    hasOverlayPermissionState.value = Settings.canDrawOverlays(this)
    hasNotificationPermissionState.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  private fun openOverlayPermissionSettings() {
    val intent = Intent(
      Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
      Uri.parse("package:$packageName")
    )
    startActivity(intent)
  }

  private fun requestNotificationPermission() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      hasNotificationPermissionState.value = true
    }
  }

  private fun launchTftMobileWithOverlay() {
    if (!Settings.canDrawOverlays(this)) {
      openOverlayPermissionSettings()
      return
    }
    if (!OverlayStateStore.isOverlayRunning.value) {
      OverlayService.startOverlay(this)
    }
    val candidates = listOf(
      "com.riotgames.league.teamfighttactics",
      "com.riotgames.league.teamfighttacticsvn",
      "com.riotgames.league.teamfighttacticstw"
    )
    val launchIntent = candidates.firstNotNullOfOrNull { pkg ->
      packageManager.getLaunchIntentForPackage(pkg)
    }
    if (launchIntent != null) {
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      startActivity(launchIntent)
    } else {
      Toast.makeText(
        this,
        "오버레이를 켰습니다! 롤체 모바일 앱을 직접 열어주세요.",
        Toast.LENGTH_LONG
      ).show()
    }
  }

  private fun requestMediaProjection() {
    if (!Settings.canDrawOverlays(this)) {
      openOverlayPermissionSettings()
      return
    }
    val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
  }
}
