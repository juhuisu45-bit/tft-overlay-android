package com.tftoverlay.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.tftoverlay.app.MainActivity
import com.tftoverlay.app.data.LocalPrefsStore
import com.tftoverlay.app.overlay.OverlayStateStore
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * 사용자가 갤러리에서 고른 사진을 앱 내부에 저장해
 * 1) 플로팅 오버레이 버블 아이콘 & 앱 상단 아이콘을 즉시 교체하고
 * 2) 갤럭시 홈 화면에 해당 사진으로 커스텀 바로가기 앱 아이콘을 생성합니다.
 */
object CustomIconManager {

  private const val ICON_FILE_NAME = "custom_overlay_icon.png"
  private const val TARGET_SIZE = 256

  fun getIconFile(context: Context): File = File(context.filesDir, ICON_FILE_NAME)

  fun savePickedImage(context: Context, uri: Uri): Result<String> {
    return runCatching {
      val rawBitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
          decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          decoder.isMutableRequired = true
        }
      } else {
        @Suppress("DEPRECATION")
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
          ?: error("이미지를 읽을 수 없습니다.")
      }

      // 중앙 정사각형 크롭 후 256x256으로 리사이즈
      val side = min(rawBitmap.width, rawBitmap.height)
      val x = (rawBitmap.width - side) / 2
      val y = (rawBitmap.height - side) / 2
      val square = Bitmap.createBitmap(rawBitmap, x, y, side, side)
      val scaled = Bitmap.createScaledBitmap(square, TARGET_SIZE, TARGET_SIZE, true)

      val outFile = getIconFile(context)
      FileOutputStream(outFile).use { fos ->
        scaled.compress(Bitmap.CompressFormat.PNG, 95, fos)
      }

      if (square != rawBitmap) square.recycle()
      if (scaled != square) scaled.recycle()
      rawBitmap.recycle()

      val version = LocalPrefsStore.saveCustomIconPath(context, outFile.absolutePath)
      OverlayStateStore.updateCustomIcon(outFile.absolutePath, version)
      outFile.absolutePath
    }
  }

  fun resetToDefault(context: Context) {
    val file = getIconFile(context)
    if (file.exists()) file.delete()
    val version = LocalPrefsStore.saveCustomIconPath(context, null)
    OverlayStateStore.updateCustomIcon(null, version)
  }

  /**
   * 안드로이드 공식 Pinned Shortcut API를 사용해
   * 사용자가 고른 사진 그대로 갤럭시 홈 화면에 앱 아이콘을 생성합니다.
   */
  fun pinCustomHomeScreenIcon(context: Context, label: String = "롤체 오버레이"): Pair<Boolean, String> {
    if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
      return false to "현재 런처에서 홈 화면 아이콘 추가를 지원하지 않습니다."
    }
    val file = getIconFile(context)
    if (!file.exists()) {
      return false to "먼저 갤러리에서 사진을 선택해 주세요."
    }
    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
      ?: return false to "저장된 아이콘 이미지를 불러올 수 없습니다."

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      action = Intent.ACTION_MAIN
      addCategory(Intent.CATEGORY_LAUNCHER)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val shortcutId = "tft_overlay_custom_${System.currentTimeMillis()}"
    val shortcut = ShortcutInfoCompat.Builder(context, shortcutId)
      .setShortLabel(label)
      .setLongLabel(label)
      .setIcon(IconCompat.createWithAdaptiveBitmap(bitmap))
      .setIntent(launchIntent)
      .build()

    val requested = ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    return if (requested) {
      true to "홈 화면 추가 팝업을 띄웠습니다. '추가'를 누르면 해당 사진이 홈 화면 아이콘으로 생성됩니다!"
    } else {
      false to "홈 화면 아이콘 추가 요청에 실패했습니다."
    }
  }
}
