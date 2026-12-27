package com.tftoverlay.app.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import com.tftoverlay.app.data.OverlaySettings
import com.tftoverlay.app.data.ScreenScanResult

/**
 * 3단계 스마트 인식용 MediaProjection 화면 캡처 매니저.
 * 상점 5칸 ROI(관심 영역)를 추출해 슬롯 활성 상태 및 평균 휘도를 진단합니다.
 */
class ScreenCaptureManager(private val context: Context) {

  private var mediaProjection: MediaProjection? = null
  private var virtualDisplay: VirtualDisplay? = null
  private var imageReader: ImageReader? = null
  private val mainHandler = Handler(Looper.getMainLooper())

  private var captureWidth: Int = 720
  private var captureHeight: Int = 1280
  private var captureDensity: Int = 320

  fun startProjection(resultCode: Int, data: Intent): Boolean {
    stop()
    val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
    val projection = manager.getMediaProjection(resultCode, data) ?: return false

    val metrics = DisplayMetrics()
    val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    @Suppress("DEPRECATION")
    windowManager.defaultDisplay.getRealMetrics(metrics)

    // 배터리와 메모리를 아끼기 위해 1/2 스케일로 캡처
    captureWidth = (metrics.widthPixels / 2).coerceAtLeast(360)
    captureHeight = (metrics.heightPixels / 2).coerceAtLeast(360)
    captureDensity = metrics.densityDpi

    // Android 14+ 필수: createVirtualDisplay 전에 Callback 등록
    projection.registerCallback(object : MediaProjection.Callback() {
      override fun onStop() {
        stop()
        OverlayStateStore.setHasMediaProjection(false)
        OverlayStateStore.updateScanResult(
          ScreenScanResult(statusMessage = "화면 공유가 종료되었습니다. 다시 권한을 허용해주세요.")
        )
      }
    }, mainHandler)

    val reader = ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
    val display = projection.createVirtualDisplay(
      "TftOverlayCapture",
      captureWidth,
      captureHeight,
      captureDensity,
      DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
      reader.surface,
      null,
      mainHandler
    )

    mediaProjection = projection
    imageReader = reader
    virtualDisplay = display
    OverlayStateStore.setHasMediaProjection(true)
    OverlayStateStore.updateScanResult(
      ScreenScanResult(
        timestampMs = System.currentTimeMillis(),
        screenWidth = captureWidth * 2,
        screenHeight = captureHeight * 2,
        statusMessage = "화면 인식 준비 완료 (${captureWidth * 2}×${captureHeight * 2}) — 상점 스캔 가능"
      )
    )
    return true
  }

  fun captureAndAnalyzeShop(settings: OverlaySettings) {
    val reader = imageReader
    if (reader == null || mediaProjection == null) {
      OverlayStateStore.updateScanResult(
        ScreenScanResult(statusMessage = "화면 캡처 권한이 없습니다. 앱 메인에서 '화면 인식 권한'을 먼저 허용해주세요.")
      )
      return
    }

    val image = reader.acquireLatestImage()
    if (image == null) {
      OverlayStateStore.updateScanResult(
        ScreenScanResult(
          timestampMs = System.currentTimeMillis(),
          screenWidth = captureWidth * 2,
          screenHeight = captureHeight * 2,
          statusMessage = "프레임 대기 중입니다. 화면이 갱신된 뒤 한 번 더 스캔해 주세요."
        )
      )
      return
    }

    try {
      val plane = image.planes[0]
      val buffer = plane.buffer
      val pixelStride = plane.pixelStride
      val rowStride = plane.rowStride
      val rowPadding = rowStride - pixelStride * image.width

      val fullBitmap = Bitmap.createBitmap(
        image.width + rowPadding / pixelStride,
        image.height,
        Bitmap.Config.ARGB_8888
      )
      fullBitmap.copyPixelsFromBuffer(buffer)

      val roiLeft = (image.width * settings.shopRoiLeftRatio).toInt().coerceIn(0, image.width - 10)
      val roiRight = (image.width * settings.shopRoiRightRatio).toInt().coerceIn(roiLeft + 10, image.width)
      val roiTop = (image.height * settings.shopRoiTopRatio).toInt().coerceIn(0, image.height - 10)
      val roiBottom = (image.height * settings.shopRoiBottomRatio).toInt().coerceIn(roiTop + 10, image.height)

      val slotWidth = ((roiRight - roiLeft) / 5).coerceAtLeast(1)
      val lumaList = mutableListOf<Int>()
      val activeFlags = mutableListOf<Boolean>()

      for (slot in 0 until 5) {
        val sx = roiLeft + slot * slotWidth
        val ex = (sx + slotWidth).coerceAtMost(roiRight)
        var sumLuma = 0L
        var count = 0L
        val stepX = (slotWidth / 12).coerceAtLeast(1)
        val stepY = ((roiBottom - roiTop) / 12).coerceAtLeast(1)

        var y = roiTop
        while (y < roiBottom) {
          var x = sx
          while (x < ex) {
            val px = fullBitmap.getPixel(x, y)
            val luma = (0.299 * Color.red(px) + 0.587 * Color.green(px) + 0.114 * Color.blue(px)).toInt()
            sumLuma += luma
            count++
            x += stepX
          }
          y += stepY
        }

        val avg = if (count > 0) (sumLuma / count).toInt() else 0
        lumaList.add(avg)
        // TFT 상점에 기물 카드가 채워져 있을 때 일정 휘도 이상으로 활성화됨
        activeFlags.add(avg in 35..235)
      }

      fullBitmap.recycle()

      val activeCount = activeFlags.count { it }
      OverlayStateStore.updateScanResult(
        ScreenScanResult(
          timestampMs = System.currentTimeMillis(),
          screenWidth = image.width * 2,
          screenHeight = image.height * 2,
          slotAvgLuma = lumaList,
          activeSlotFlags = activeFlags,
          statusMessage = "스캔 완료 · 상점 ROI 5칸 분석됨 (카드 감지 $activeCount/5)"
        )
      )
    } catch (e: Exception) {
      OverlayStateStore.updateScanResult(
        ScreenScanResult(
          timestampMs = System.currentTimeMillis(),
          statusMessage = "스캔 오류: ${e.message ?: e.javaClass.simpleName}"
        )
      )
    } finally {
      image.close()
    }
  }

  fun stop() {
    virtualDisplay?.release()
    virtualDisplay = null
    imageReader?.close()
    imageReader = null
    mediaProjection?.stop()
    mediaProjection = null
  }
}
