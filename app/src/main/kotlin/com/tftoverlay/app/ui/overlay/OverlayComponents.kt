package com.tftoverlay.app.ui.overlay

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Scanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import java.io.File
import com.tftoverlay.app.data.AugmentGrade
import com.tftoverlay.app.data.AugmentInfo
import com.tftoverlay.app.data.ChampionInfo
import com.tftoverlay.app.data.DeckTier
import com.tftoverlay.app.data.DeckUnit
import com.tftoverlay.app.data.OverlaySettings
import com.tftoverlay.app.data.ScreenScanResult
import com.tftoverlay.app.data.TftDeck
import com.tftoverlay.app.data.TftRepository
import com.tftoverlay.app.util.KoreanSearch
import com.tftoverlay.app.ui.theme.Cost1Color
import com.tftoverlay.app.ui.theme.Cost2Color
import com.tftoverlay.app.ui.theme.Cost3Color
import com.tftoverlay.app.ui.theme.Cost4Color
import com.tftoverlay.app.ui.theme.Cost5Color
import com.tftoverlay.app.ui.theme.DangerRed
import com.tftoverlay.app.ui.theme.HextechBg
import com.tftoverlay.app.ui.theme.HextechBorder
import com.tftoverlay.app.ui.theme.HextechCyan
import com.tftoverlay.app.ui.theme.HextechGold
import com.tftoverlay.app.ui.theme.HextechGoldBright
import com.tftoverlay.app.ui.theme.HextechGoldDim
import com.tftoverlay.app.ui.theme.HextechSurface
import com.tftoverlay.app.ui.theme.HextechSurfaceElevated
import com.tftoverlay.app.ui.theme.SuccessGreen
import com.tftoverlay.app.ui.theme.TextMuted
import com.tftoverlay.app.ui.theme.TextPrimary
import com.tftoverlay.app.ui.theme.TextSecondary
import com.tftoverlay.app.ui.theme.TierAColor
import com.tftoverlay.app.ui.theme.TierBColor
import com.tftoverlay.app.ui.theme.TierCColor
import com.tftoverlay.app.ui.theme.TierSColor
import com.tftoverlay.app.ui.theme.costColor

private val BubbleBgBrush = Brush.linearGradient(
  listOf(Color(0xFF1F2B46), Color(0xFF0E1525))
)

private val PortraitScrimBrush = Brush.verticalGradient(
  colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.85f))
)

/**
 * 스크롤 잔렉 방지를 위해 지정 픽셀로 다운샘플링 + ImageRequest 메모이제이션을 적용한 초경량 아이콘.
 */
@Composable
private fun CachedIconImage(
  url: String,
  contentDescription: String?,
  decodeSizePx: Int,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val req = remember(url, decodeSizePx) {
    ImageRequest.Builder(context)
      .data(url)
      .size(Size(decodeSizePx, decodeSizePx))
      .crossfade(false)
      .build()
  }
  AsyncImage(
    model = req,
    contentDescription = contentDescription,
    contentScale = ContentScale.Crop,
    modifier = modifier
  )
}

/**
 * 게임 화면 가장자리에 떠 있는 축소형 플로팅 버블 (+ 선택적 핀 덱 미니바 + 핵심템 그림).
 */
@Composable
fun FloatingBubbleContent(
  pinnedDeckId: String?,
  showPinnedMiniBar: Boolean,
  customIconPath: String? = null,
  customIconVersion: Long = 0L,
  onTap: () -> Unit,
  onDragStart: () -> Unit = {},
  onDragEnd: () -> Unit = {},
  onDragBy: (Float, Float) -> Unit
) {
  val context = LocalContext.current
  val pinnedDeck = remember(pinnedDeckId) { TftRepository.decks.find { it.id == pinnedDeckId } }

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .pointerInput(Unit) {
        detectDragGestures(
          onDragStart = { onDragStart() },
          onDragEnd = { onDragEnd() },
          onDragCancel = { onDragEnd() }
        ) { change, dragAmount ->
          change.consume()
          onDragBy(dragAmount.x, dragAmount.y)
        }
      }
      .clickable { onTap() }
      .padding(2.dp)
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(BubbleBgBrush)
        .border(2.dp, HextechGold, CircleShape),
      contentAlignment = Alignment.Center
    ) {
      if (!customIconPath.isNullOrBlank() && File(customIconPath).exists()) {
        val req = remember(customIconPath, customIconVersion) {
          ImageRequest.Builder(context)
            .data(File(customIconPath))
            .memoryCacheKey("$customIconPath#$customIconVersion")
            .diskCacheKey("$customIconPath#$customIconVersion")
            .build()
        }
        AsyncImage(
          model = req,
          contentDescription = "커스텀 오버레이 아이콘",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(CircleShape)
        )
      } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "TFT",
            color = HextechGoldBright,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 12.sp
          )
          Text(
            text = "롤체",
            color = HextechCyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 10.sp
          )
        }
      }
    }

    if (showPinnedMiniBar && pinnedDeck != null) {
      Spacer(modifier = Modifier.width(6.dp))
      Column(
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .background(HextechBg.copy(alpha = 0.88f))
          .border(1.dp, HextechGold.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
          .padding(horizontal = 8.dp, vertical = 5.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          TierBadge(pinnedDeck.tier)
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = pinnedDeck.name,
            color = HextechGoldBright,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        val coreItems = pinnedDeck.finalUnits
          .filter { it.isCarry }
          .flatMap { it.itemIds }
          .distinct()
          .mapNotNull { TftRepository.findCompletedItem(it) }
          .take(5)
        if (coreItems.isNotEmpty()) {
          Spacer(modifier = Modifier.height(3.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            Text("핵심템", color = TextMuted, fontSize = 9.sp)
            coreItems.forEach { item ->
              AsyncImage(
                model = item.iconUrl,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(15.dp)
                  .clip(RoundedCornerShape(3.dp))
                  .border(0.8.dp, HextechGold.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
              )
            }
          }
        }
      }
    }
  }
}

/**
 * 플로팅 오버레이 아이콘을 드래그할 때 화면 하단 중앙에 나타나는 원형 닫기(X) 영역.
 */
@Composable
fun DismissZoneContent(isHovering: Boolean) {
  val bg = if (isHovering) DangerRed.copy(alpha = 0.92f) else Color(0xDD111827)
  val border = if (isHovering) Color.White else DangerRed.copy(alpha = 0.85f)
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.padding(8.dp)
  ) {
    Box(
      modifier = Modifier
        .size(if (isHovering) 64.dp else 54.dp)
        .clip(CircleShape)
        .background(bg)
        .border(2.dp, border, CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Default.Close,
        contentDescription = "오버레이 닫기",
        tint = Color.White,
        modifier = Modifier.size(if (isHovering) 30.dp else 24.dp)
      )
    }
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = if (isHovering) "놓으면 닫기" else "여기로 끌어 닫기",
      color = if (isHovering) Color.White else TextPrimary,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier
        .clip(RoundedCornerShape(6.dp))
        .background(Color.Black.copy(alpha = 0.72f))
        .padding(horizontal = 8.dp, vertical = 2.dp)
    )
  }
}

