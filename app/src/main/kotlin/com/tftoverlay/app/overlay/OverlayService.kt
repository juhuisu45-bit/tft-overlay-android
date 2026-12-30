package com.tftoverlay.app.overlay

import android.animation.ValueAnimator
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.tftoverlay.app.MainActivity
import com.tftoverlay.app.R
import com.tftoverlay.app.ui.overlay.DismissZoneContent
import com.tftoverlay.app.ui.overlay.FloatingBubbleContent
import com.tftoverlay.app.ui.overlay.OverlayLayoutPolicy
import com.tftoverlay.app.ui.overlay.OverlayPanelContent
import com.tftoverlay.app.ui.theme.TFTOverlayTheme
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class OverlayService : Service() {

  companion object {
    const val ACTION_START = "com.tftoverlay.app.action.START"
    const val ACTION_STOP = "com.tftoverlay.app.action.STOP"
    const val ACTION_START_PROJECTION = "com.tftoverlay.app.action.START_PROJECTION"
    const val ACTION_TRIGGER_SCAN = "com.tftoverlay.app.action.TRIGGER_SCAN"

    const val EXTRA_RESULT_CODE = "extra_result_code"
    const val EXTRA_RESULT_DATA = "extra_result_data"

    private const val CHANNEL_ID = "tft_overlay_channel"
    private const val NOTIFICATION_ID = 1001

    fun startOverlay(context: Context) {
      val intent = Intent(context, OverlayService::class.java).apply { action = ACTION_START }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }

    fun stopOverlay(context: Context) {
      val intent = Intent(context, OverlayService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }

    fun startMediaProjection(context: Context, resultCode: Int, data: Intent) {
      val intent = Intent(context, OverlayService::class.java).apply {
        action = ACTION_START_PROJECTION
        putExtra(EXTRA_RESULT_CODE, resultCode)
        putExtra(EXTRA_RESULT_DATA, data)
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
      } else {
        context.startService(intent)
      }
    }
  }

  private lateinit var windowManager: WindowManager
  private var overlayView: ComposeView? = null
  private var dismissZoneView: ComposeView? = null
  private var layoutParams: WindowManager.LayoutParams? = null
  private var lifecycleOwner: OverlayLifecycleOwner? = null
  private var captureManager: ScreenCaptureManager? = null
  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private var bubbleX = 12
  private var bubbleY = 260
  private var panelX = 8
  private var panelY = 140
  private var snapAnimator: ValueAnimator? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    OverlayStateStore.initFromPrefs(this)
    windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    captureManager = ScreenCaptureManager(this)
    createNotificationChannel()
    startForegroundCompat(withMediaProjection = false)
    setupOverlayWindow()
    OverlayStateStore.setOverlayRunning(true)

    serviceScope.launch {
      combine(
        OverlayStateStore.isExpanded,
        OverlayStateStore.selectedTab,
        OverlayStateStore.expandedDeckId.map { it != null },
        OverlayStateStore.isBuilderExpanded,
        OverlayStateStore.settings.map { it.panelSize }
      ) { expanded, tab, hasDeck, builderOpen, panelSize ->
        listOf(expanded, tab, hasDeck, builderOpen, panelSize)
      }
        .distinctUntilChanged()
        .collect { state ->
          val expanded = state[0] as Boolean
          updateWindowMode(expanded)
        }
    }

    serviceScope.launch {
      OverlayStateStore.isDraggingBubble.collect { dragging ->
        updateDismissZoneVisibility(dragging)
      }
    }
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    updateWindowMode(OverlayStateStore.isExpanded.value)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_START_PROJECTION -> {
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        @Suppress("DEPRECATION")
        val data: Intent? = intent.getParcelableExtra(EXTRA_RESULT_DATA)
        if (resultCode == Activity.RESULT_OK && data != null) {
          startForegroundCompat(withMediaProjection = true)
          captureManager?.startProjection(resultCode, data)
        }
      }
      ACTION_TRIGGER_SCAN -> {
        captureManager?.captureAndAnalyzeShop(OverlayStateStore.settings.value)
      }
    }
    return START_STICKY
  }

  private fun startForegroundCompat(withMediaProjection: Boolean) {
    val notification = buildNotification(withMediaProjection)
    val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      if (withMediaProjection) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
      } else {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
      }
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && withMediaProjection) {
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
    } else {
      0
    }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        "롤체 오버레이 실행 중",
        NotificationManager.IMPORTANCE_LOW
      ).apply {
        description = "게임 위에 롤체 오버레이를 유지합니다."
      }
      val nm = getSystemService(NotificationManager::class.java)
      nm.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(withMediaProjection: Boolean): Notification {
    val openIntent = PendingIntent.getActivity(
      this,
      0,
      Intent(this, MainActivity::class.java),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val stopIntent = PendingIntent.getService(
      this,
      1,
      Intent(this, OverlayService::class.java).apply { action = ACTION_STOP },
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val statusText = if (withMediaProjection) {
      "플로팅 오버레이 + 화면 인식 활성화됨"
    } else {
      "게임 위 플로팅 버블이 실행 중입니다"
    }
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle("롤체 오버레이")
      .setContentText(statusText)
      .setOngoing(true)
      .setContentIntent(openIntent)
      .addAction(0, "오버레이 끄기", stopIntent)
      .build()
  }

  private fun setupOverlayWindow() {
    val owner = OverlayLifecycleOwner().also { it.onCreate() }
    lifecycleOwner = owner

    val params = WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
      PixelFormat.TRANSLUCENT
    ).apply {
      gravity = Gravity.TOP or Gravity.START
      x = bubbleX
      y = bubbleY
    }
    layoutParams = params

    val composeView = ComposeView(this).apply {
      setViewTreeLifecycleOwner(owner)
      setViewTreeViewModelStoreOwner(owner)
      setViewTreeSavedStateRegistryOwner(owner)

      // 설정에서 '바깥 터치 시 자동 접기'를 켠 경우에만 오버레이 바깥 터치 시 아이콘으로 축소 (기본값 OFF = 창 유지)
      setOnTouchListener { _, event ->
        if (event.action == MotionEvent.ACTION_OUTSIDE &&
          OverlayStateStore.isExpanded.value &&
          OverlayStateStore.settings.value.collapseOnOutsideTouch
        ) {
          OverlayStateStore.setExpanded(false)
        }
        false
      }

      setContent {
        TFTOverlayTheme {
          val expanded by OverlayStateStore.isExpanded.collectAsState()
          val pinnedDeckId by OverlayStateStore.pinnedDeckId.collectAsState()
          val settings by OverlayStateStore.settings.collectAsState()
          val hasProjection by OverlayStateStore.hasMediaProjection.collectAsState()
          val scanResult by OverlayStateStore.scanResult.collectAsState()
          val customIconPath by OverlayStateStore.customIconPath.collectAsState()
          val customIconVersion by OverlayStateStore.customIconVersion.collectAsState()

          if (!expanded) {
            FloatingBubbleContent(
              pinnedDeckId = pinnedDeckId,
              settings = settings,
              customIconPath = customIconPath,
              customIconVersion = customIconVersion,
              onTap = { OverlayStateStore.setExpanded(true) },
              onDragStart = { OverlayStateStore.setDraggingBubble(true) },
              onDragEnd = { handleBubbleDragEnd() },
              onDragBy = { dx, dy -> moveOverlayBy(dx, dy, isPanel = false) }
            )
          } else {
            OverlayPanelContent(
              pinnedDeckId = pinnedDeckId,
              settings = settings,
              hasMediaProjection = hasProjection,
              scanResult = scanResult,
              onCollapse = { OverlayStateStore.setExpanded(false) },
              onCloseOverlay = { stopSelf() },
              onTogglePin = { OverlayStateStore.togglePinnedDeck(it) },
              onOpacityChange = { OverlayStateStore.updateOpacity(it, this@OverlayService) },
              onShopRoiChange = { top, bottom -> OverlayStateStore.updateShopRoi(top, bottom) },
              onTriggerScan = {
                captureManager?.captureAndAnalyzeShop(OverlayStateStore.settings.value)
              },
              onRequestProjection = {
                val mainIntent = Intent(this@OverlayService, MainActivity::class.java).apply {
                  addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(mainIntent)
                OverlayStateStore.setExpanded(false)
              },
              onDragBy = { dx, dy -> moveOverlayBy(dx, dy, isPanel = true) }
            )
          }
        }
      }
    }

    overlayView = composeView
    windowManager.addView(composeView, params)
  }

  private fun updateWindowMode(expanded: Boolean) {
    val view = overlayView ?: return
    val params = layoutParams ?: return
    val (screenW, screenH) = getScreenDimensions()
    val density = resources.displayMetrics.density
    val screenWDp = (screenW / density).toInt().coerceAtLeast(320)
    val screenHDp = (screenH / density).toInt().coerceAtLeast(320)
    val isLandscape = OverlayLayoutPolicy.isLandscape(screenWDp, screenHDp)
    if (expanded) {
      // 확장 패널 크기는 플로팅 위젯 아이콘 크기(bubbleSizeDp)와 완전히 분리!
      // 가로 배치툴 펼침 시 4x7 배치도가 한눈에 들어오도록 폭을 확보하고 화면 밖으로 잘리지 않게 자동 보정
      val panelSize = OverlayStateStore.settings.value.panelSize
      val selectedTab = OverlayStateStore.selectedTab.value
      val hasActiveDeck = OverlayStateStore.expandedDeckId.value != null
      val isBuilderOpen = selectedTab == 0 && hasActiveDeck && OverlayStateStore.isBuilderExpanded.value
      val finalWidthDp = OverlayLayoutPolicy.panelWidthDp(
        screenWidthDp = screenWDp,
        screenHeightDp = screenHDp,
        panelSize = panelSize,
        isBuilderOpen = isBuilderOpen
      )
      val expectedHeightDp = OverlayLayoutPolicy.expectedPanelHeightDp(
        screenWidthDp = screenWDp,
        screenHeightDp = screenHDp,
        panelSize = panelSize,
        selectedTab = selectedTab,
        hasActiveDeck = hasActiveDeck,
        isBuilderOpen = isBuilderOpen
      )
      val finalW = minOf((finalWidthDp * density).toInt(), screenW)
      val expectedH = minOf((expectedHeightDp * density).toInt(), screenH)
      val edgeMarginPx = if (isLandscape) (4 * density).toInt() else 0
      val (clampedX, clampedY) = OverlayLayoutPolicy.clampedPanelOrigin(
        xPx = panelX,
        yPx = panelY,
        panelWidthPx = finalW,
        panelHeightPx = expectedH,
        screenWidthPx = screenW,
        screenHeightPx = screenH,
        topMarginPx = edgeMarginPx,
        bottomMarginPx = edgeMarginPx
      )
      params.width = finalW
      params.height = WindowManager.LayoutParams.WRAP_CONTENT
      params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
      params.x = clampedX
      params.y = clampedY
      panelX = params.x
      panelY = params.y
    } else {
      val bubblePx = (OverlayStateStore.settings.value.bubbleSizeDp * density).toInt()
      params.width = WindowManager.LayoutParams.WRAP_CONTENT
      params.height = WindowManager.LayoutParams.WRAP_CONTENT
      params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
      params.x = bubbleX.coerceIn(0, (screenW - bubblePx).coerceAtLeast(0))
      params.y = bubbleY.coerceIn(0, (screenH - bubblePx).coerceAtLeast(0))
      bubbleX = params.x
      bubbleY = params.y
    }
    try {
      windowManager.updateViewLayout(view, params)
    } catch (_: Exception) {
    }
  }

  private fun getScreenDimensions(): Pair<Int, Int> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.currentWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      val dm = android.util.DisplayMetrics()
      @Suppress("DEPRECATION")
      windowManager.defaultDisplay.getRealMetrics(dm)
      dm.widthPixels to dm.heightPixels
    }
  }

  private fun updateDismissZoneVisibility(show: Boolean) {
    if (show) {
      if (dismissZoneView != null) return
      val owner = lifecycleOwner ?: return
      val density = resources.displayMetrics.density
      val dismissParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT
      ).apply {
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        y = (28 * density).toInt()
      }

      val view = ComposeView(this).apply {
        setViewTreeLifecycleOwner(owner)
        setViewTreeViewModelStoreOwner(owner)
        setViewTreeSavedStateRegistryOwner(owner)
        setContent {
          TFTOverlayTheme {
            val hovering by OverlayStateStore.isHoveringDismiss.collectAsState()
            DismissZoneContent(isHovering = hovering)
          }
        }
      }
      dismissZoneView = view
      try {
        windowManager.addView(view, dismissParams)
      } catch (_: Exception) {
        dismissZoneView = null
      }
    } else {
      dismissZoneView?.let { v ->
        try {
          windowManager.removeView(v)
        } catch (_: Exception) {
        }
      }
      dismissZoneView = null
    }
  }

  private fun handleBubbleDragEnd() {
    val shouldClose = OverlayStateStore.isHoveringDismiss.value
    OverlayStateStore.setDraggingBubble(false)
    if (shouldClose) {
      stopSelf()
      return
    }
    if (OverlayStateStore.settings.value.edgeSnapEnabled && !OverlayStateStore.isExpanded.value) {
      snapBubbleToNearestEdge()
    }
  }

  /**
   * 위젯을 놓았을 때 화면 좌/우 가장자리 중 가까운 쪽으로 자석처럼 부드럽게 스냅.
   */
  private fun snapBubbleToNearestEdge() {
    val view = overlayView ?: return
    val params = layoutParams ?: return
    val (screenW, _) = getScreenDimensions()
    val density = resources.displayMetrics.density
    val bubblePx = (OverlayStateStore.settings.value.bubbleSizeDp * density).toInt()
    val marginPx = (4 * density).toInt()
    val startX = params.x
    val targetX = if (startX + bubblePx / 2 < screenW / 2) {
      marginPx
    } else {
      (screenW - bubblePx - marginPx).coerceAtLeast(marginPx)
    }
    if (startX == targetX) return

    snapAnimator?.cancel()
    snapAnimator = ValueAnimator.ofInt(startX, targetX).apply {
      duration = 180L
      interpolator = DecelerateInterpolator()
      addUpdateListener { anim ->
        if (OverlayStateStore.isExpanded.value) {
          cancel()
          return@addUpdateListener
        }
        val xVal = anim.animatedValue as Int
        params.x = xVal
        bubbleX = xVal
        try {
          windowManager.updateViewLayout(view, params)
        } catch (_: Exception) {
        }
      }
      start()
    }
  }

  private fun moveOverlayBy(dx: Float, dy: Float, isPanel: Boolean) {
    val view = overlayView ?: return
    val params = layoutParams ?: return
    if (!isPanel) snapAnimator?.cancel()
    val (screenW, screenH) = getScreenDimensions()
    val density = resources.displayMetrics.density

    params.x += dx.toInt()
    params.y += dy.toInt()
    if (isPanel) {
      val curW = if (params.width > 0) params.width else (360 * density).toInt()
      params.x = params.x.coerceIn(0, (screenW - curW).coerceAtLeast(0))
      params.y = params.y.coerceIn(0, (screenH - (120 * density).toInt()).coerceAtLeast(0))
      panelX = params.x
      panelY = params.y
    } else {
      val bubblePx = (OverlayStateStore.settings.value.bubbleSizeDp * density).toInt()
      params.x = params.x.coerceIn(0, (screenW - bubblePx).coerceAtLeast(0))
      params.y = params.y.coerceIn(0, (screenH - bubblePx).coerceAtLeast(0))
      bubbleX = params.x
      bubbleY = params.y

      // 하단 '드래그해서 종료' 카드 영역 진입 여부 판정
      val centerX = bubbleX + bubblePx / 2
      val centerY = bubbleY + bubblePx / 2
      val overDismiss = abs(centerX - screenW / 2) < (screenW * 0.42f) &&
        centerY > screenH - (180 * density)
      OverlayStateStore.setHoveringDismiss(overDismiss)
    }
    try {
      windowManager.updateViewLayout(view, params)
    } catch (_: Exception) {
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    snapAnimator?.cancel()
    snapAnimator = null
    OverlayStateStore.setOverlayRunning(false)
    OverlayStateStore.setHasMediaProjection(false)
    captureManager?.stop()
    captureManager = null
    dismissZoneView?.let { v ->
      try {
        windowManager.removeView(v)
      } catch (_: Exception) {
      }
    }
    dismissZoneView = null
    overlayView?.let { view ->
      try {
        windowManager.removeView(view)
      } catch (_: Exception) {
      }
    }
    overlayView = null
    lifecycleOwner?.onDestroy()
    lifecycleOwner = null
    serviceScope.cancel()
  }
}
