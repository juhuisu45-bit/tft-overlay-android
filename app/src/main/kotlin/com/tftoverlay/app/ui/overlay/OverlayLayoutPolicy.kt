package com.tftoverlay.app.ui.overlay

import com.tftoverlay.app.data.PanelSize

/**
 * 세로(포트레이트) · 가로(롤체 플레이 중) 오버레이 패널 및 배치툴(HexBoard) 크기/위치 단일 계산 정책.
 * OverlayService(WindowManager)와 OverlayPanelContent/HexBoardCanvas(Compose)가 동일 기준을 공유합니다.
 */
object OverlayLayoutPolicy {

  fun isLandscape(width: Int, height: Int): Boolean = width > height

  fun panelWidthDp(
    screenWidthDp: Int,
    screenHeightDp: Int,
    panelSize: PanelSize,
    isBuilderOpen: Boolean
  ): Int {
    val landscape = isLandscape(screenWidthDp, screenHeightDp)
    val maxAllowed = (screenWidthDp - 16).coerceAtLeast(300)
    val desired = panelSize.widthDp
    return if (landscape) {
      if (isBuilderOpen) {
        // 가로 배치툴: 4x7 육각형이 세로 모드 이상으로 또렷하게 보이되 게임 화면 절반 안쪽으로 제한
        val target = desired.coerceIn(416, 444)
        val halfCap = (screenWidthDp * 0.56f).toInt().coerceAtLeast(360)
        minOf(target, halfCap, maxAllowed)
      } else {
        // 가로 목록 / 슬림 바 / 보조 탭
        val target = desired.coerceIn(374, 412)
        val cap = (screenWidthDp * 0.52f).toInt().coerceAtLeast(320)
        minOf(target, cap, maxAllowed)
      }
    } else {
      minOf(desired, 410, maxAllowed)
    }
  }

  fun listHeightDp(screenWidthDp: Int, screenHeightDp: Int): Int {
    return if (isLandscape(screenWidthDp, screenHeightDp)) {
      (screenHeightDp * 0.84f).toInt().coerceIn(250, 344)
    } else {
      minOf(385, (screenHeightDp * 0.48f).toInt().coerceAtLeast(280))
    }
  }

  fun detailHeightDp(
    screenWidthDp: Int,
    screenHeightDp: Int,
    panelSize: PanelSize
  ): Int {
    return if (isLandscape(screenWidthDp, screenHeightDp)) {
      // 가로 화면에서 상단 고정 완성본 챔피언 스트립 + Lv.5~10 탭 + 4x7 배치도 + 활성 시너지가 한눈에 들어오도록 ~96% 활용
      (screenHeightDp * 0.96f).toInt().coerceIn(320, 404)
    } else {
      minOf(panelSize.heightDp, (screenHeightDp * 0.62f).toInt().coerceAtLeast(360))
    }
  }

  fun toolHeightDp(screenWidthDp: Int, screenHeightDp: Int): Int {
    return if (isLandscape(screenWidthDp, screenHeightDp)) {
      (screenHeightDp * 0.86f).toInt().coerceIn(260, 352)
    } else {
      minOf(440, (screenHeightDp * 0.54f).toInt().coerceAtLeast(320))
    }
  }

  fun expectedPanelHeightDp(
    screenWidthDp: Int,
    screenHeightDp: Int,
    panelSize: PanelSize,
    selectedTab: Int,
    hasActiveDeck: Boolean,
    isBuilderOpen: Boolean
  ): Int {
    return when {
      selectedTab != 0 -> toolHeightDp(screenWidthDp, screenHeightDp)
      hasActiveDeck && isBuilderOpen -> detailHeightDp(screenWidthDp, screenHeightDp, panelSize)
      hasActiveDeck -> 148
      else -> listHeightDp(screenWidthDp, screenHeightDp)
    }
  }

  /**
   * 4x7 육각형 배치도 높이(dp):
   * - 세로 모드: 기존 206dp 유지
   * - 가로 모드: 상단 통합 헤더(33dp) + 상단 고정 완성본 챔피언 스트립(53dp) + Lv.5~10 탭(21dp) + 활성 시너지(24dp) + 여백(14dp)을
   *   제외하고 4x7 배치도 전체가 스크롤 없이 한눈에 들어오도록 계산 (196~224dp)
   */
  fun hexBoardHeightDp(
    screenWidthDp: Int,
    screenHeightDp: Int,
    detailHeightDp: Int
  ): Int {
    if (!isLandscape(screenWidthDp, screenHeightDp)) {
      return 206
    }
    val availableForBoard = detailHeightDp - 145
    return availableForBoard.coerceIn(196, 224)
  }

  fun clampedPanelOrigin(
    xPx: Int,
    yPx: Int,
    panelWidthPx: Int,
    panelHeightPx: Int,
    screenWidthPx: Int,
    screenHeightPx: Int,
    topMarginPx: Int = 0,
    bottomMarginPx: Int = 0
  ): Pair<Int, Int> {
    val maxX = (screenWidthPx - panelWidthPx).coerceAtLeast(0)
    val minY = topMarginPx.coerceAtMost((screenHeightPx - panelHeightPx).coerceAtLeast(0))
    val maxY = (screenHeightPx - panelHeightPx - bottomMarginPx).coerceAtLeast(minY)
    return xPx.coerceIn(0, maxX) to yPx.coerceIn(minY, maxY)
  }

  /**
   * 덱 상세(배치툴)에서 '목록 보기'로 복귀했을 때 복원할 LazyColumn 스크롤 위치(index, offset)를 계산합니다.
   * - 보고 있던 조합이 직전 스크롤 화면 구간 안에 있으면 원래 오프셋까지 그대로 유지합니다.
   * - 화면 회전·하단 잘림·목록 순서 변경 등으로 직전 구간 밖에 있으면 보고 있던 조합이 보이도록 위치를 보정합니다.
   */
  fun resolveDeckListScrollTarget(
    deckIds: List<String>,
    savedIndex: Int,
    savedOffset: Int,
    lastViewedDeckId: String?,
    estimatedVisibleRows: Int = 3
  ): Pair<Int, Int> {
    if (deckIds.isEmpty()) return 0 to 0
    val maxIdx = deckIds.lastIndex
    val clampedIndex = savedIndex.coerceIn(0, maxIdx)
    val clampedOffset = savedOffset.coerceAtLeast(0)
    if (lastViewedDeckId.isNullOrBlank()) return clampedIndex to clampedOffset

    val targetIdx = deckIds.indexOf(lastViewedDeckId)
    if (targetIdx < 0) return clampedIndex to clampedOffset

    val visibleSpan = estimatedVisibleRows.coerceAtLeast(1)
    val inSavedViewport = targetIdx in clampedIndex until (clampedIndex + visibleSpan)
    return if (inSavedViewport) {
      clampedIndex to clampedOffset
    } else {
      targetIdx to 0
    }
  }
}
