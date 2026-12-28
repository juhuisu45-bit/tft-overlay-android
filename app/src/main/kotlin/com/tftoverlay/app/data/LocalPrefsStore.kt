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
  private const val KEY_OVERLAY_OPACITY = "overlay_opacity"
  private const val KEY_PANEL_SIZE = "overlay_panel_size"
  private const val KEY_SHOW_PINNED_MINIBAR = "overlay_show_pinned_minibar"
  private const val KEY_BUBBLE_SHAPE = "overlay_bubble_shape"
  private const val KEY_BUBBLE_BORDER_COLOR = "overlay_bubble_border_color"
  private const val KEY_BUBBLE_SIZE_DP = "overlay_bubble_size_dp"
  private const val KEY_COLLAPSE_ON_OUTSIDE_TOUCH = "overlay_collapse_on_outside_touch"
  private const val KEY_EDGE_SNAP_ENABLED = "overlay_edge_snap_enabled"
  private const val KEY_AUTO_DIM_BUBBLE = "overlay_auto_dim_bubble"
  private const val KEY_REMOTE_META_ETAG = "remote_meta_etag"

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

  fun loadOverlaySettings(context: Context): OverlaySettings {
    val p = prefs(context)
    val panelSizeName = p.getString(KEY_PANEL_SIZE, PanelSize.MEDIUM.name) ?: PanelSize.MEDIUM.name
    val panelSize = runCatching { PanelSize.valueOf(panelSizeName) }.getOrDefault(PanelSize.MEDIUM)
    val shapeName = p.getString(KEY_BUBBLE_SHAPE, BubbleShape.HEXAGON.name) ?: BubbleShape.HEXAGON.name
    val bubbleShape = runCatching { BubbleShape.valueOf(shapeName) }.getOrDefault(BubbleShape.HEXAGON)
    return OverlaySettings(
      opacity = p.getFloat(KEY_OVERLAY_OPACITY, 0.92f).coerceIn(0.45f, 1.0f),
      panelSize = panelSize,
      showPinnedMiniBar = p.getBoolean(KEY_SHOW_PINNED_MINIBAR, false),
      bubbleShape = bubbleShape,
      bubbleBorderColorHex = p.getLong(KEY_BUBBLE_BORDER_COLOR, 0xFFC9A86AL),
      bubbleSizeDp = p.getInt(KEY_BUBBLE_SIZE_DP, 52).coerceIn(36, 84),
      collapseOnOutsideTouch = p.getBoolean(KEY_COLLAPSE_ON_OUTSIDE_TOUCH, false),
      edgeSnapEnabled = p.getBoolean(KEY_EDGE_SNAP_ENABLED, true),
      autoDimBubble = p.getBoolean(KEY_AUTO_DIM_BUBBLE, true)
    )
  }

  fun saveOverlaySettings(context: Context, settings: OverlaySettings) {
    prefs(context).edit()
      .putFloat(KEY_OVERLAY_OPACITY, settings.opacity)
      .putString(KEY_PANEL_SIZE, settings.panelSize.name)
      .putBoolean(KEY_SHOW_PINNED_MINIBAR, settings.showPinnedMiniBar)
      .putString(KEY_BUBBLE_SHAPE, settings.bubbleShape.name)
      .putLong(KEY_BUBBLE_BORDER_COLOR, settings.bubbleBorderColorHex)
      .putInt(KEY_BUBBLE_SIZE_DP, settings.bubbleSizeDp)
      .putBoolean(KEY_COLLAPSE_ON_OUTSIDE_TOUCH, settings.collapseOnOutsideTouch)
      .putBoolean(KEY_EDGE_SNAP_ENABLED, settings.edgeSnapEnabled)
      .putBoolean(KEY_AUTO_DIM_BUBBLE, settings.autoDimBubble)
      .apply()
  }

  fun loadRemoteMetaEtag(context: Context): String? =
    prefs(context).getString(KEY_REMOTE_META_ETAG, null)

  fun saveRemoteMetaEtag(context: Context, etag: String?) {
    prefs(context).edit()
      .putString(KEY_REMOTE_META_ETAG, etag)
      .apply()
  }
}
