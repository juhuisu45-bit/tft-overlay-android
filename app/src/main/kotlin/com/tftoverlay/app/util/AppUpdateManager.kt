package com.tftoverlay.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
  val hasUpdate: Boolean = false,
  val currentVersion: String = "1.0.3",
  val latestVersion: String = "1.0.3",
  val apkDownloadUrl: String? = null,
  val releaseNotes: String = "",
  val statusMessage: String = ""
)

/**
 * GitHub Releases 최신 APK 자동 확인 · 다운로드 · 안드로이드 설치 창 실행 매니저.
 */
object AppUpdateManager {
  private const val DEFAULT_GITHUB_REPO = "juhuisu45-bit/tft-overlay-android"
  private val json = Json { ignoreUnknownKeys = true }

  fun getInstalledVersionName(context: Context): String {
    return try {
      val info = context.packageManager.getPackageInfo(context.packageName, 0)
      info.versionName ?: "1.0.0"
    } catch (_: Exception) {
      "1.0.0"
    }
  }

  /**
   * "v1.0.3" > "1.0.2" 시맨틱 버전 비교.
   */
  fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
    val latestParts = latestTag.trim().removePrefix("v").removePrefix("V")
      .split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    val currParts = currentVersion.trim().removePrefix("v").removePrefix("V")
      .split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
    val len = maxOf(latestParts.size, currParts.size)
    for (i in 0 until len) {
      val l = latestParts.getOrElse(i) { 0 }
      val c = currParts.getOrElse(i) { 0 }
      if (l != c) return l > c
    }
    return false
  }

  /**
   * remoteMetaUrl(예: raw.githubusercontent.com/아이디/저장소/...)에서 GitHub 저장소(아이디/저장소)를 추출.
   */
  fun extractGithubRepo(remoteMetaUrl: String): String {
    val trimmed = remoteMetaUrl.trim()
    val rawPrefix = "https://raw.githubusercontent.com/"
    if (trimmed.startsWith(rawPrefix)) {
      val parts = trimmed.removePrefix(rawPrefix).split("/")
      if (parts.size >= 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
        return "${parts[0]}/${parts[1]}"
      }
    }
    val ghPrefix = "https://github.com/"
    if (trimmed.startsWith(ghPrefix)) {
      val parts = trimmed.removePrefix(ghPrefix).split("/")
      if (parts.size >= 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
        return "${parts[0]}/${parts[1]}"
      }
    }
    return DEFAULT_GITHUB_REPO
  }

  suspend fun checkLatestRelease(context: Context, remoteMetaUrl: String): AppUpdateInfo = withContext(Dispatchers.IO) {
    val currentVer = getInstalledVersionName(context)
    val repo = extractGithubRepo(remoteMetaUrl)
    try {
      val url = URL("https://api.github.com/repos/$repo/releases/latest")
      val conn = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000
        readTimeout = 10000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "TFTOverlayAndroid/$currentVer")
      }
      if (conn.responseCode != HttpURLConnection.HTTP_OK) {
        return@withContext AppUpdateInfo(
          hasUpdate = false,
          currentVersion = currentVer,
          latestVersion = currentVer,
          statusMessage = "앱 최신 버전 확인 실패 (HTTP ${conn.responseCode})"
        )
      }
      val body = conn.inputStream.bufferedReader().use { it.readText() }
      val root = json.parseToJsonElement(body).jsonObject
      val tagName = root["tag_name"]?.jsonPrimitive?.content ?: currentVer
      val notes = root["body"]?.jsonPrimitive?.content ?: ""
      val assets = root["assets"]?.jsonArray
      val apkUrl = assets?.firstNotNullOfOrNull { el ->
        val obj = el.jsonObject
        val name = obj["name"]?.jsonPrimitive?.content ?: ""
        if (name.endsWith(".apk", ignoreCase = true)) {
          obj["browser_download_url"]?.jsonPrimitive?.content
        } else null
      }

      val hasNewer = apkUrl != null && isNewerVersion(tagName, currentVer)
      AppUpdateInfo(
        hasUpdate = hasNewer,
        currentVersion = currentVer,
        latestVersion = tagName.removePrefix("v"),
        apkDownloadUrl = apkUrl,
        releaseNotes = notes,
        statusMessage = if (hasNewer) {
          "새 앱 버전 v${tagName.removePrefix("v")} 발견! 자동 다운로드를 시작합니다..."
        } else {
          "앱 최신 버전 사용 중 (v$currentVer)"
        }
      )
    } catch (e: Exception) {
      AppUpdateInfo(
        hasUpdate = false,
        currentVersion = currentVer,
        latestVersion = currentVer,
        statusMessage = "앱 버전 확인 오류 (${e.javaClass.simpleName})"
      )
    }
  }

  /**
   * GitHub Release APK를 다운로드하고 안드로이드 설치 화면을 즉시 띄웁니다.
   */
  suspend fun downloadAndLaunchInstall(
    context: Context,
    apkUrl: String,
    onProgress: (Int) -> Unit
  ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
    try {
      val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
      val outFile = File(updatesDir, "tft-overlay-update.apk")

      val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
        connectTimeout = 12000
        readTimeout = 30000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "TFTOverlayAndroid")
      }
      if (conn.responseCode != HttpURLConnection.HTTP_OK) {
        return@withContext false to "APK 다운로드 실패 (HTTP ${conn.responseCode})"
      }

      val totalBytes = conn.contentLengthLong
      var downloaded = 0L
      conn.inputStream.use { input ->
        FileOutputStream(outFile).use { output ->
          val buf = ByteArray(16 * 1024)
          var read: Int
          while (input.read(buf).also { read = it } != -1) {
            output.write(buf, 0, read)
            downloaded += read
            if (totalBytes > 0) {
              onProgress(((downloaded * 100) / totalBytes).toInt().coerceIn(1, 100))
            }
          }
        }
      }

      withContext(Dispatchers.Main) {
        launchApkInstaller(context, outFile)
      }
    } catch (e: Exception) {
      false to "APK 다운로드 오류: ${e.message ?: e.javaClass.simpleName}"
    }
  }

  private fun launchApkInstaller(context: Context, apkFile: File): Pair<Boolean, String> {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
      val permIntent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}")
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(permIntent)
      return false to "'이 출처 허용'을 켜신 뒤 다시 업데이트를 눌러주세요!"
    }

    val contentUri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      apkFile
    )
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(contentUri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(installIntent)
    return true to "설치 창을 열었습니다. [업데이트]를 눌러 완료하세요!"
  }
}
