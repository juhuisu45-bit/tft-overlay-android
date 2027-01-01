package com.tftoverlay.app.overlay

import android.content.Context
import com.tftoverlay.app.data.AutoSyncConfig
import com.tftoverlay.app.data.BubbleShape
import com.tftoverlay.app.data.CDragonSyncInfo
import com.tftoverlay.app.data.DeckTier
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

  private val _lastViewedDeckId = MutableStateFlow<String?>(null)
  val lastViewedDeckId: StateFlow<String?> = _lastViewedDeckId.asStateFlow()

  private val _deckListScrollIndex = MutableStateFlow(0)
  val deckListScrollIndex: StateFlow<Int> = _deckListScrollIndex.asStateFlow()

  private val _deckListScrollOffset = MutableStateFlow(0)
  val deckListScrollOffset: StateFlow<Int> = _deckListScrollOffset.asStateFlow()

  private val _deckListQuery = MutableStateFlow("")
  val deckListQuery: StateFlow<String> = _deckListQuery.asStateFlow()

  private val _deckListSelectedTier = MutableStateFlow<DeckTier?>(null)
  val deckListSelectedTier: StateFlow<DeckTier?> = _deckListSelectedTier.asStateFlow()

  @Volatile
  private var pendingEnsureLastViewedDeckVisible: Boolean = false

  private val _isBuilderExpanded = MutableStateFlow(true)
  val isBuilderExpanded: StateFlow<Boolean> = _isBuilderExpanded.asStateFlow()

  private val _selectedLevelByDeck = MutableStateFlow<Map<String, Int>>(emptyMap())
  val selectedLevelByDeck: StateFlow<Map<String, Int>> = _selectedLevelByDeck.asStateFlow()

  // 인게임 덱별 완성템 제작 체크 상태: deckId -> (itemId -> 완료 개수)
  private val _checkedItemsByDeck = MutableStateFlow<Map<String, Map<String, Int>>>(emptyMap())
  val checkedItemsByDeck: StateFlow<Map<String, Map<String, Int>>> = _checkedItemsByDeck.asStateFlow()

  // 내 재료 아이템으로 추천 덱 찾기: componentId -> 보유 개수
  private val _heldComponents = MutableStateFlow<Map<String, Int>>(emptyMap())
  val heldComponents: StateFlow<Map<String, Int>> = _heldComponents.asStateFlow()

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
    if (deckId != null) {
      _lastViewedDeckId.value = deckId
      pendingEnsureLastViewedDeckVisible = false
    } else if (_expandedDeckId.value != null) {
      pendingEnsureLastViewedDeckVisible = true
    }
    _expandedDeckId.value = deckId
  }

  fun consumeEnsureLastViewedDeckVisible(): Boolean {
    val flag = pendingEnsureLastViewedDeckVisible
    pendingEnsureLastViewedDeckVisible = false
    return flag
  }

  fun saveDeckListScroll(index: Int, offset: Int) {
    _deckListScrollIndex.value = index.coerceAtLeast(0)
    _deckListScrollOffset.value = offset.coerceAtLeast(0)
  }

  fun setDeckListQuery(query: String) {
    _deckListQuery.value = query
  }

  fun setDeckListSelectedTier(tier: DeckTier?) {
    _deckListSelectedTier.value = tier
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

  fun updateEdgeSnapEnabled(enabled: Boolean, context: Context? = null) {
    _settings.update { it.copy(edgeSnapEnabled = enabled) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
  }

  fun updateAutoDimBubble(enabled: Boolean, context: Context? = null) {
    _settings.update { it.copy(autoDimBubble = enabled) }
    context?.let { LocalPrefsStore.saveOverlaySettings(it, _settings.value) }
  }

  /**
   * 덱 내 특정 완성템 제작 완료 개수를 0 -> 1 -> ... -> maxNeeded -> 0 순환 토글.
   */
  fun cycleCheckedItem(deckId: String, itemId: String, maxNeeded: Int) {
    val cap = maxNeeded.coerceAtLeast(1)
    _checkedItemsByDeck.update { all ->
      val deckMap = all[deckId]?.toMutableMap() ?: mutableMapOf()
      val current = deckMap[itemId] ?: 0
      val next = if (current >= cap) 0 else current + 1
      if (next == 0) deckMap.remove(itemId) else deckMap[itemId] = next
      all + (deckId to deckMap)
    }
  }

  fun clearCheckedItemsForDeck(deckId: String) {
    _checkedItemsByDeck.update { it - deckId }
  }

  /**
   * 내 보유 재료 개수 순환 (0 -> 1 -> 2 -> 3 -> 0).
   */
  fun cycleHeldComponent(compId: String) {
    _heldComponents.update { map ->
      val next = ((map[compId] ?: 0) + 1) % 4
      if (next == 0) map - compId else map + (compId to next)
    }
  }

  fun clearHeldComponents() {
    _heldComponents.value = emptyMap()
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
