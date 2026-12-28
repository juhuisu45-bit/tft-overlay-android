package com.tftoverlay.app.data

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class DeckTier(val label: String) {
  S("S"),
  A("A"),
  B("B"),
  C("C")
}

enum class AugmentGrade(val label: String, val colorHex: Long) {
  SILVER("실버", 0xFF94A3B8),
  GOLD("골드", 0xFFEAB308),
  PRISMATIC("프리즘", 0xFFC084FC)
}

@Immutable
data class AugmentInfo(
  val id: String,
  val name: String,
  val tier: DeckTier,
  val grade: AugmentGrade,
  val avgPlace: String,
  val category: String, // 전투, 리롤, 경제, 아이템
  val description: String,
  val tip: String
)

enum class PanelSize(val label: String, val widthDp: Int, val heightDp: Int) {
  COMPACT("컴팩트", 336, 460),
  MEDIUM("표준", 374, 530),
  WIDE("와이드 (S26U)", 430, 560)
}

enum class BubbleShape(val label: String) {
  CIRCLE("동그라미"),
  SQUARE("네모"),
  HEXAGON("육각형"),
  TRIANGLE("세모")
}

/**
 * 챔피언 도감 정보: 초상화, 추천 아이템, 해금 조건 포함.
 */
@Immutable
data class ChampionInfo(
  val id: String,
  val name: String,
  val cost: Int,
  val portraitUrl: String,
  val traits: List<String>,
  val role: String,
  val recommendedItemIds: List<String>,
  val itemSynergyTip: String,
  val unlockCondition: String? = null
) {
  val isUnlockable: Boolean get() = !unlockCondition.isNullOrBlank()
}

/**
 * 덱 또는 특정 레벨 배치도에 올라가는 챔피언 슬롯.
 */
@Immutable
data class DeckUnit(
  val championId: String,
  val row: Int, // 0 = 1열 전방(상단), 3 = 4열 후방(하단)
  val col: Int, // 0..6
  val isCarry: Boolean = false,
  val targetStars: Int = 2,
  val itemIds: List<String> = emptyList()
)

@Immutable
data class TftDeck(
  val id: String,
  val name: String,
  val tier: DeckTier,
  val playstyle: String,
  val difficulty: String,
  val avgPlace: String,
  val teamCode: String,
  val traits: List<String>,
  val finalUnits: List<DeckUnit>,
  val levelLineups: Map<Int, List<DeckUnit>>, // Lv.5 ~ Lv.10 레벨별 배치 + 아이템
  val recommendedAugments: List<String>,
  val guideTips: String
)

@Immutable
data class ItemComponent(
  val id: String,
  val name: String,
  val shortName: String,
  val stat: String,
  val badgeColorHex: Long,
  val iconUrl: String
)

@Immutable
data class CompletedItem(
  val id: String,
  val name: String,
  val comp1Id: String,
  val comp2Id: String,
  val effect: String,
  val category: String, // AD, AP, 탱커, 유틸
  val iconUrl: String
)

@Immutable
data class LevelOdds(
  val level: Int,
  val xpToNext: String,
  val odds: List<Int>, // [1코, 2코, 3코, 4코, 5코]
  val timingHint: String
)

@Immutable
data class OverlaySettings(
  val opacity: Float = 0.92f,
  val panelSize: PanelSize = PanelSize.MEDIUM,
  val showPinnedMiniBar: Boolean = false,
  val bubbleShape: BubbleShape = BubbleShape.HEXAGON,
  val bubbleBorderColorHex: Long = 0xFFC9A86AL, // 0L = 테두리 없음
  val bubbleSizeDp: Int = 52,                   // 36..84dp
  val collapseOnOutsideTouch: Boolean = false,  // 기본값 OFF (바깥 눌러도 창 유지)
  val edgeSnapEnabled: Boolean = true,          // 위젯 놓으면 좌/우 가장자리에 자석 붙이기
  val autoDimBubble: Boolean = true,            // 3초 미사용 시 위젯 자동 반투명 (시야 방해 최소화)
  val shopRoiTopRatio: Float = 0.78f,
  val shopRoiBottomRatio: Float = 0.97f,
  val shopRoiLeftRatio: Float = 0.16f,
  val shopRoiRightRatio: Float = 0.84f
)

data class ScreenScanResult(
  val timestampMs: Long = 0L,
  val screenWidth: Int = 0,
  val screenHeight: Int = 0,
  val slotAvgLuma: List<Int> = emptyList(),
  val activeSlotFlags: List<Boolean> = emptyList(),
  val statusMessage: String = "대기 중 (권한 허용 후 스캔을 눌러주세요)"
)

data class CDragonSyncInfo(
  val isSyncing: Boolean = false,
  val lastSyncedLabel: String = "시즌 19 메타 데이터 + 공식 아이콘 연동됨",
  val championCount: Int = 0,
  val itemCount: Int = 0
)

@Serializable
data class RemoteUnitDto(
  val championId: String,
  val row: Int,
  val col: Int,
  val isCarry: Boolean = false,
  val targetStars: Int = 2,
  val itemIds: List<String> = emptyList()
)

@Serializable
data class RemoteDeckDto(
  val id: String,
  val name: String,
  val tier: String = "S",
  val playstyle: String = "패스트 8",
  val difficulty: String = "보통",
  val avgPlace: String = "4.00",
  val teamCode: String = "",
  val traits: List<String> = emptyList(),
  val finalUnits: List<RemoteUnitDto> = emptyList(),
  val levelLineups: Map<String, List<RemoteUnitDto>> = emptyMap(),
  val recommendedAugments: List<String> = emptyList(),
  val guideTips: String = ""
)

@Serializable
data class RemoteChampionDto(
  val id: String,
  val name: String,
  val cost: Int = 1,
  val portraitUrl: String = "",
  val traits: List<String> = emptyList(),
  val role: String = "핵심 기물",
  val recommendedItemIds: List<String> = emptyList(),
  val itemSynergyTip: String = "",
  val unlockCondition: String? = null
)

@Serializable
data class RemoteMetaBundle(
  val updatedAt: String = "",
  val patch: String = "",
  val source: String = "",
  val champions: List<RemoteChampionDto> = emptyList(),
  val decks: List<RemoteDeckDto> = emptyList()
)