/**
 * 플로팅 오버레이 확장 패널 (드래그 헤더 + 5개 탭 + 챔피언 상세 모달).
 */
@Composable
fun OverlayPanelContent(
  pinnedDeckId: String?,
  settings: OverlaySettings,
  hasMediaProjection: Boolean,
  scanResult: ScreenScanResult,
  onCollapse: () -> Unit,
  onCloseOverlay: () -> Unit,
  onTogglePin: (String) -> Unit,
  onOpacityChange: (Float) -> Unit,
  onShopRoiChange: (Float, Float) -> Unit,
  onTriggerScan: () -> Unit,
  onRequestProjection: () -> Unit,
  onDragBy: ((Float, Float) -> Unit)? = null,
  embeddedMode: Boolean = false
) {
  val selectedTab by com.tftoverlay.app.overlay.OverlayStateStore.selectedTab.collectAsState()
  var inspectedChampion by remember { mutableStateOf<ChampionInfo?>(null) }
  val tabs = listOf("추천 덱", "아이템", "증강", "확률표", "스캔")

  val containerModifier = if (embeddedMode) {
    Modifier
      .fillMaxWidth()
      .height(580.dp)
  } else {
    Modifier
      .width(settings.panelSize.widthDp.dp)
      .height(settings.panelSize.heightDp.dp)
  }

  Surface(
    modifier = containerModifier
      .clip(RoundedCornerShape(14.dp))
      .border(1.2.dp, HextechGold.copy(alpha = 0.8f), RoundedCornerShape(14.dp)),
    color = HextechBg.copy(alpha = if (embeddedMode) 1f else settings.opacity),
    shape = RoundedCornerShape(14.dp)
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Column(modifier = Modifier.fillMaxSize()) {
        // 드래그 가능한 상단 헤더
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(HextechSurface.copy(alpha = 0.96f))
            .let { mod ->
              if (onDragBy != null) {
                mod.pointerInput(Unit) {
                  detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragBy(dragAmount.x, dragAmount.y)
                  }
                }
              } else mod
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (!embeddedMode) {
            Icon(
              imageVector = Icons.Default.DragIndicator,
              contentDescription = "이동",
              tint = HextechGold,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
          }
          Text(
            text = "롤체 오버레이",
            color = HextechGoldBright,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (embeddedMode) "시즌 19" else "0B 오프라인 · ${(settings.opacity * 100).toInt()}%",
            color = if (embeddedMode) TextMuted else SuccessGreen,
            fontSize = 10.sp,
            fontWeight = if (embeddedMode) FontWeight.Normal else FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.weight(1f))

          if (!embeddedMode) {
            Text(
              text = "투명도",
              color = HextechCyan,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(HextechSurfaceElevated)
                .clickable {
                  val next = when {
                    settings.opacity > 0.85f -> 0.74f
                    settings.opacity > 0.65f -> 0.56f
                    else -> 0.94f
                  }
                  onOpacityChange(next)
                }
                .padding(horizontal = 6.dp, vertical = 3.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onCollapse, modifier = Modifier.size(28.dp)) {
              Icon(Icons.Default.Remove, contentDescription = "접기", tint = TextPrimary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onCloseOverlay, modifier = Modifier.size(28.dp)) {
              Icon(Icons.Default.Close, contentDescription = "종료", tint = DangerRed, modifier = Modifier.size(18.dp))
            }
          }
        }

        // 5개 탭 바
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(HextechSurface)
            .padding(horizontal = 6.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          tabs.forEachIndexed { idx, label ->
            val active = selectedTab == idx
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(if (active) HextechGold else HextechSurfaceElevated.copy(alpha = 0.65f))
                .clickable { com.tftoverlay.app.overlay.OverlayStateStore.setSelectedTab(idx) }
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = label,
                color = if (active) HextechBg else TextSecondary,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                maxLines = 1
              )
            }
          }
        }

        HorizontalDivider(color = HextechBorder, thickness = 1.dp)

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        ) {
          when (selectedTab) {
            0 -> DecksTab(
              pinnedDeckId = pinnedDeckId,
              onTogglePin = onTogglePin,
              onChampionClick = { inspectedChampion = it }
            )
            1 -> ItemsTab(pinnedDeckId = pinnedDeckId)
            2 -> AugmentsTab(pinnedDeckId = pinnedDeckId)
            3 -> OddsTab()
            4 -> SmartScanTab(
              settings = settings,
              hasMediaProjection = hasMediaProjection,
              scanResult = scanResult,
              onShopRoiChange = onShopRoiChange,
              onTriggerScan = onTriggerScan,
              onRequestProjection = onRequestProjection
            )
          }
        }
      }

      // 챔피언 탭 시 추천 아이템 & 해금 조건 팝업
      inspectedChampion?.let { champ ->
        ChampionDetailOverlay(
          champion = champ,
          onDismiss = { inspectedChampion = null }
        )
      }
    }
  }
}

