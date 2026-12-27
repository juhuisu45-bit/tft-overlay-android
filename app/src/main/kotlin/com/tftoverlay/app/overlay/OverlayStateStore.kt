package com.tftoverlay.app.overlay

import android.content.Context
import com.tftoverlay.app.data.AutoSyncConfig
import com.tftoverlay.app.data.CDragonSyncInfo
import com.tftoverlay.app.data.LocalPrefsStore
import com.tftoverlay.app.data.OverlaySettings
import com.tftoverlay.app.data.PanelSize
import com.tftoverlay.app.data.ScreenScanResult
import com.tftoverlay.app.data.TftRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

object OverlayStateStore {
  private val _isOverlayRunning = MutableStateFlow(false)
  val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

  private val _isExpanded = MutableStateFlow(false)
  val isExpanded: StateFlow<Boolean> = _isExpanded.asStateFlow()

  private val _pinnedDeckId = MutableStateFlow<String?>(TftRepository.decks.firstOrNull()?.id)
  val pinnedDeckId: StateFlow<String?> = _pinnedDeckId.asStateFlow()

  private val _settings = MutableStateFlow(OverlaySettings())
  val settings: StateFlow<OverlaySettings> = _settings.asStateFlow()

  private val _hasMediaProjection = MutableStateFlow(false)
  val hasMediaProjection: StateFlow<Boolean> = _hasMediaProjection.asStateFlow()

  private val _scanResult = MutableStateFlow(ScreenScanResult())
  val scanResult: StateFlow<ScreenScanResult> = _scanResult.asStateFlow()

  private val _syncInfo = MutableStateFlow(CDragonSyncInfo())
  val syncInfo: StateFlow<CDragonSyncInfo> = _syncInfo.asStateFlow()

  private val _autoSyncConfig = MutableStateFlow(AutoSyncConfig())
  val autoSyncConfig: StateFlow<AutoSyncConfig> = _autoSyncConfig.asStateFlow()

  private val _isMetaSyncing = MutableStateFlow(false)
  val isMetaSyncing: StateFlow<Boolean> = _isMetaSyncing.asStateFlow()

  private val _customIconPath = MutableStateFlow<String?>(null)
  val customIconPath: StateFlow<String?> = _customIconPath.asStateFlow()

  private val _customIconVersion = MutableStateFlow(0L)
  val customIconVersion: StateFlow<Long> = _customIconVersion.asStateFlow()

  private val _deckDataVersion = MutableStateFlow(0)
  val deckDataVersion: StateFlow<Int> = _deckDataVersion.asStateFlow()

  fun initFromPrefs(context: Context) {
    TftRepository.loadCachedRemoteMeta(context)
    _autoSyncConfig.value = LocalPrefsStore.loadAutoSyncConfig(context)
    val savedIcon = LocalPrefsStore.loadCustomIconPath(context)
    _customIconPath.value = savedIcon?.takeIf { File(it).exists() }
    _customIconVersion.value = LocalPrefsStore.loadCustomIconVersion(context)
    if (_pinnedDeckId.value == null || TftRepository.decks.none { it.id == _pinnedDeckId.value }) {
      _pinnedDeckId.value = TftRepository.decks.firstOrNull()?.id
    }
  }

  fun setOverlayRunning(running: Boolean) {
    _isOverlayRunning.value = running
    if (!running) {
      _isExpanded.value = false
    }
  }

  fun setExpanded(expanded: Boolean) {
    _isExpanded.value = expanded
  }

  fun togglePinnedDeck(deckId: String) {
    _pinnedDeckId.update { current -> if (current == deckId) null else deckId }
  }

  fun updateOpacity(opacity: Float) {
    _settings.update { it.copy(opacity = opacity.coerceIn(0.45f, 1.0f)) }
  }

  fun updatePanelSize(size: PanelSize) {
    _settings.update { it.copy(panelSize = size) }
  }

  fun updateShowPinnedMiniBar(show: Boolean) {
    _settings.update { it.copy(showPinnedMiniBar = show) }
  }

  fun updateShopRoi(top: Float, bottom: Float) {
    _settings.update {
      it.copy(
        shopRoiTopRatio = top.coerceIn(0.50f, 0.90f),
        shopRoiBottomRatio = bottom.coerceIn(0.65f, 1.0f)
      )
    }
  }

  fun setHasMediaProjection(granted: Boolean) {
    _hasMediaProjection.value = granted
  }

  fun updateScanResult(result: ScreenScanResult) {
    _scanResult.value = result
  }

  fun updateSyncInfo(info: CDragonSyncInfo) {
    _syncInfo.value = info
  }

  fun updateAutoSyncConfig(config: AutoSyncConfig) {
    _autoSyncConfig.value = config
  }

  fun setMetaSyncing(syncing: Boolean) {
    _isMetaSyncing.value = syncing
  }

  fun updateCustomIcon(path: String?, version: Long) {
    _customIconPath.value = path
    _customIconVersion.value = version
  }

  fun bumpDeckDataVersion() {
    _deckDataVersion.update { it + 1 }
  }
}
