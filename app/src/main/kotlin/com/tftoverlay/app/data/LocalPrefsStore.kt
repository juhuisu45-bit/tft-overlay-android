package com.tftoverlay.app.data

import android.content.Context
import android.content.SharedPreferences

data class AutoSyncConfig(
  val enabled: Boolean = true,
  val wifiOnly: Boolean = true,
  val remoteMetaUrl: String = "https://raw.githubusercontent.com/juhuisu45-bit/tft-overlay-android/main/meta/meta_decks.json",
  val lastSyncLabel: String = "아직 자동 동기화 기록 없음 (시즌 19 내장 데이터 사용 중)",
  val lastSyncedDate: String = "",
  val ddragonVersion: String = "16.24.1",
  val remoteDeckCount: Int = 0
)

/**
 * SharedPreferences 기반 설정 영구 저장소.
 * 밤 12시 자동 업데이트 설정, 마지막 동기화 로그, 커스텀 아이콘 경로를 저장합니다.
 */
object LocalPrefsStore {
  private const val PREFS_NAME = "tft_overlay_prefs"
  private const val KEY_AUTO_SYNC_ENABLED = "auto_sync_enabled"
  private const val KEY_WIFI_ONLY = "auto_sync_wifi_only"
  private const val KEY_REMOTE_META_URL = "remote_meta_url"
  private const val KEY_LAST_SYNC_LABEL = "last_sync_label"
  private const val KEY_LAST_SYNCED_DATE = "last_synced_date"
  private const val KEY_DDRAGON_VERSION = "ddragon_version"
  private const val KEY_REMOTE_DECK_COUNT = "remote_deck_count"
  private const val KEY_CUSTOM_ICON_PATH = "custom_icon_path"
  private const val KEY_CUSTOM_ICON_VERSION = "custom_icon_version"

  private const val DEFAULT_REMOTE_META_URL =
    "https://raw.githubusercontent.com/juhuisu45-bit/tft-overlay-android/main/meta/meta_decks.json"

  private fun prefs(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadAutoSyncConfig(context: Context): AutoSyncConfig {
    val p = prefs(context)
    return AutoSyncConfig(
      enabled = p.getBoolean(KEY_AUTO_SYNC_ENABLED, true),
      wifiOnly = p.getBoolean(KEY_WIFI_ONLY, true),
      remoteMetaUrl = p.getString(KEY_REMOTE_META_URL, DEFAULT_REMOTE_META_URL)
        ?.ifBlank { DEFAULT_REMOTE_META_URL } ?: DEFAULT_REMOTE_META_URL,
      lastSyncLabel = p.getString(
        KEY_LAST_SYNC_LABEL,
        "아직 자동 동기화 기록 없음 (시즌 19 내장 데이터 사용 중)"
      ) ?: "",
      lastSyncedDate = p.getString(KEY_LAST_SYNCED_DATE, "") ?: "",
      ddragonVersion = p.getString(KEY_DDRAGON_VERSION, "16.24.1") ?: "16.24.1",
      remoteDeckCount = p.getInt(KEY_REMOTE_DECK_COUNT, 0)
    )
  }

  fun saveAutoSyncConfig(context: Context, config: AutoSyncConfig) {
    prefs(context).edit()
      .putBoolean(KEY_AUTO_SYNC_ENABLED, config.enabled)
      .putBoolean(KEY_WIFI_ONLY, config.wifiOnly)
      .putString(KEY_REMOTE_META_URL, config.remoteMetaUrl.trim())
      .putString(KEY_LAST_SYNC_LABEL, config.lastSyncLabel)
      .putString(KEY_LAST_SYNCED_DATE, config.lastSyncedDate)
      .putString(KEY_DDRAGON_VERSION, config.ddragonVersion)
      .putInt(KEY_REMOTE_DECK_COUNT, config.remoteDeckCount)
      .apply()
  }

  fun loadCustomIconPath(context: Context): String? =
    prefs(context).getString(KEY_CUSTOM_ICON_PATH, null)

  fun loadCustomIconVersion(context: Context): Long =
    prefs(context).getLong(KEY_CUSTOM_ICON_VERSION, 0L)

  fun saveCustomIconPath(context: Context, path: String?): Long {
    val version = System.currentTimeMillis()
    prefs(context).edit()
      .putString(KEY_CUSTOM_ICON_PATH, path)
      .putLong(KEY_CUSTOM_ICON_VERSION, version)
      .apply()
    return version
  }
}