@Composable
private fun DecksTab(
  pinnedDeckId: String?,
  onTogglePin: (String) -> Unit,
  onChampionClick: (ChampionInfo) -> Unit
) {
  var query by remember { mutableStateOf("") }
  var selectedTier by remember { mutableStateOf<DeckTier?>(null) }
  val deckVersion by com.tftoverlay.app.overlay.OverlayStateStore.deckDataVersion.collectAsState()
  val expandedDeckId by com.tftoverlay.app.overlay.OverlayStateStore.expandedDeckId.collectAsState()

  val filteredDecks = remember(query, selectedTier, pinnedDeckId, deckVersion) {
    TftRepository.decks
      .filter { deck ->
        val matchesTier = selectedTier == null || deck.tier == selectedTier
        val q = query.trim()
        val matchesQuery = q.isEmpty() ||
          KoreanSearch.matches(deck.name, q) ||
          deck.traits.any { KoreanSearch.matches(it, q) } ||
          deck.finalUnits.any { u ->
            TftRepository.findChampion(u.championId)?.let { KoreanSearch.matches(it.name, q) } == true
          }
        matchesTier && matchesQuery
      }
      .sortedByDescending { it.id == pinnedDeckId }
  }

  val listState = rememberLazyListState()
  LaunchedEffect(Unit) {
    val targetId = expandedDeckId
    if (targetId != null) {
      val idx = filteredDecks.indexOfFirst { it.id == targetId }
      if (idx >= 0) {
        listState.scrollToItem(idx)
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .height(36.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(HextechSurface)
          .border(1.dp, HextechBorder, RoundedCornerShape(8.dp))
          .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = Icons.Default.Search,
          contentDescription = null,
          modifier = Modifier.size(15.dp),
          tint = TextMuted
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (query.isEmpty()) {
            Text("초성 검색 (예: ㅋㅇㄴ)", fontSize = 11.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            cursorBrush = SolidColor(HextechGold),
            textStyle = TextStyle(color = TextPrimary, fontSize = 12.sp),
            modifier = Modifier.fillMaxWidth()
          )
        }
      }
      listOf(null to "전체", DeckTier.S to "S", DeckTier.A to "A", DeckTier.B to "B", DeckTier.C to "C").forEach { (tier, label) ->
        val active = selectedTier == tier
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) HextechGold else HextechSurfaceElevated)
            .clickable { selectedTier = tier }
            .padding(horizontal = 6.dp, vertical = 9.dp)
        ) {
          Text(
            text = label,
            color = if (active) HextechBg else TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    LazyColumn(
      state = listState,
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 12.dp)
    ) {
      items(filteredDecks, key = { it.id }, contentType = { "deck_card" }) { deck ->
        val isPinned = deck.id == pinnedDeckId
        val isOpen = deck.id == expandedDeckId
        DeckCardItem(
          deck = deck,
          isPinned = isPinned,
          isExpanded = isOpen,
          onClick = { com.tftoverlay.app.overlay.OverlayStateStore.setExpandedDeckId(if (isOpen) null else deck.id) },
          onTogglePin = { onTogglePin(deck.id) },
          onChampionClick = onChampionClick
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeckCardItem(
  deck: TftDeck,
  isPinned: Boolean,
  isExpanded: Boolean,
  onClick: () -> Unit,
  onTogglePin: () -> Unit,
  onChampionClick: (ChampionInfo) -> Unit
) {
  val context = LocalContext.current
  val deckVersion by com.tftoverlay.app.overlay.OverlayStateStore.deckDataVersion.collectAsState()
  val availableLevels = remember(deck.id, deckVersion) { deck.levelLineups.keys.sorted() }
  val levelMap by com.tftoverlay.app.overlay.OverlayStateStore.selectedLevelByDeck.collectAsState()
  val selectedLevel = levelMap[deck.id] ?: (availableLevels.firstOrNull() ?: 5)
  val levelUnits = deck.levelLineups[selectedLevel] ?: deck.finalUnits
  val unlockableChamps = remember(deck.id, deckVersion) { TftRepository.unlockableChampionsInDeck(deck) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(Color(0xFF141822))
      .border(
        width = if (isPinned) 1.4.dp else 1.dp,
        color = if (isPinned) HextechGold else HextechBorder,
        shape = RoundedCornerShape(10.dp)
      )
      .padding(8.dp)
  ) {
    // 덱 헤더
    Row(
      modifier = Modifier.fillMaxWidth().clickable { onClick() },
      verticalAlignment = Alignment.CenterVertically
    ) {
      TierBadge(deck.tier)
      Spacer(modifier = Modifier.width(6.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = deck.name,
          color = TextPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${deck.playstyle} · 평균 ${deck.avgPlace}위 · ${deck.traits.take(2).joinToString(" · ")}",
          color = TextSecondary,
          fontSize = 10.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      // 팀 코드 복사 버튼
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(6.dp))
          .background(HextechSurfaceElevated)
          .clickable {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("TFT Team Code", deck.teamCode))
            Toast.makeText(context, "팀 코드 복사됨", Toast.LENGTH_SHORT).show()
          }
          .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Default.ContentCopy, contentDescription = "팀 코드 복사", tint = TextSecondary, modifier = Modifier.size(11.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text("코드", color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
      }
      Spacer(modifier = Modifier.width(2.dp))
      IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
        Icon(
          imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
          contentDescription = "목표 덱 고정",
          tint = if (isPinned) HextechGold else TextMuted,
          modifier = Modifier.size(16.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // 롤체지지 스타일 상단 최종 조합 챔피언 초상화 + 하단 아이템 그림 스트립
    // (LazyColumn 내부 중첩 LazyRow 제거 -> horizontalScroll Row로 스크롤 잔렉 완전 제거!)
    Row(
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
    ) {
      deck.finalUnits.forEach { unit ->
        val champ = TftRepository.findChampion(unit.championId)
        if (champ != null) {
          ChampionPortraitStripTile(
            unit = unit,
            champion = champ,
            onClick = { onChampionClick(champ) }
          )
        }
      }
    }

    if (isExpanded) {
      Spacer(modifier = Modifier.height(8.dp))

      // Lv.5 ~ Lv.10 레벨별 배치 탭 (롤체지지 모바일 스타일)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF1A1F2B), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)),
        horizontalArrangement = Arrangement.SpaceEvenly
      ) {
        availableLevels.forEach { lv ->
          val active = selectedLevel == lv
          Column(
            modifier = Modifier
              .weight(1f)
              .clickable { com.tftoverlay.app.overlay.OverlayStateStore.setSelectedLevelForDeck(deck.id, lv) }
              .padding(top = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Text(
              text = "Lv.$lv",
              color = if (active) Color.White else TextMuted,
              fontSize = 11.sp,
              fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(5.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (active) Color.White else Color.Transparent)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      // 선택된 레벨의 4x7 육각형 배치도 (실제 챔피언 초상화 + 하단 아이템 그림)
      HexBoardCanvas(
        units = levelUnits,
        onChampionClick = onChampionClick
      )

      Spacer(modifier = Modifier.height(5.dp))
      Text(
        text = "💡 챔피언을 탭하면 어울리는 아이템 & 해금 조건을 바로 볼 수 있어요",
        color = TextMuted,
        fontSize = 9.sp
      )

      // 🔒 해금 조건 섹션 (사용자 두 번째 첨부 이미지 스타일)
      if (unlockableChamps.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1A1E27))
            .border(1.dp, HextechBorder, RoundedCornerShape(8.dp))
            .padding(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = TextSecondary,
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "해금 조건",
              color = TextSecondary,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          }

          unlockableChamps.forEach { champ ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .clickable { onChampionClick(champ) }
                .padding(vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              AsyncImage(
                model = champ.portraitUrl,
                contentDescription = champ.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(6.dp))
                  .border(1.8.dp, costColor(champ.cost), RoundedCornerShape(6.dp))
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = champ.name,
                  color = costColor(champ.cost),
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = champ.unlockCondition.orEmpty(),
                  color = TextPrimary,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                  lineHeight = 14.sp
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(7.dp))

      // 추천 증강체 + 조합 핵심 재료 개수 + 2열 아이템 조합표 (롤체지지 모바일 스타일)
      DeckAugmentsAndItemsSection(deck = deck)

      Spacer(modifier = Modifier.height(6.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        deck.traits.forEach { trait ->
          Text(
            text = trait,
            color = HextechCyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
              .clip(RoundedCornerShape(5.dp))
              .background(HextechCyan.copy(alpha = 0.12f))
              .padding(horizontal = 5.dp, vertical = 2.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "운영 팁: ${deck.guideTips}",
        color = TextSecondary,
        fontSize = 10.sp,
        lineHeight = 14.sp
      )
    }
  }
}

/**
 * 해금 조건 바로 아래에 표시되는 롤체지지 스타일 섹션:
 * 1) 추천 증강체 카드 타일 (클릭 시 효과/팁 즉시 확인)
 * 2) 해당 덱에 필요한 재료 아이템별 개수 배지 (초밥집 우선순위)
 * 3) 해당 덱에 들어가는 완성 아이템 2열 조합표 ([완성템] [이름] [재료1]+[재료2])
 */
@Composable
private fun DeckAugmentsAndItemsSection(deck: TftDeck) {
  var selectedAugmentTip by remember(deck.id) { mutableStateOf<String?>(null) }

  // 덱 전체 아이템에서 필요한 완성템 목록 & 재료별 개수 자동 집계
  val allDeckItemIds = remember(deck.id, deck.finalUnits) {
    deck.finalUnits.flatMap { it.itemIds }
  }
  val uniqueCompletedItems = remember(allDeckItemIds) {
    allDeckItemIds
      .distinct()
      .mapNotNull { TftRepository.findCompletedItem(it) }
  }
  val componentCounts = remember(allDeckItemIds) {
    val counts = linkedMapOf<String, Int>()
    allDeckItemIds.forEach { itemId ->
      val item = TftRepository.findCompletedItem(itemId) ?: return@forEach
      counts[item.comp1Id] = (counts[item.comp1Id] ?: 0) + 1
      counts[item.comp2Id] = (counts[item.comp2Id] ?: 0) + 1
    }
    counts.entries
      .sortedByDescending { it.value }
      .mapNotNull { (compId, cnt) ->
        TftRepository.findComponent(compId)?.let { it to cnt }
      }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(Color(0xFF171B24))
      .border(1.dp, HextechBorder, RoundedCornerShape(8.dp))
      .padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    // 1. 추천 증강체
    if (deck.recommendedAugments.isNotEmpty()) {
      Text(
        text = "추천 증강체",
        color = TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
      ) {
        deck.recommendedAugments.forEach { augName ->
          val matched = TftRepository.augments.find {
            it.name.contains(augName) || augName.contains(it.name.substringBefore(" "))
          }
          val accentCol = matched?.let { Color(it.grade.colorHex) } ?: HextechGold
          Column(
            modifier = Modifier
              .width(64.dp)
              .clip(RoundedCornerShape(7.dp))
              .background(Color(0xFF1F2533))
              .border(1.dp, accentCol.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
              .clickable {
                selectedAugmentTip = if (matched != null) {
                  "${matched.name} (${matched.grade.label} · ${matched.tier.label}티어 · ${matched.avgPlace}위): ${matched.description}"
                } else {
                  "$augName: 이 덱의 핵심 시너지/템포와 잘 맞는 추천 증강체입니다."
                }
              }
              .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(accentCol.copy(alpha = 0.18f))
                .border(1.dp, accentCol, RoundedCornerShape(6.dp)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = augName,
                tint = accentCol,
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = augName,
              color = TextPrimary,
              fontSize = 9.sp,
              lineHeight = 11.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
      if (selectedAugmentTip != null) {
        Text(
          text = selectedAugmentTip.orEmpty(),
          color = HextechGoldBright,
          fontSize = 9.sp,
          lineHeight = 13.sp,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(HextechBg.copy(alpha = 0.8f))
            .padding(6.dp)
        )
      }
    }

    if (uniqueCompletedItems.isNotEmpty()) {
      HorizontalDivider(color = HextechBorder.copy(alpha = 0.7f), thickness = 1.dp)

      // 2. 초밥집 핵심 재료 아이템 개수 배지 줄
      if (componentCounts.isNotEmpty()) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
          componentCounts.forEach { (comp, count) ->
            Box(modifier = Modifier.size(30.dp)) {
              CachedIconImage(
                url = comp.iconUrl,
                contentDescription = comp.shortName,
                decodeSizePx = 64,
                modifier = Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .border(1.2.dp, Color(comp.badgeColorHex), CircleShape)
              )
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF0E121B))
                  .border(1.dp, HextechGold, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "$count",
                  color = Color.White,
                  fontSize = 8.sp,
                  fontWeight = FontWeight.ExtraBold,
                  lineHeight = 9.sp
                )
              }
            }
          }
        }
      }

      // 3. 조합에 들어가는 아이템 2열 조합표
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        uniqueCompletedItems.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
          ) {
            pair.forEach { item ->
              val c1 = TftRepository.findComponent(item.comp1Id)
              val c2 = TftRepository.findComponent(item.comp2Id)
              Row(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(6.dp))
                  .background(Color(0xFF1E2431))
                  .border(0.8.dp, HextechBorder.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                  .padding(horizontal = 5.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                AsyncImage(
                  model = item.iconUrl,
                  contentDescription = item.name,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(0.8.dp, HextechGold.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = item.name,
                  color = TextPrimary,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(3.dp))
                if (c1 != null) {
                  AsyncImage(
                    model = c1.iconUrl,
                    contentDescription = c1.shortName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(14.dp).clip(CircleShape)
                  )
                }
                Text("+", color = TextMuted, fontSize = 8.sp, modifier = Modifier.padding(horizontal = 1.dp))
                if (c2 != null) {
                  AsyncImage(
                    model = c2.iconUrl,
                    contentDescription = c2.shortName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(14.dp).clip(CircleShape)
                  )
                }
              }
            }
            if (pair.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }
  }
}

/**
 * 상단 최종 조합 스트립용 챔피언 타일:
 * [별 ★★★] -> [초상화 + 자물쇠 + 이름] -> [하단 아이템 아이콘 1~3개]
 */
@Composable
private fun ChampionPortraitStripTile(
  unit: DeckUnit,
  champion: ChampionInfo,
  onClick: () -> Unit
) {
  val borderCol = costColor(champion.cost)
  Column(
    modifier = Modifier
      .width(44.dp)
      .clickable { onClick() },
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // 상단 별 영역 (고정 높이로 줄 맞춤)
    Box(modifier = Modifier.height(11.dp), contentAlignment = Alignment.Center) {
      if (unit.targetStars >= 3) {
        Text(
          text = "★★★",
          color = HextechGold,
          fontSize = 8.sp,
          lineHeight = 9.sp,
          fontWeight = FontWeight.ExtraBold
        )
      }
    }

    // 초상화 사각형
    Box(
      modifier = Modifier
        .size(42.dp)
        .clip(RoundedCornerShape(6.dp))
        .border(1.8.dp, borderCol, RoundedCornerShape(6.dp))
        .background(HextechBg)
    ) {
      CachedIconImage(
        url = champion.portraitUrl,
        contentDescription = champion.name,
        decodeSizePx = 96,
        modifier = Modifier.fillMaxSize()
      )
      // 하단 이름 배경 그라데이션 (사전 할당 Brush 재사용)
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(PortraitScrimBrush)
      )
      Text(
        text = champion.name,
        color = Color.White,
        fontSize = 8.sp,
        lineHeight = 9.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 2.dp, vertical = 1.dp)
      )

      // 해금 챔피언 자물쇠 표시 (🔒)
      if (champion.isUnlockable) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(2.dp)
            .size(13.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.82f))
            .border(0.8.dp, Color.White.copy(alpha = 0.85f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "해금 필요",
            tint = Color.White,
            modifier = Modifier.size(8.dp)
          )
        }
      }
    }

    // 초상화 바로 아래 아이템 그림 (최대 3개)
    Spacer(modifier = Modifier.height(2.dp))
    Row(
      modifier = Modifier.height(14.dp),
      horizontalArrangement = Arrangement.spacedBy(1.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      unit.itemIds.take(3).forEach { itemId ->
        val item = TftRepository.findCompletedItem(itemId)
        if (item != null) {
          CachedIconImage(
            url = item.iconUrl,
            contentDescription = item.name,
            decodeSizePx = 40,
            modifier = Modifier
              .size(13.dp)
              .clip(RoundedCornerShape(2.dp))
              .border(0.6.dp, HextechGold.copy(alpha = 0.8f), RoundedCornerShape(2.dp))
          )
        }
      }
    }
  }
}

@Composable
private fun ItemsTab(pinnedDeckId: String?) {
  var firstCompId by remember { mutableStateOf<String?>(null) }
  var secondCompId by remember { mutableStateOf<String?>(null) }

  val pinnedItemIds = remember(pinnedDeckId) {
    TftRepository.decks.find { it.id == pinnedDeckId }
      ?.finalUnits?.flatMap { it.itemIds }?.toSet() ?: emptySet()
  }

  val results = remember(firstCompId, secondCompId) {
    TftRepository.findCompletedItems(firstCompId, secondCompId)
  }

  Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        text = when {
          firstCompId == null -> "재료 1~2개를 탭해 조합 확인"
          secondCompId == null -> "${TftRepository.findComponent(firstCompId!!)?.shortName} + ? (하나 더 탭 가능)"
          else -> "${TftRepository.findComponent(firstCompId!!)?.shortName} + ${TftRepository.findComponent(secondCompId!!)?.shortName}"
        },
        color = HextechGoldBright,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
      )
      if (firstCompId != null) {
        Text(
          text = "초기화",
          color = HextechCyan,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(HextechSurfaceElevated)
            .clickable {
              firstCompId = null
              secondCompId = null
            }
            .padding(horizontal = 8.dp, vertical = 3.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // 4x2 재료 아이템 그리드 (실제 아이템 아이콘 포함)
    TftRepository.components.chunked(4).forEach { rowItems ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        rowItems.forEach { comp ->
          val selectedCount = (if (firstCompId == comp.id) 1 else 0) + (if (secondCompId == comp.id) 1 else 0)
          val compColor = Color(comp.badgeColorHex)
          Row(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(8.dp))
              .background(if (selectedCount > 0) compColor.copy(alpha = 0.28f) else HextechSurface)
              .border(
                width = if (selectedCount > 0) 1.6.dp else 1.dp,
                color = if (selectedCount > 0) compColor else HextechBorder,
                shape = RoundedCornerShape(8.dp)
              )
              .clickable {
                when {
                  firstCompId == null -> firstCompId = comp.id
                  secondCompId == null -> secondCompId = comp.id
                  else -> {
                    firstCompId = comp.id
                    secondCompId = null
                  }
                }
              }
              .padding(vertical = 5.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            AsyncImage(
              model = comp.iconUrl,
              contentDescription = comp.shortName,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column {
              Text(
                text = if (selectedCount == 2) "${comp.shortName}×2" else comp.shortName,
                color = TextPrimary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
              )
              Text(
                text = comp.stat.substringBefore(" "),
                color = TextSecondary,
                fontSize = 8.sp,
                maxLines = 1
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(4.dp))

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(5.dp),
      contentPadding = PaddingValues(bottom = 8.dp)
    ) {
      items(results, key = { it.id }, contentType = { "item_row" }) { item ->
        val isPinnedCore = item.id in pinnedItemIds
        val c1 = TftRepository.findComponent(item.comp1Id)
        val c2 = TftRepository.findComponent(item.comp2Id)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isPinnedCore) HextechGoldDim.copy(alpha = 0.28f) else HextechSurface)
            .border(
              1.dp,
              if (isPinnedCore) HextechGold else HextechBorder,
              RoundedCornerShape(8.dp)
            )
            .padding(7.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          AsyncImage(
            model = item.iconUrl,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(32.dp)
              .clip(RoundedCornerShape(6.dp))
              .border(1.dp, if (isPinnedCore) HextechGold else HextechBorder, RoundedCornerShape(6.dp))
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = item.name,
                color = if (isPinnedCore) HextechGoldBright else TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.width(5.dp))
              if (c1 != null) {
                AsyncImage(
                  model = c1.iconUrl,
                  contentDescription = c1.shortName,
                  modifier = Modifier.size(13.dp).clip(RoundedCornerShape(2.dp))
                )
              }
              Text("+", color = TextMuted, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 2.dp))
              if (c2 != null) {
                AsyncImage(
                  model = c2.iconUrl,
                  contentDescription = c2.shortName,
                  modifier = Modifier.size(13.dp).clip(RoundedCornerShape(2.dp))
                )
              }
              Spacer(modifier = Modifier.weight(1f))
              if (isPinnedCore) {
                Text(
                  text = "핀 덱 핵심",
                  color = HextechBg,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.ExtraBold,
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(HextechGold)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
                )
              } else {
                Text(text = item.category, color = TextMuted, fontSize = 9.sp)
              }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = item.effect,
              color = TextSecondary,
              fontSize = 10.sp,
              lineHeight = 13.sp
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AugmentsTab(pinnedDeckId: String?) {
  var query by remember { mutableStateOf("") }
  var selectedGrade by remember { mutableStateOf<AugmentGrade?>(null) }
  var selectedTier by remember { mutableStateOf<DeckTier?>(null) }

  val pinnedAugmentKeywords = remember(pinnedDeckId) {
    TftRepository.decks.find { it.id == pinnedDeckId }?.recommendedAugments ?: emptyList()
  }

  val filtered = remember(query, selectedGrade, selectedTier, pinnedAugmentKeywords) {
    TftRepository.augments
      .filter { aug ->
        val gradeOk = selectedGrade == null || aug.grade == selectedGrade
        val tierOk = selectedTier == null || aug.tier == selectedTier
        val queryOk = query.isBlank() ||
          KoreanSearch.matches(aug.name, query) ||
          KoreanSearch.matches(aug.category, query) ||
          KoreanSearch.matches(aug.description, query)
        gradeOk && tierOk && queryOk
      }
      .sortedWith(
        compareByDescending<AugmentInfo> { aug ->
          pinnedAugmentKeywords.any { kw -> aug.name.contains(kw) || kw.contains(aug.name.substringBefore(" ")) }
        }.thenBy { it.tier.ordinal }
          .thenBy { it.avgPlace.toDoubleOrNull() ?: 9.9 }
      )
  }

  Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
    // 초성 검색창 + 티어 필터
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .height(36.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(HextechSurface)
          .border(1.dp, HextechBorder, RoundedCornerShape(8.dp))
          .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(15.dp), tint = TextMuted)
        Spacer(modifier = Modifier.width(6.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
          if (query.isEmpty()) {
            Text("증강·초성 검색 (예: ㅂㅇ, ㅍㄹㅈ)", fontSize = 11.sp, color = TextMuted)
          }
          BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            cursorBrush = SolidColor(HextechGold),
            textStyle = TextStyle(color = TextPrimary, fontSize = 12.sp),
            modifier = Modifier.fillMaxWidth()
          )
        }
      }

      listOf(null to "전체", DeckTier.S to "S", DeckTier.A to "A").forEach { (tier, label) ->
        val active = selectedTier == tier
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) HextechGold else HextechSurfaceElevated)
            .clickable { selectedTier = tier }
            .padding(horizontal = 7.dp, vertical = 9.dp)
        ) {
          Text(
            text = label,
            color = if (active) HextechBg else TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // 실버 / 골드 / 프리즘 등급 필터 바
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      val gradeOptions = listOf(null to "전체 등급") + AugmentGrade.entries.map { it to it.label }
      gradeOptions.forEach { (grade, label) ->
        val active = selectedGrade == grade
        val accent = grade?.let { Color(it.colorHex) } ?: HextechCyan
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) accent.copy(alpha = 0.25f) else HextechSurface)
            .border(
              width = if (active) 1.4.dp else 1.dp,
              color = if (active) accent else HextechBorder,
              shape = RoundedCornerShape(7.dp)
            )
            .clickable { selectedGrade = grade }
            .padding(vertical = 5.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = label,
            color = if (active) accent else TextSecondary,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      contentPadding = PaddingValues(bottom = 10.dp)
    ) {
      items(filtered, key = { it.id }, contentType = { "augment_card" }) { aug ->
        val gradeCol = Color(aug.grade.colorHex)
        val isPinnedRec = pinnedAugmentKeywords.any { kw ->
          aug.name.contains(kw) || kw.contains(aug.name.substringBefore(" "))
        }
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (isPinnedRec) HextechGoldDim.copy(alpha = 0.24f) else HextechSurface)
            .border(
              width = if (isPinnedRec) 1.3.dp else 1.dp,
              color = if (isPinnedRec) HextechGold else HextechBorder,
              shape = RoundedCornerShape(9.dp)
            )
            .padding(8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            TierBadge(aug.tier)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = aug.grade.label,
              color = gradeCol,
              fontSize = 9.sp,
              fontWeight = FontWeight.ExtraBold,
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(gradeCol.copy(alpha = 0.16f))
                .border(0.8.dp, gradeCol.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = aug.name,
              color = if (isPinnedRec) HextechGoldBright else TextPrimary,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f)
            )
            if (isPinnedRec) {
              Text(
                text = "핀 덱 추천",
                color = HextechBg,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(HextechGold)
                  .padding(horizontal = 5.dp, vertical = 1.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
              text = "${aug.avgPlace}위",
              color = HextechCyan,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = aug.description,
            color = TextPrimary,
            fontSize = 10.sp,
            lineHeight = 13.sp
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "💡 [${aug.category}] ${aug.tip}",
            color = TextSecondary,
            fontSize = 9.sp,
            lineHeight = 13.sp
          )
        }
      }
    }
  }
}

@Composable
private fun OddsTab() {
  val costColors = listOf(Cost1Color, Cost2Color, Cost3Color, Cost4Color, Cost5Color)

  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(5.dp)
  ) {
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(6.dp))
          .background(HextechSurfaceElevated)
          .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Lv", color = HextechGoldBright, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(26.dp))
        listOf("1코", "2코", "3코", "4코", "5코").forEachIndexed { idx, label ->
          Text(
            text = label,
            color = costColors[idx],
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
          )
        }
        Text("타이밍", color = TextSecondary, fontSize = 10.sp, modifier = Modifier.width(86.dp))
      }
    }

    items(TftRepository.levelOddsTable, key = { it.level }) { row ->
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(6.dp))
          .background(HextechSurface)
          .border(1.dp, HextechBorder.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "${row.level}",
          color = HextechGold,
          fontSize = 11.sp,
          fontWeight = FontWeight.ExtraBold,
          modifier = Modifier.width(26.dp)
        )
        row.odds.forEachIndexed { idx, pct ->
          Text(
            text = if (pct == 0) "-" else "$pct%",
            color = if (pct >= 24) costColors[idx] else TextSecondary,
            fontSize = 10.sp,
            fontWeight = if (pct >= 24) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
          )
        }
        Text(
          text = row.timingHint,
          color = TextSecondary,
          fontSize = 9.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.width(86.dp)
        )
      }
    }

    item {
      Spacer(modifier = Modifier.height(4.dp))
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(8.dp))
          .background(HextechSurfaceElevated.copy(alpha = 0.7f))
          .border(1.dp, HextechGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
          .padding(8.dp)
      ) {
        Text("표준 레벨업 타이밍 치트시트", color = HextechGoldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = "• 2-1: 4레벨 (연승 지향)\n• 2-5: 5레벨\n• 3-2: 6레벨 (2코 리롤 시작)\n• 4-1: 7레벨 (3코 리롤 / 안정화)\n• 4-2: 8레벨 (4코 캐리 핵심 리롤)\n• 5-1~5-2: 9레벨 (5코 밸류 마무리)",
          color = TextSecondary,
          fontSize = 10.sp,
          lineHeight = 15.sp
        )
      }
    }
  }
}

@Composable
private fun SmartScanTab(
  settings: OverlaySettings,
  hasMediaProjection: Boolean,
  scanResult: ScreenScanResult,
  onShopRoiChange: (Float, Float) -> Unit,
  onTriggerScan: () -> Unit,
  onRequestProjection: () -> Unit
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize().padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(HextechSurface)
          .border(1.dp, if (hasMediaProjection) SuccessGreen else HextechGold, RoundedCornerShape(10.dp))
          .padding(10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Scanner,
            contentDescription = null,
            tint = if (hasMediaProjection) SuccessGreen else HextechGold,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (hasMediaProjection) "화면 인식 준비 완료 (MediaProjection ON)" else "3단계 스마트 화면 인식 (권한 필요)",
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = scanResult.statusMessage,
          color = TextSecondary,
          fontSize = 10.sp,
          lineHeight = 14.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (!hasMediaProjection) {
          Button(
            onClick = onRequestProjection,
            colors = ButtonDefaults.buttonColors(containerColor = HextechGold, contentColor = HextechBg),
            modifier = Modifier.fillMaxWidth().height(36.dp),
            contentPadding = PaddingValues(0.dp)
          ) {
            Text("메인 앱에서 화면 인식 권한 켜기", fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        } else {
          Button(
            onClick = onTriggerScan,
            colors = ButtonDefaults.buttonColors(containerColor = HextechCyan, contentColor = HextechBg),
            modifier = Modifier.fillMaxWidth().height(36.dp),
            contentPadding = PaddingValues(0.dp)
          ) {
            Text("지금 상점 5칸 스캔하기", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
          }
        }
      }
    }

    if (scanResult.slotAvgLuma.size == 5) {
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(HextechSurface)
            .border(1.dp, HextechBorder, RoundedCornerShape(10.dp))
            .padding(8.dp)
        ) {
          Text("상점 5칸 ROI 감지 결과", color = HextechGoldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
          Spacer(modifier = Modifier.height(6.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            scanResult.slotAvgLuma.forEachIndexed { idx, luma ->
              val active = scanResult.activeSlotFlags.getOrElse(idx) { false }
              Column(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(6.dp))
                  .background(if (active) SuccessGreen.copy(alpha = 0.2f) else HextechBg)
                  .border(1.dp, if (active) SuccessGreen else HextechBorder, RoundedCornerShape(6.dp))
                  .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text("#${idx + 1}", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(if (active) "감지" else "비어있음", color = if (active) SuccessGreen else TextMuted, fontSize = 9.sp)
                Text("L:$luma", color = TextMuted, fontSize = 8.sp)
              }
            }
          }
        }
      }
    }

    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(HextechSurface)
          .border(1.dp, HextechBorder, RoundedCornerShape(10.dp))
          .padding(10.dp)
      ) {
        Text("S26 울트라 상점 영역(ROI) 보정", color = HextechGoldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(
          text = "상점 상단 ${(settings.shopRoiTopRatio * 100).toInt()}% ~ 하단 ${(settings.shopRoiBottomRatio * 100).toInt()}%",
          color = TextSecondary,
          fontSize = 10.sp
        )
        Slider(
          value = settings.shopRoiTopRatio,
          onValueChange = { onShopRoiChange(it, settings.shopRoiBottomRatio) },
          valueRange = 0.65f..0.88f,
          colors = SliderDefaults.colors(thumbColor = HextechGold, activeTrackColor = HextechGold)
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(HextechBg)
            .border(1.dp, HextechBorder, RoundedCornerShape(6.dp))
            .padding(4.dp)
        ) {
          val ratioHeight = ((settings.shopRoiBottomRatio - settings.shopRoiTopRatio) * 84f).coerceIn(24f, 48f)
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .fillMaxWidth(0.76f)
              .height(ratioHeight.dp)
              .background(HextechCyan.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
              .border(1.dp, HextechCyan, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
          ) {
            Text("상점 5칸 스캔 영역", color = HextechCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun TierBadge(tier: DeckTier) {
  val bg = when (tier) {
    DeckTier.S -> TierSColor
    DeckTier.A -> TierAColor
    DeckTier.B -> TierBColor
    DeckTier.C -> TierCColor
  }
  Box(
    modifier = Modifier
      .size(20.dp)
      .clip(RoundedCornerShape(5.dp))
      .background(bg),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = tier.label,
      color = HextechBg,
      fontSize = 11.sp,
      fontWeight = FontWeight.ExtraBold
    )
  }
}
