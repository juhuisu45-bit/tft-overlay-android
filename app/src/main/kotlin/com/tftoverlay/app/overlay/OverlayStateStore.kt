package com.tftoverlay.app.overlay

import android.content.Context
import com.tftoverlay.app.data.AutoSyncConfig
import com.tftoverlay.app.data.BubbleShape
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

  private val _pinnedDeckId = MutableStateFlow<String?>(null)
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

  // 패널 접었다 다시 열어도 유지되는 세션 UI 상태
  private val _selectedTab = MutableStateFlow(0)
  val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

  private val _expandedDeckId = MutableStateFlow<String?>(null)
  val expandedDeckId: StateFlow<String?> = _expandedDeckId.asStateFlow()

  private val _isBuilderExpanded = MutableStateFlow(true)
  val isBuilderExpanded: StateFlow<Boolean> = _isBuilderExpanded.asStateFlow()

  private val _selectedLevelByDeck = MutableStateFlow<Map<String, Int>>(emptyMap())
  val selectedLevelByDeck: StateFlow<Map<String, Int>> = _selectedLevelByDeck.asStateFlow()

  // 플로팅 아이콘 드래그 시 하단 닫기(X) 영역 상태
  private val _isDraggingBubble = MutableStateFlow(false)
  val isDraggingBubble: StateFlow<Boolean> = _isDraggingBubble.asStateFlow()

  private val _isHoveringDismiss = MutableStateFlow(false)
  val isHoveringDismiss: StateFlow<Boolean> = _isHoveringDismiss.asStateFlow()

  fun initFromPrefs(context: Context) {
    TftRepository.loadBundledAssetsIfNeeded(context)
    TftRepository.loadCachedRemoteMeta(context)
    _autoSyncConfig.value = LocalPrefsStore.loadAutoSyncConfig(context)
    _settings.value = LocalPrefsStore.loadOverlaySettings(context)
    val savedIcon = LocalPrefsStore.loadCustomIconPath(context)
    _customIconPath.value = savedIcon?.takeIf { File(it).exists() }
    _customIconVersion.value = LocalPrefsStore.loadCustomIconVersion(context)
    if (_pinnedDeckId.value != null && TftRepository.decks.none { it.id == _pinnedDeckId.value }) {
      _pinnedDeckId.value = null
    }
  }

  fun setOverlayRunning(running: Boolean) {
    _isOverlayRunning.value = running
    if (!running) {
      _isExpanded.value = false
      _isDraggingBubble.value = false
      _isHoveringDismiss.value = false
    }
  }

  fun setSelectedTab(tabIndex: Int) {
    _selectedTab.value = tabIndex
  }

  fun setExpandedDeckId(deckId: String?) {
    _expandedDeckId.value = deckId
  }

  fun setBuilderExpanded(expanded: Boolean) {
    _isBuilderExpanded.value = expanded
  }

  fun toggleBuilderExpanded() {
    _isBuilderExpanded.value = !_isBuilderExpanded.value
  }

  fun setSelectedLevelForDeck(deckId: String, level: Int) {
    _selectedLevelByDeck.update { it + (deckId to level) }
  }

  fun setDraggingBubble(dragging: Boolean) {
    _isDraggingBubble.value = dragging
    if (!dragging) _isHoveringDismiss.value = false
  }

  fun setHoveringDismiss(hovering: Boolean) {
    _isHoveringDismiss.value = hovering
  }

  fun setExpanded(expanded: Boolean) {
    _isExpanded.value = expanded
  }

  fun togglePinnedDeck(deckId: String) {
    _pinnedDeckId.update { current -> if (current == deckId) null else deckId }
  }

  fun updateOpacity(opacity: Float, context: Context? = null) {
    _settings.update { it.copy(opacity = opacity.coerceIn(0.45f, 1.0f)) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
  }

  fun updatePanelSize(size: PanelSize, context: Context? = null) {
    _settings.update { it.copy(panelSize = size) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
  }

  fun updateShowPinnedMiniBar(show: Boolean, context: Context? = null) {
    _settings.update { it.copy(showPinnedMiniBar = show) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
  }

  fun updateBubbleShape(shape: BubbleShape, context: Context? = null) {
    _settings.update { it.copy(bubbleShape = shape) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
  }

  fun updateBubbleBorderColor(colorHex: Long, context: Context? = null) {
    _settings.update { it.copy(bubbleBorderColorHex = colorHex) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
  }

  fun updateBubbleSize(sizeDp: Int, context: Context? = null) {
    _settings.update { it.copy(bubbleSizeDp = sizeDp.coerceIn(36, 84)) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
  }

  fun updateCollapseOnOutsideTouch(enabled: Boolean, context: Context? = null) {
    _settings.update { it.copy(collapseOnOutsideTouch = enabled) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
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
