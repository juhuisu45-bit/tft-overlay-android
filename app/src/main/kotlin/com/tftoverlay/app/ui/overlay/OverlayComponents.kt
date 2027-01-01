package com.tftoverlay.app.ui.overlay

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import java.io.File
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import com.tftoverlay.app.data.AugmentGrade
import com.tftoverlay.app.data.AugmentInfo
import com.tftoverlay.app.data.BubbleShape
import com.tftoverlay.app.data.ChampionInfo
import com.tftoverlay.app.data.DeckTier
import com.tftoverlay.app.data.DeckUnit
import com.tftoverlay.app.data.OverlaySettings
import com.tftoverlay.app.data.ScreenScanResult
import com.tftoverlay.app.data.TftDeck
import com.tftoverlay.app.data.TftRepository
import com.tftoverlay.app.util.DeckAssistHelper
import com.tftoverlay.app.util.DeckItemMatchResult
import com.tftoverlay.app.util.KoreanSearch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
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

private val LolchessPanelBg = Color(0xFF15171D)
private val LolchessSurface = Color(0xFF1D2029)
private val LolchessDivider = Color(0xFF282C38)
private val LolchessHexGold = Color(0xFFC9A86A)

/**
 * 롤체지지 모바일 스타일 뾰족 육각형 테두리 배지 (플로팅 버블 & 좌상단 X 닫기 버튼 공용).
 */
@Composable
private fun HexagonFrameBox(
  widthDp: Int = 48,
  heightDp: Int = 52,
  backgroundColor: Color = Color(0xFF171921),
  borderColor: Color = LolchessHexGold,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  Box(
    modifier = modifier.size(width = widthDp.dp, height = heightDp.dp),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(2.dp)
        .clip(PointyHexagonShape)
        .background(backgroundColor),
      contentAlignment = Alignment.Center
    ) {
      content()
    }
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      val rOuter = min(size.width / sqrt(3f), size.height / 2f) * 0.96f
      val outerPath = Path().apply {
        for (i in 0 until 6) {
          val a = Math.toRadians((60 * i - 30).toDouble())
          val px = cx + rOuter * cos(a).toFloat()
          val py = cy + rOuter * sin(a).toFloat()
          if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
      }
      drawPath(outerPath, color = borderColor, style = Stroke(width = 3.6f))
    }
  }
}

val EquilateralTriangleShape = GenericShape { size, _ ->
  val w = size.width
  val h = size.height
  moveTo(w / 2f, h * 0.06f)
  lineTo(w * 0.96f, h * 0.92f)
  lineTo(w * 0.04f, h * 0.92f)
  close()
}

/**
 * 형태(동그라미/네모/육각형/세모), 테두리 색상(커스텀/없음), 크기(36~84dp)를 모두 반영하는
 * 공용 플로팅 위젯 아이콘 렌더러 (오버레이 버블 + 설정 실시간 미리보기 공용).
 */
@Composable
fun FloatingWidgetAvatar(
  shape: BubbleShape,
  borderColorHex: Long,
  sizeDp: Int,
  customIconPath: String? = null,
  customIconVersion: Long = 0L,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val clampedSize = sizeDp.coerceIn(36, 84)
  val boxWidth = clampedSize.dp
  val boxHeight = if (shape == BubbleShape.HEXAGON) (clampedSize * 1.08f).dp else clampedSize.dp
  val clipShape = when (shape) {
    BubbleShape.CIRCLE -> CircleShape
    BubbleShape.SQUARE -> RoundedCornerShape((clampedSize * 0.22f).dp)
    BubbleShape.HEXAGON -> PointyHexagonShape
    BubbleShape.TRIANGLE -> EquilateralTriangleShape
  }
  val hasBorder = borderColorHex != 0L
  val borderColor = if (hasBorder) Color(borderColorHex) else Color.Transparent

  Box(
    modifier = modifier.size(width = boxWidth, height = boxHeight),
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(if (hasBorder) 2.dp else 0.dp)
        .clip(clipShape)
        .background(Color(0xFF1A1E2B)),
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
          modifier = Modifier.fillMaxSize()
        )
      } else {
        val scale = clampedSize / 52f
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(top = if (shape == BubbleShape.TRIANGLE) (clampedSize * 0.20f).dp else 0.dp)
        ) {
          Text(
            text = "TFT",
            color = HextechGoldBright,
            fontSize = (11f * scale).coerceIn(8f, 16f).sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = (12f * scale).coerceIn(9f, 17f).sp
          )
          Text(
            text = "S19",
            color = HextechCyan,
            fontSize = (9f * scale).coerceIn(7f, 13f).sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (10f * scale).coerceIn(8f, 14f).sp
          )
        }
      }
    }

    // 선택된 형태에 꼭 맞는 깔끔한 단일 외곽선 (사진을 가리지 않음)
    if (hasBorder) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = (2.4f * density).coerceIn(3.5f, 8f)
        when (shape) {
          BubbleShape.CIRCLE -> {
            drawCircle(
              color = borderColor,
              radius = (min(size.width, size.height) - strokePx) / 2f,
              style = Stroke(width = strokePx)
            )
          }
          BubbleShape.SQUARE -> {
            val cr = size.width * 0.22f
            drawRoundRect(
              color = borderColor,
              topLeft = androidx.compose.ui.geometry.Offset(strokePx / 2f, strokePx / 2f),
              size = androidx.compose.ui.geometry.Size(size.width - strokePx, size.height - strokePx),
              cornerRadius = androidx.compose.ui.geometry.CornerRadius(cr, cr),
              style = Stroke(width = strokePx)
            )
          }
          BubbleShape.HEXAGON -> {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = min(size.width / sqrt(3f), size.height / 2f) - strokePx / 2f
            val p = Path().apply {
              for (i in 0 until 6) {
                val a = Math.toRadians((60 * i - 30).toDouble())
                val px = cx + r * cos(a).toFloat()
                val py = cy + r * sin(a).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
              }
              close()
            }
            drawPath(p, color = borderColor, style = Stroke(width = strokePx))
          }
          BubbleShape.TRIANGLE -> {
            val w = size.width
            val h = size.height
            val inset = strokePx / 2f
            val p = Path().apply {
              moveTo(w / 2f, h * 0.06f + inset)
              lineTo(w * 0.96f - inset, h * 0.92f - inset)
              lineTo(w * 0.04f + inset, h * 0.92f - inset)
              close()
            }
            drawPath(p, color = borderColor, style = Stroke(width = strokePx))
          }
        }
      }
    }
  }
}

/**
 * 게임 화면 위에 떠 있는 플로팅 위젯 (동그라미/네모/육각형/세모 + 커스텀 테두리색 + 커스텀 크기 + 터치 네모 리플 제거).
 */
@Composable
fun FloatingBubbleContent(
  pinnedDeckId: String?,
  settings: OverlaySettings,
  customIconPath: String? = null,
  customIconVersion: Long = 0L,
  onTap: () -> Unit,
  onDragStart: () -> Unit = {},
  onDragEnd: () -> Unit = {},
  onDragBy: (Float, Float) -> Unit
) {
  val pinnedDeck = remember(pinnedDeckId) { TftRepository.decks.find { it.id == pinnedDeckId } }
  var interactionTick by remember { mutableIntStateOf(0) }
  var isDragging by remember { mutableStateOf(false) }
  var isDimmed by remember { mutableStateOf(false) }

  // 3초간 조작이 없으면 자동으로 은은하게 반투명해져 게임 시야 방해 최소화
  LaunchedEffect(interactionTick, isDragging, settings.autoDimBubble) {
    if (!settings.autoDimBubble || isDragging) {
      isDimmed = false
    } else {
      isDimmed = false
      delay(3000L)
      isDimmed = true
    }
  }

  val bubbleAlpha by animateFloatAsState(
    targetValue = if (isDimmed) 0.46f else 1f,
    animationSpec = tween(durationMillis = 320),
    label = "bubbleAutoDim"
  )

  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .alpha(bubbleAlpha)
      .pointerInput(Unit) {
        detectDragGestures(
          onDragStart = {
            isDragging = true
            interactionTick++
            onDragStart()
          },
          onDragEnd = {
            isDragging = false
            interactionTick++
            onDragEnd()
          },
          onDragCancel = {
            isDragging = false
            interactionTick++
            onDragEnd()
          }
        ) { change, dragAmount ->
          change.consume()
          onDragBy(dragAmount.x, dragAmount.y)
        }
      }
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null
      ) {
        interactionTick++
        onTap()
      }
      .padding(2.dp)
  ) {
    FloatingWidgetAvatar(
      shape = settings.bubbleShape,
      borderColorHex = settings.bubbleBorderColorHex,
      sizeDp = settings.bubbleSizeDp,
      customIconPath = customIconPath,
      customIconVersion = customIconVersion
    )

    if (settings.showPinnedMiniBar && pinnedDeck != null) {
      Spacer(modifier = Modifier.width(6.dp))
      Column(
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .background(LolchessPanelBg.copy(alpha = 0.90f))
          .border(1.dp, LolchessHexGold.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
          .padding(horizontal = 8.dp, vertical = 5.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          CompactTierDot(pinnedDeck.tier)
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = pinnedDeck.name,
            color = Color.White,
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
            coreItems.forEach { item ->
              CachedIconImage(
                url = item.iconUrl,
                contentDescription = item.name,
                decodeSizePx = 40,
                modifier = Modifier
                  .size(15.dp)
                  .clip(RoundedCornerShape(3.dp))
                  .border(0.7.dp, LolchessHexGold.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
              )
            }
          }
        }
      }
    }
  }
}

/**
 * 플로팅 아이콘을 드래그할 때 화면 하단에 나타나는 반투명 '드래그해서 종료' 카드.
 */
@Composable
fun DismissZoneContent(isHovering: Boolean) {
  val cardBg = if (isHovering) Color(0xDD4C1A20) else Color(0xCC262930)
  val cardBorder = if (isHovering) DangerRed else Color(0x66FFFFFF)
  val circleBg = if (isHovering) DangerRed else Color(0xFF4D525E)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp)
      .height(100.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(cardBg)
      .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
    contentAlignment = Alignment.Center
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Box(
        modifier = Modifier
          .size(if (isHovering) 44.dp else 38.dp)
          .clip(CircleShape)
          .background(circleBg),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "드래그해서 종료",
          tint = Color.White,
          modifier = Modifier.size(if (isHovering) 24.dp else 20.dp)
        )
      }
      Spacer(modifier = Modifier.height(7.dp))
      Text(
        text = if (isHovering) "놓으면 종료" else "드래그해서 종료",
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold
      )
    }
  }
}

/**
 * 롤체지지 모바일 스타일 플로팅 오버레이 패널:
 * - 좌상단에 겹쳐 떠 있는 육각형 X 버튼 (탭하면 아이콘으로 축소, 현재 덱/레벨 유지)
 * - 기본 목록 뷰 ('v19.2b (시즌 19)' + 콤팩트 덱 리스트) <-> 덱 상세 뷰 ('목록 보기 >' + '팀 코드 복사' + 고정 챔피언 스트립 + '배치툴 ▾/▴')
 * - 우측 미니 툴 버튼으로 초성 검색 / 아이템 / 증강 / 확률표 / 스캔 즉시 전환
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
  val expandedDeckId by com.tftoverlay.app.overlay.OverlayStateStore.expandedDeckId.collectAsState()
  val isBuilderExpanded by com.tftoverlay.app.overlay.OverlayStateStore.isBuilderExpanded.collectAsState()
  val deckVersion by com.tftoverlay.app.overlay.OverlayStateStore.deckDataVersion.collectAsState()

  var inspectedChampion by remember { mutableStateOf<ChampionInfo?>(null) }
  var showSearchBar by remember { mutableStateOf(false) }
  var showItemMatcher by remember { mutableStateOf(false) }
  val heldComponents by com.tftoverlay.app.overlay.OverlayStateStore.heldComponents.collectAsState()
  val totalHeldCompCount = remember(heldComponents) { heldComponents.values.sum() }

  val activeDeck = remember(expandedDeckId, deckVersion) {
    expandedDeckId?.let { id -> TftRepository.decks.find { it.id == id } }
  }

  val config = LocalConfiguration.current
  val screenH = config.screenHeightDp
  val screenW = config.screenWidthDp
  val isLandscape = OverlayLayoutPolicy.isLandscape(screenW, screenH)

  val panelAlpha = if (embeddedMode) 1f else settings.opacity
  val isCompactSlim = !embeddedMode && selectedTab == 0 && activeDeck != null && !isBuilderExpanded
  val isLandscapeBuilder = isLandscape && !embeddedMode && selectedTab == 0 && activeDeck != null && isBuilderExpanded
  val listHeightDp = OverlayLayoutPolicy.listHeightDp(screenW, screenH)
  val detailHeightDp = OverlayLayoutPolicy.detailHeightDp(screenW, screenH, settings.panelSize)
  val toolHeightDp = OverlayLayoutPolicy.toolHeightDp(screenW, screenH)
  val hexBoardHeightDp = OverlayLayoutPolicy.hexBoardHeightDp(screenW, screenH, detailHeightDp)

  val panelHeightModifier = when {
    embeddedMode -> Modifier.fillMaxWidth().height(560.dp)
    isCompactSlim -> Modifier.fillMaxWidth().wrapContentHeight()
    selectedTab == 0 && activeDeck != null -> Modifier.fillMaxWidth().height(detailHeightDp.dp)
    selectedTab == 0 -> Modifier.fillMaxWidth().height(listHeightDp.dp)
    else -> Modifier.fillMaxWidth().height(toolHeightDp.dp)
  }
  val innerFillModifier = if (isCompactSlim) Modifier.fillMaxWidth().wrapContentHeight() else Modifier.fillMaxSize()

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .wrapContentHeight()
  ) {
    // 메인 다크 패널 카드 (좌상단 육각형 X 버튼이 살짝 겹쳐 올라가도록 여백 확보)
    Surface(
      modifier = panelHeightModifier
        .padding(
          start = if (embeddedMode) 0.dp else 10.dp,
          top = when {
            embeddedMode -> 0.dp
            isLandscapeBuilder -> 4.dp
            else -> 14.dp
          },
          end = if (embeddedMode) 0.dp else 2.dp
        )
        .clip(RoundedCornerShape(12.dp))
        .border(1.dp, LolchessDivider, RoundedCornerShape(12.dp)),
      color = LolchessPanelBg.copy(alpha = panelAlpha),
      shape = RoundedCornerShape(12.dp)
    ) {
      Box(modifier = innerFillModifier) {
        Column(modifier = innerFillModifier) {
          // 상단 헤더 바 (드래그 이동 가능)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .background(Color(0xFF1A1D25).copy(alpha = 0.98f))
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
              .padding(
                start = when {
                  embeddedMode -> 10.dp
                  isLandscapeBuilder -> 28.dp
                  else -> 44.dp
                },
                end = 8.dp,
                top = if (isLandscapeBuilder) 4.dp else 5.dp,
                bottom = if (isLandscapeBuilder) 4.dp else 5.dp
              ),
            verticalAlignment = Alignment.CenterVertically
          ) {
            when {
              selectedTab != 0 -> {
                Row(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { com.tftoverlay.app.overlay.OverlayStateStore.setSelectedTab(0) }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "목록 보기",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                  )
                }
                Spacer(modifier = Modifier.width(6.dp))
                val tabLabel = listOf("추천 덱", "아이템 조합표", "증강 티어표", "레벨별 확률표", "상점 스캔").getOrElse(selectedTab) { "" }
                Text(
                  text = tabLabel,
                  color = LolchessHexGold,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1
                )
                Spacer(modifier = Modifier.weight(1f))
              }

              activeDeck != null -> {
                val context = LocalContext.current
                if (isLandscapeBuilder) {
                  // 가로 배치툴 전용 통합 1줄 헤더: 상단 공간을 절약해 4x7 배치도 전체가 스크롤 없이 한눈에 들어오게 함
                  Row(
                    modifier = Modifier
                      .clip(RoundedCornerShape(5.dp))
                      .clickable { com.tftoverlay.app.overlay.OverlayStateStore.setExpandedDeckId(null) }
                      .padding(horizontal = 3.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "목록",
                      color = Color(0xFFD1D5DB),
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                      imageVector = Icons.Default.ChevronRight,
                      contentDescription = "목록으로",
                      tint = Color(0xFF9CA3AF),
                      modifier = Modifier.size(14.dp)
                    )
                  }
                  Spacer(modifier = Modifier.width(3.dp))
                  CompactTierDot(activeDeck.tier)
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = activeDeck.name,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Row(
                    modifier = Modifier
                      .clip(RoundedCornerShape(5.dp))
                      .background(Color(0xFF252933))
                      .border(0.8.dp, Color(0xFF393F4E), RoundedCornerShape(5.dp))
                      .clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("TFT Team Code", activeDeck.teamCode))
                        Toast.makeText(context, "팀 코드가 복사되었습니다", Toast.LENGTH_SHORT).show()
                      }
                      .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Default.ContentCopy,
                      contentDescription = "팀 코드 복사",
                      tint = Color(0xFFD1D5DB),
                      modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                      text = "코드",
                      color = Color(0xFFE5E7EB),
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                  Spacer(modifier = Modifier.width(4.dp))
                  Row(
                    modifier = Modifier
                      .clip(RoundedCornerShape(5.dp))
                      .background(LolchessSurface)
                      .border(0.8.dp, LolchessHexGold.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                      .clickable { com.tftoverlay.app.overlay.OverlayStateStore.toggleBuilderExpanded() }
                      .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "배치툴",
                      color = LolchessHexGold,
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Icon(
                      imageVector = Icons.Default.KeyboardArrowUp,
                      contentDescription = "배치툴 접기",
                      tint = LolchessHexGold,
                      modifier = Modifier.size(13.dp)
                    )
                  }
                } else {
                  Row(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .clickable { com.tftoverlay.app.overlay.OverlayStateStore.setExpandedDeckId(null) }
                      .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "목록 보기",
                      color = Color(0xFFD1D5DB),
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                      imageVector = Icons.Default.ChevronRight,
                      contentDescription = "목록으로",
                      tint = Color(0xFF9CA3AF),
                      modifier = Modifier.size(15.dp)
                    )
                  }
                  Spacer(modifier = Modifier.weight(1f))
                  // 팀 코드 복사 버튼 (영상 우측 상단 동일 스타일)
                  Row(
                    modifier = Modifier
                      .clip(RoundedCornerShape(6.dp))
                      .background(Color(0xFF252933))
                      .border(0.8.dp, Color(0xFF393F4E), RoundedCornerShape(6.dp))
                      .clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("TFT Team Code", activeDeck.teamCode))
                        Toast.makeText(context, "팀 코드가 복사되었습니다", Toast.LENGTH_SHORT).show()
                      }
                      .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Default.ContentCopy,
                      contentDescription = "팀 코드 복사",
                      tint = Color(0xFFD1D5DB),
                      modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "팀 코드 복사",
                      color = Color(0xFFE5E7EB),
                      fontSize = 10.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }
              }

              else -> {
                Text(
                  text = "v19.2b",
                  color = Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1
                )
                Spacer(modifier = Modifier.weight(1f))
                // 내 재료로 덱 각보기 토글
                val matcherActive = showItemMatcher || totalHeldCompCount > 0
                Text(
                  text = if (totalHeldCompCount > 0) "각보기($totalHeldCompCount)" else "각보기",
                  color = if (matcherActive) Color.Black else HextechGoldBright,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.ExtraBold,
                  modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (matcherActive) LolchessHexGold else Color(0xFF28241C))
                    .border(0.7.dp, LolchessHexGold.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                    .clickable { showItemMatcher = !showItemMatcher }
                    .padding(horizontal = 5.dp, vertical = 3.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                // 검색 토글
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (showSearchBar) LolchessHexGold else Color(0xFF252933))
                    .clickable { showSearchBar = !showSearchBar }
                    .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "검색",
                    tint = if (showSearchBar) Color.Black else Color(0xFFD1D5DB),
                    modifier = Modifier.size(13.dp)
                  )
                }
                Spacer(modifier = Modifier.width(3.dp))
                // 컴팩트 보조 툴 버튼 (아이템 / 증강 / 확률 / 스캔)
                listOf(1 to "템", 2 to "증강", 3 to "확률", 4 to "스캔").forEach { (idx, label) ->
                  Text(
                    text = label,
                    color = Color(0xFFD1D5DB),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                      .padding(start = 3.dp)
                      .clip(RoundedCornerShape(5.dp))
                      .background(Color(0xFF252933))
                      .clickable { com.tftoverlay.app.overlay.OverlayStateStore.setSelectedTab(idx) }
                      .padding(horizontal = 5.dp, vertical = 3.dp)
                  )
                }
                if (!embeddedMode) {
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = "${(settings.opacity * 100).toInt()}%",
                    color = HextechCyan,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                      .clip(RoundedCornerShape(5.dp))
                      .background(Color(0xFF252933))
                      .clickable {
                        val next = when {
                          settings.opacity > 0.85f -> 0.74f
                          settings.opacity > 0.65f -> 0.58f
                          else -> 0.94f
                        }
                        onOpacityChange(next)
                      }
                      .padding(horizontal = 5.dp, vertical = 3.dp)
                  )
                }
              }
            }
          }

          HorizontalDivider(color = LolchessDivider, thickness = 1.dp)

          // 메인 콘텐츠 영역
          when (selectedTab) {
            0 -> {
              if (activeDeck != null) {
                if (isBuilderExpanded || embeddedMode) {
                  Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    DedicatedDeckDetailView(
                      deck = activeDeck,
                      isBuilderExpanded = isBuilderExpanded,
                      onToggleBuilder = { com.tftoverlay.app.overlay.OverlayStateStore.toggleBuilderExpanded() },
                      onChampionClick = { inspectedChampion = it },
                      fillRemaining = true,
                      isLandscapeBuilder = isLandscapeBuilder,
                      hexBoardHeightDp = hexBoardHeightDp
                    )
                  }
                } else {
                  DedicatedDeckDetailView(
                    deck = activeDeck,
                    isBuilderExpanded = false,
                    onToggleBuilder = { com.tftoverlay.app.overlay.OverlayStateStore.toggleBuilderExpanded() },
                    onChampionClick = { inspectedChampion = it },
                    fillRemaining = false,
                    isLandscapeBuilder = false,
                    hexBoardHeightDp = hexBoardHeightDp
                  )
                }
              } else {
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                  CompactDeckListView(
                    pinnedDeckId = pinnedDeckId,
                    showSearchBar = showSearchBar,
                    showItemMatcher = showItemMatcher,
                    heldComponents = heldComponents,
                    isLandscape = isLandscape,
                    onSelectDeck = { deck ->
                      com.tftoverlay.app.overlay.OverlayStateStore.setExpandedDeckId(deck.id)
                      com.tftoverlay.app.overlay.OverlayStateStore.setBuilderExpanded(false)
                    },
                    onChampionClick = { inspectedChampion = it }
                  )
                }
              }
            }
            1 -> Box(modifier = Modifier.fillMaxWidth().weight(1f)) { ItemsTab(pinnedDeckId = pinnedDeckId) }
            2 -> Box(modifier = Modifier.fillMaxWidth().weight(1f)) { AugmentsTab(pinnedDeckId = pinnedDeckId) }
            3 -> Box(modifier = Modifier.fillMaxWidth().weight(1f)) { OddsTab() }
            4 -> Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
              SmartScanTab(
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

    // 좌상단 겹치는 육각형 X 버튼 (탭하면 아이콘으로 축소, 터치 시 네모 리플 제거)
    if (!embeddedMode) {
      val closeBorderCol = if (settings.bubbleBorderColorHex != 0L) {
        Color(settings.bubbleBorderColorHex)
      } else {
        LolchessHexGold
      }
      HexagonFrameBox(
        widthDp = if (isLandscapeBuilder) 34 else 44,
        heightDp = if (isLandscapeBuilder) 37 else 48,
        backgroundColor = Color(0xFF171A22),
        borderColor = closeBorderCol,
        modifier = Modifier
          .align(Alignment.TopStart)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { onCollapse() }
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = "오버레이 접기",
          tint = Color.White,
          modifier = Modifier.size(if (isLandscapeBuilder) 16.dp else 20.dp)
        )
      }
    }
  }
}

@Composable
private fun CompactTierDot(tier: DeckTier) {
  val bg = when (tier) {
    DeckTier.S -> Color(0xFFEC4899)
    DeckTier.A -> Color(0xFFA855F7)
    DeckTier.B -> Color(0xFF3B82F6)
    DeckTier.C -> Color(0xFF64748B)
  }
  Box(
    modifier = Modifier
      .size(16.dp)
      .clip(RoundedCornerShape(4.dp))
      .background(bg),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = tier.label,
      color = Color.White,
      fontSize = 9.sp,
      fontWeight = FontWeight.ExtraBold,
      lineHeight = 10.sp
    )
  }
}

/**
 * 롤체지지 모바일 스타일 컴팩트 추천 덱 리스트 (영상 00:07~00:12):
 * 한 화면에 3.5~4개 덱이 한눈에 보이고, 탭하면 전용 덱 상세 화면으로 전환.
 */
@Composable
private fun CompactDeckListView(
  pinnedDeckId: String?,
  showSearchBar: Boolean,
  showItemMatcher: Boolean,
  heldComponents: Map<String, Int>,
  isLandscape: Boolean,
  onSelectDeck: (TftDeck) -> Unit,
  onChampionClick: (ChampionInfo) -> Unit
) {
  val query by com.tftoverlay.app.overlay.OverlayStateStore.deckListQuery.collectAsState()
  val selectedTier by com.tftoverlay.app.overlay.OverlayStateStore.deckListSelectedTier.collectAsState()
  val lastViewedDeckId by com.tftoverlay.app.overlay.OverlayStateStore.lastViewedDeckId.collectAsState()
  val deckVersion by com.tftoverlay.app.overlay.OverlayStateStore.deckDataVersion.collectAsState()
  val hasHeldItems = heldComponents.values.sum() > 0

  val rankedDecks: List<DeckItemMatchResult> = remember(query, selectedTier, pinnedDeckId, deckVersion, heldComponents) {
    val base = TftRepository.decks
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
      .map { deck -> DeckAssistHelper.matchDeckWithComponents(deck, heldComponents) }

    if (hasHeldItems) {
      base.sortedWith(
        compareByDescending<DeckItemMatchResult> { it.craftableItems.size }
          .thenByDescending { it.matchPercent }
          .thenBy { it.deck.tier.ordinal }
      )
    } else {
      base.sortedByDescending { it.deck.id == pinnedDeckId }
    }
  }

  // 목록 재진입 시 직전 스크롤 위치 또는 보고 있던 조합 위치로 즉시 복원 (맨 위로 초기화 방지)
  val initialScroll = remember {
    val ensureLastViewed = com.tftoverlay.app.overlay.OverlayStateStore.consumeEnsureLastViewedDeckVisible()
    OverlayLayoutPolicy.resolveDeckListScrollTarget(
      deckIds = rankedDecks.map { it.deck.id },
      savedIndex = com.tftoverlay.app.overlay.OverlayStateStore.deckListScrollIndex.value,
      savedOffset = com.tftoverlay.app.overlay.OverlayStateStore.deckListScrollOffset.value,
      lastViewedDeckId = if (ensureLastViewed) com.tftoverlay.app.overlay.OverlayStateStore.lastViewedDeckId.value else null,
      estimatedVisibleRows = if (isLandscape) 2 else 3
    )
  }
  val listState = rememberLazyListState(
    initialFirstVisibleItemIndex = initialScroll.first,
    initialFirstVisibleItemScrollOffset = initialScroll.second
  )

  LaunchedEffect(listState) {
    snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
      .distinctUntilChanged()
      .collect { (index, offset) ->
        com.tftoverlay.app.overlay.OverlayStateStore.saveDeckListScroll(index, offset)
      }
  }

  var previousFilter by remember { mutableStateOf(query to selectedTier) }
  LaunchedEffect(query, selectedTier) {
    if (previousFilter != (query to selectedTier)) {
      previousFilter = query to selectedTier
      listState.scrollToItem(0, 0)
      com.tftoverlay.app.overlay.OverlayStateStore.saveDeckListScroll(0, 0)
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    // 1. 내 재료로 추천 덱 각보기 바 (8종 재료 톡톡 눌러 선택)
    if (showItemMatcher || hasHeldItems) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF191C25))
          .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = if (hasHeldItems) "내 재료 ${heldComponents.values.sum()}개 기준 추천 순 정렬됨" else "보유 재료를 탭하면 맞는 덱을 자동 추천해요",
            color = if (hasHeldItems) SuccessGreen else LolchessHexGold,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold
          )
          if (hasHeldItems) {
            Text(
              text = "초기화",
              color = HextechCyan,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF252933))
                .clickable { com.tftoverlay.app.overlay.OverlayStateStore.clearHeldComponents() }
                .padding(horizontal = 6.dp, vertical = 2.dp)
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          TftRepository.components.forEach { comp ->
            val cnt = heldComponents[comp.id] ?: 0
            Box(
              modifier = Modifier
                .size(34.dp)
                .clickable { com.tftoverlay.app.overlay.OverlayStateStore.cycleHeldComponent(comp.id) },
              contentAlignment = Alignment.Center
            ) {
              CachedIconImage(
                url = comp.iconUrl,
                contentDescription = comp.shortName,
                decodeSizePx = 64,
                modifier = Modifier
                  .size(28.dp)
                  .alpha(if (cnt > 0 || !hasHeldItems) 1f else 0.45f)
                  .clip(CircleShape)
                  .border(
                    width = if (cnt > 0) 2.dp else 1.dp,
                    color = if (cnt > 0) LolchessHexGold else Color(comp.badgeColorHex).copy(alpha = 0.6f),
                    shape = CircleShape
                  )
              )
              if (cnt > 0) {
                Box(
                  modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(LolchessHexGold)
                    .border(0.8.dp, Color.Black, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = "$cnt",
                    color = Color.Black,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 9.sp
                  )
                }
              }
            }
          }
        }
      }
      HorizontalDivider(color = LolchessDivider, thickness = 1.dp)
    }

    if (showSearchBar || query.isNotEmpty() || selectedTier != null) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(Color(0xFF1A1D25))
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .height(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(LolchessPanelBg)
            .border(1.dp, LolchessDivider, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = TextMuted
          )
          Spacer(modifier = Modifier.width(5.dp))
          Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
              Text("초성 검색 (예: ㅋㅇㄴ, ㅅㅁㅊ)", fontSize = 10.sp, color = TextMuted, maxLines = 1)
            }
            BasicTextField(
              value = query,
              onValueChange = { com.tftoverlay.app.overlay.OverlayStateStore.setDeckListQuery(it) },
              singleLine = true,
              cursorBrush = SolidColor(LolchessHexGold),
              textStyle = TextStyle(color = Color.White, fontSize = 11.sp),
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
        listOf(null to "전체", DeckTier.S to "S", DeckTier.A to "A", DeckTier.B to "B", DeckTier.C to "C").forEach { (tier, label) ->
          val active = selectedTier == tier
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(5.dp))
              .background(if (active) LolchessHexGold else Color(0xFF252933))
              .clickable { com.tftoverlay.app.overlay.OverlayStateStore.setDeckListSelectedTier(tier) }
              .padding(horizontal = 6.dp, vertical = 6.dp)
          ) {
            Text(
              text = label,
              color = if (active) Color.Black else Color(0xFFD1D5DB),
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
      HorizontalDivider(color = LolchessDivider, thickness = 1.dp)
    }

    LazyColumn(
      state = listState,
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 8.dp)
    ) {
      itemsIndexed(
        rankedDecks,
        key = { idx, match -> "${match.deck.id}_$idx" },
        contentType = { _, _ -> "compact_deck_row" }
      ) { _, match ->
        CompactDeckRow(
          deck = match.deck,
          itemMatch = if (hasHeldItems) match else null,
          isLastViewed = match.deck.id == lastViewedDeckId,
          onClick = {
            com.tftoverlay.app.overlay.OverlayStateStore.saveDeckListScroll(
              listState.firstVisibleItemIndex,
              listState.firstVisibleItemScrollOffset
            )
            onSelectDeck(match.deck)
          },
          onChampionClick = onChampionClick
        )
        HorizontalDivider(color = LolchessDivider.copy(alpha = 0.8f), thickness = 1.dp)
      }
    }
  }
}

@Composable
private fun CompactDeckRow(
  deck: TftDeck,
  itemMatch: DeckItemMatchResult? = null,
  isLastViewed: Boolean = false,
  onClick: () -> Unit,
  onChampionClick: (ChampionInfo) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(if (isLastViewed) Color(0xFF1F2433) else Color.Transparent)
      .drawBehind {
        if (isLastViewed) {
          drawRect(
            color = LolchessHexGold,
            topLeft = androidx.compose.ui.geometry.Offset.Zero,
            size = androidx.compose.ui.geometry.Size(2.5.dp.toPx(), size.height)
          )
        }
      }
      .clickable { onClick() }
      .padding(horizontal = 8.dp, vertical = 7.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      CompactTierDot(deck.tier)
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = deck.name,
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )
      Spacer(modifier = Modifier.width(4.dp))
      if (itemMatch != null) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
          val badgeBg = when {
            itemMatch.matchPercent >= 80 -> Color(0xFF065F46)
            itemMatch.matchPercent >= 50 -> Color(0xFF713F12)
            else -> Color(0xFF242834)
          }
          val badgeTxt = when {
            itemMatch.matchPercent >= 80 -> Color(0xFF6EE7B7)
            itemMatch.matchPercent >= 50 -> Color(0xFFFDE68A)
            else -> TextMuted
          }
          Text(
            text = if (itemMatch.craftableItems.isNotEmpty()) {
              "일치 ${itemMatch.matchPercent}% · 제작 ${itemMatch.craftableItems.size}"
            } else {
              "일치 ${itemMatch.matchPercent}%"
            },
            color = badgeTxt,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(badgeBg)
              .padding(horizontal = 5.dp, vertical = 2.dp)
          )
          itemMatch.craftableItems.take(2).forEach { ci ->
            CachedIconImage(
              url = ci.iconUrl,
              contentDescription = ci.name,
              decodeSizePx = 36,
              modifier = Modifier
                .size(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .border(0.7.dp, SuccessGreen, RoundedCornerShape(3.dp))
            )
          }
        }
      } else {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
          deck.traits.take(3).forEach { tr ->
            Text(
              text = tr,
              color = Color(0xFFD1D5DB),
              fontSize = 8.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF242834))
                .padding(horizontal = 4.dp, vertical = 1.dp)
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(4.dp))

    val orderedUnits = remember(deck.id, deck.finalUnits) { deck.finalUnits.sortedByCost() }
    Row(
      horizontalArrangement = Arrangement.spacedBy(3.dp),
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
    ) {
      orderedUnits.forEach { (unit, champ) ->
        ChampionPortraitStripTile(
          unit = unit,
          champion = champ,
          onClick = { onChampionClick(champ) }
        )
      }
    }
  }
}

/**
 * 롤체지지 모바일 스타일 덱 상세 화면 (영상 00:15~00:31):
 * 1) 상단 고정 헤더: 덱 이름 + 시너지 + 최종 챔피언 스트립 + '배치툴 ▾/▴' 토글 바
 * 2) '배치툴' 펼침 시 스크롤 영역:
 *    Lv.5~10 탭 -> 4x7 육각 배치도 -> 현재 레벨 활성 시너지 줄 -> 증강체 -> 아이템 조합표 -> 해금 조건 -> 개요 & 챔피언별 아이템
 */
@Composable
private fun DedicatedDeckDetailView(
  deck: TftDeck,
  isBuilderExpanded: Boolean,
  onToggleBuilder: () -> Unit,
  onChampionClick: (ChampionInfo) -> Unit,
  fillRemaining: Boolean,
  isLandscapeBuilder: Boolean = false,
  hexBoardHeightDp: Int = 206
) {
  val deckVersion by com.tftoverlay.app.overlay.OverlayStateStore.deckDataVersion.collectAsState()
  val availableLevels = remember(deck.id, deckVersion) { deck.levelLineups.keys.sorted() }
  val levelMap by com.tftoverlay.app.overlay.OverlayStateStore.selectedLevelByDeck.collectAsState()
  val selectedLevel = levelMap[deck.id] ?: (availableLevels.firstOrNull() ?: 5)
  val levelUnits = deck.levelLineups[selectedLevel] ?: deck.finalUnits
  val unlockableChamps = remember(deck.id, deckVersion) { TftRepository.unlockableChampionsInDeck(deck) }
  val orderedDetailUnits = remember(deck.id, deck.finalUnits) { deck.finalUnits.sortedByCost() }

  // 현재 선택된 레벨(Lv.5~10)의 보드 기물들로부터 활성 시너지 자동 집계
  val activeTraits = remember(deck.id, selectedLevel, deckVersion) {
    val counts = linkedMapOf<String, Int>()
    levelUnits.map { it.championId }.distinct().forEach { cid ->
      val champ = TftRepository.findChampion(cid) ?: return@forEach
      champ.traits.forEach { tr ->
        counts[tr] = (counts[tr] ?: 0) + 1
      }
    }
    counts.entries
      .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
      .take(7)
  }

  Column(modifier = if (fillRemaining) Modifier.fillMaxSize() else Modifier.fillMaxWidth().wrapContentHeight()) {
    if (isLandscapeBuilder) {
      // 가로 배치툴 모드: 덱명/배치툴 접기는 상단 통합 헤더에 두고, 완성본 챔피언 스트립은 상단에 고정!
      Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
          .fillMaxWidth()
          .background(LolchessPanelBg)
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 6.dp, vertical = 2.dp)
      ) {
        orderedDetailUnits.forEach { (unit, champ) ->
          ChampionPortraitStripTile(
            unit = unit,
            champion = champ,
            ultraCompact = true,
            onClick = { onChampionClick(champ) }
          )
        }
      }
      HorizontalDivider(color = LolchessDivider, thickness = 1.dp)
    } else {
      // 상단 고정 블록 (배치툴이 열려 있으면 얇게 압축해서 4열 육각 배치도 전체가 한눈에 보이게!)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(LolchessPanelBg)
          .padding(horizontal = 8.dp, vertical = if (isBuilderExpanded) 3.dp else 6.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          CompactTierDot(deck.tier)
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = deck.name,
            color = Color.White,
            fontSize = if (isBuilderExpanded) 11.5.sp else 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            deck.traits.take(3).forEach { tr ->
              Text(
                text = tr,
                color = Color(0xFFD1D5DB),
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(Color(0xFF242834))
                  .padding(horizontal = 4.dp, vertical = 1.dp)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(if (isBuilderExpanded) 2.dp else 4.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(3.dp),
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
        ) {
          orderedDetailUnits.forEach { (unit, champ) ->
            ChampionPortraitStripTile(
              unit = unit,
              champion = champ,
              compact = isBuilderExpanded,
              onClick = { onChampionClick(champ) }
            )
          }
        }
      }

      // '배치툴 ▾ / ▴' 초슬림 토글 바
      HorizontalDivider(color = LolchessDivider, thickness = 1.dp)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(LolchessSurface)
          .clickable { onToggleBuilder() }
          .padding(vertical = if (isBuilderExpanded) 3.dp else 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "배치툴",
          color = Color(0xFFE5E7EB),
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
          imageVector = if (isBuilderExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
          contentDescription = "배치툴 열기/닫기",
          tint = Color(0xFFD1D5DB),
          modifier = Modifier.size(14.dp)
        )
      }
    }

    // '배치툴' 펼침 시 스크롤 가능한 상세 콘텐츠 (4열 배치도 전체가 스크롤 없이 한눈에 들어오도록 슬림 배치)
    if (isBuilderExpanded) {
      if (!isLandscapeBuilder) {
        HorizontalDivider(color = LolchessDivider, thickness = 1.dp)
      }
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 6.dp, vertical = if (isLandscapeBuilder) 2.dp else 3.dp),
        verticalArrangement = Arrangement.spacedBy(if (isLandscapeBuilder) 3.dp else 5.dp)
      ) {
        // 1. Lv.5 ~ Lv.10 초슬림 탭 바
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly
        ) {
          availableLevels.forEach { lv ->
            val active = selectedLevel == lv
            Column(
              modifier = Modifier
                .weight(1f)
                .clickable { com.tftoverlay.app.overlay.OverlayStateStore.setSelectedLevelForDeck(deck.id, lv) }
                .padding(top = if (isLandscapeBuilder) 1.dp else 2.dp),
              horizontalAlignment = Alignment.CenterHorizontally
            ) {
              Text(
                text = "Lv.$lv",
                color = if (active) Color.White else Color(0xFF7B8190),
                fontSize = if (isLandscapeBuilder) 9.5.sp else 10.sp,
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium
              )
              Spacer(modifier = Modifier.height(if (isLandscapeBuilder) 2.dp else 3.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(2.dp)
                  .background(if (active) Color.White else Color.Transparent)
              )
            }
          }
        }

        // 2. 4x7 육각형 배치도
        HexBoardCanvas(
          units = levelUnits,
          onChampionClick = onChampionClick,
          boardHeight = hexBoardHeightDp.dp
        )

        // 3. 현재 레벨 활성 시너지 줄 (영상 00:16~00:21 배치도 바로 아래)
        if (activeTraits.isNotEmpty()) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(vertical = 2.dp)
          ) {
            activeTraits.forEach { (traitName, count) ->
              val badgeColor = when {
                count >= 5 -> Color(0xFFF59E0B)
                count >= 3 -> Color(0xFF94A3B8)
                count >= 2 -> Color(0xFFB45309)
                else -> Color(0xFF374151)
              }
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(Color(0xFF1D202A))
                  .border(0.8.dp, badgeColor.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                  .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(
                  modifier = Modifier
                    .size(8.dp)
                    .clip(PointyHexagonShape)
                    .background(badgeColor)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "$traitName $count",
                  color = Color(0xFFE5E7EB),
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold
                )
              }
            }
          }
        }

        // 3.5 라운드별 레벨업·리롤 1줄 치트시트 (Feature 5)
        val tempoLine = remember(deck.id, deckVersion) { DeckAssistHelper.tempoCheatSheet(deck) }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF1A202E))
            .border(0.8.dp, HextechCyan.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "⏱ 템포",
            color = HextechCyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = tempoLine,
            color = Color(0xFFE5E7EB),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
        }

        // 4. 증강체 + 재료 개수(자동 차감) + 2열 아이템 조합표(완성 체크)
        DeckAugmentsAndItemsSection(deck = deck)

        // 5. 🔒 해금 조건 (영상 00:23, 00:30)
        if (unlockableChamps.isNotEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(Color(0xFF1B1E27))
              .border(1.dp, LolchessDivider, RoundedCornerShape(8.dp))
              .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(13.dp)
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text = "해금 조건",
                color = Color(0xFFD1D5DB),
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
                  .padding(vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                CachedIconImage(
                  url = champ.portraitUrl,
                  contentDescription = champ.name,
                  decodeSizePx = 80,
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
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 14.sp
                  )
                }
              }
            }
          }
        }

        // 6. 개요 & 핵심 챔피언 아이템 가이드 (영상 00:24~00:26)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1B1E27))
            .border(1.dp, LolchessDivider, RoundedCornerShape(8.dp))
            .padding(9.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Text(
            text = deck.name,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
          )
          Text(
            text = "개요",
            color = Color(0xFFD1D5DB),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "• 운영 스타일: ${deck.playstyle} · 평균 등수 ${deck.avgPlace}위\n• 핵심 운영: ${deck.guideTips}",
            color = Color(0xFFB8BFCC),
            fontSize = 10.5.sp,
            lineHeight = 15.sp
          )

          val carryUnits = remember(deck.id, deck.finalUnits) {
            deck.finalUnits
              .filter { it.itemIds.isNotEmpty() }
              .sortedByCost()
              .take(4)
          }
          if (carryUnits.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "챔피언 & 아이템",
              color = Color(0xFFD1D5DB),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
            carryUnits.forEach { (cu, cInfo) ->
              val mainNames = cu.itemIds.mapNotNull { TftRepository.findCompletedItem(it)?.name }
              val altNames = cInfo.recommendedItemIds
                .filterNot { cu.itemIds.contains(it) }
                .take(3)
                .mapNotNull { TftRepository.findCompletedItem(it)?.name }
              Text(
                text = "[${cInfo.cost}코 ${cInfo.name}] 주요: ${mainNames.joinToString(", ")}" +
                  if (altNames.isNotEmpty()) " / 대체: ${altNames.joinToString(", ")}" else "",
                color = Color(0xFFB8BFCC),
                fontSize = 10.sp,
                lineHeight = 14.sp,
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable { onChampionClick(cInfo) }
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
      }
    }
  }
}

/**
 * 롤체지지 스타일 증강체 + 재료 개수 + 2열 완성 아이템 조합표 섹션.
 */
@Composable
private fun DeckAugmentsAndItemsSection(deck: TftDeck) {
  var selectedAugmentTip by remember(deck.id) { mutableStateOf<String?>(null) }
  val allCheckedMap by com.tftoverlay.app.overlay.OverlayStateStore.checkedItemsByDeck.collectAsState()
  val checkedCounts = allCheckedMap[deck.id] ?: emptyMap()

  val allDeckItemIds = remember(deck.id, deck.finalUnits) {
    deck.finalUnits.flatMap { it.itemIds }
  }
  val neededCountByItemId = remember(allDeckItemIds) {
    val map = linkedMapOf<String, Int>()
    allDeckItemIds.forEach { id -> map[id] = (map[id] ?: 0) + 1 }
    map
  }
  val uniqueCompletedItems = remember(neededCountByItemId) {
    neededCountByItemId.keys.mapNotNull { TftRepository.findCompletedItem(it) }
  }
  val remainingInfo = remember(deck.id, allDeckItemIds, checkedCounts) {
    DeckAssistHelper.computeRemainingComponents(deck, checkedCounts)
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(8.dp))
      .background(Color(0xFF1B1E27))
      .border(1.dp, LolchessDivider, RoundedCornerShape(8.dp))
      .padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    // 1. 증강체
    if (deck.recommendedAugments.isNotEmpty()) {
      Text(
        text = "증강체",
        color = Color(0xFFD1D5DB),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
      ) {
        deck.recommendedAugments.forEach { augName ->
          val matched = TftRepository.augments.find {
            it.name.contains(augName) || augName.contains(it.name.substringBefore(" "))
          }
          val accentCol = matched?.let { Color(it.grade.colorHex) } ?: LolchessHexGold
          Column(
            modifier = Modifier
              .width(56.dp)
              .clickable {
                selectedAugmentTip = if (matched != null) {
                  "${matched.name} (${matched.grade.label} · ${matched.tier.label}티어): ${matched.description}"
                } else {
                  "$augName: 이 덱의 핵심 시너지/템포와 잘 맞는 추천 증강체입니다."
                }
              },
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(accentCol.copy(alpha = 0.16f))
                .border(1.2.dp, accentCol.copy(alpha = 0.85f), RoundedCornerShape(7.dp)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = augName,
                tint = accentCol,
                modifier = Modifier.size(18.dp)
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = augName,
              color = Color(0xFFD1D5DB),
              fontSize = 9.sp,
              lineHeight = 11.sp,
              fontWeight = FontWeight.Medium,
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
          fontSize = 9.5.sp,
          lineHeight = 13.sp,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF12141B))
            .padding(6.dp)
        )
      }
    }

    if (uniqueCompletedItems.isNotEmpty()) {
      HorizontalDivider(color = LolchessDivider, thickness = 1.dp)

      // 2. 남은 초밥집 재료 헤더 + 초기화 + 실시간 차감 배지 줄
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = if (remainingInfo.totalItemsChecked > 0) {
            "남은 초밥 재료 (완성 ${remainingInfo.totalItemsChecked}/${remainingInfo.totalItemsNeeded})"
          } else {
            "초밥 재료 · 아래 완성템 탭하면 자동 차감"
          },
          color = if (remainingInfo.totalItemsChecked > 0) SuccessGreen else Color(0xFF9CA3AF),
          fontSize = 9.5.sp,
          fontWeight = FontWeight.Bold
        )
        if (remainingInfo.totalItemsChecked > 0) {
          Text(
            text = "초기화",
            color = HextechCyan,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(Color(0xFF252933))
              .clickable { com.tftoverlay.app.overlay.OverlayStateStore.clearCheckedItemsForDeck(deck.id) }
              .padding(horizontal = 6.dp, vertical = 2.dp)
          )
        }
      }

      if (remainingInfo.remainingByComponent.isNotEmpty()) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
          remainingInfo.remainingByComponent.forEach { (comp, remCount) ->
            val finished = remCount <= 0
            Box(modifier = Modifier.size(30.dp)) {
              CachedIconImage(
                url = comp.iconUrl,
                contentDescription = comp.shortName,
                decodeSizePx = 64,
                modifier = Modifier
                  .size(26.dp)
                  .alpha(if (finished) 0.35f else 1f)
                  .clip(CircleShape)
                  .border(1.2.dp, if (finished) SuccessGreen else Color(comp.badgeColorHex), CircleShape)
              )
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(if (finished) SuccessGreen else Color(0xFF101218))
                  .border(1.dp, if (finished) Color.White else Color(0xFFD1D5DB), CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = if (finished) "✓" else "$remCount",
                  color = if (finished) Color.Black else Color.White,
                  fontSize = 8.sp,
                  fontWeight = FontWeight.ExtraBold,
                  lineHeight = 9.sp
                )
              }
            }
          }
        }
      }

      // 3. 조합 완성 아이템 2열 조합표 (탭하면 완성 체크 & 위 재료에서 자동 차감!)
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        uniqueCompletedItems.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            pair.forEach { item ->
              val c1 = TftRepository.findComponent(item.comp1Id)
              val c2 = TftRepository.findComponent(item.comp2Id)
              val neededCnt = neededCountByItemId[item.id] ?: 1
              val doneCnt = (checkedCounts[item.id] ?: 0).coerceIn(0, neededCnt)
              val isAllDone = doneCnt >= neededCnt
              val isPartial = doneCnt in 1 until neededCnt

              Row(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(5.dp))
                  .background(
                    when {
                      isAllDone -> Color(0xFF13261F)
                      isPartial -> Color(0xFF242218)
                      else -> Color.Transparent
                    }
                  )
                  .border(
                    width = if (isAllDone || isPartial) 0.8.dp else 0.dp,
                    color = when {
                      isAllDone -> SuccessGreen.copy(alpha = 0.7f)
                      isPartial -> LolchessHexGold.copy(alpha = 0.7f)
                      else -> Color.Transparent
                    },
                    shape = RoundedCornerShape(5.dp)
                  )
                  .clickable {
                    com.tftoverlay.app.overlay.OverlayStateStore.cycleCheckedItem(deck.id, item.id, neededCnt)
                  }
                  .padding(horizontal = 3.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Box(modifier = Modifier.size(22.dp)) {
                  CachedIconImage(
                    url = item.iconUrl,
                    contentDescription = item.name,
                    decodeSizePx = 48,
                    modifier = Modifier
                      .fillMaxSize()
                      .alpha(if (isAllDone) 0.45f else 1f)
                      .clip(RoundedCornerShape(4.dp))
                      .border(0.8.dp, if (isAllDone) SuccessGreen else LolchessHexGold.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                  )
                  if (isAllDone) {
                    Box(
                      modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(4.dp)),
                      contentAlignment = Alignment.Center
                    ) {
                      Text("✓", color = SuccessGreen, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                  }
                }
                Spacer(modifier = Modifier.width(5.dp))
                val labelText = when {
                  neededCnt > 1 && doneCnt > 0 -> "${item.name} ($doneCnt/$neededCnt)"
                  neededCnt > 1 -> "${item.name} ×$neededCnt"
                  else -> item.name
                }
                Text(
                  text = labelText,
                  color = if (isAllDone) Color(0xFF6EE7B7) else Color(0xFFE5E7EB),
                  fontSize = 9.5.sp,
                  fontWeight = if (isAllDone || isPartial) FontWeight.Bold else FontWeight.Medium,
                  textDecoration = if (isAllDone) TextDecoration.LineThrough else TextDecoration.None,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(3.dp))
                if (c1 != null) {
                  CachedIconImage(
                    url = c1.iconUrl,
                    contentDescription = c1.shortName,
                    decodeSizePx = 40,
                    modifier = Modifier.size(14.dp).alpha(if (isAllDone) 0.4f else 1f).clip(CircleShape)
                  )
                }
                Text("+", color = TextMuted, fontSize = 8.5.sp, modifier = Modifier.padding(horizontal = 1.dp))
                if (c2 != null) {
                  CachedIconImage(
                    url = c2.iconUrl,
                    contentDescription = c2.shortName,
                    decodeSizePx = 40,
                    modifier = Modifier.size(14.dp).alpha(if (isAllDone) 0.4f else 1f).clip(CircleShape)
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
 * 챔피언 리스트를 1골드 -> 2골드 -> 3골드 -> 4골드 -> 5골드 -> 7골드 순으로 정렬 (롤체지지 동일).
 */
private fun List<DeckUnit>.sortedByCost(): List<Pair<DeckUnit, ChampionInfo>> {
  return mapNotNull { unit ->
    val champ = TftRepository.findChampion(unit.championId) ?: return@mapNotNull null
    unit to champ
  }.sortedWith(
    compareBy<Pair<DeckUnit, ChampionInfo>>(
      { if (it.second.cost <= 0) 99 else it.second.cost },
      { it.second.isUnlockable },
      { it.second.name }
    )
  )
}

/**
 * 롤체지지 스타일 콤팩트 챔피언 타일 (한 줄에 8~9명이 깔끔하게 배치):
 * [별 ★★★] -> [38dp 초상화 + 자물쇠 + 이름] -> [하단 아이템 아이콘 1~3개]
 */
@Composable
private fun ChampionPortraitStripTile(
  unit: DeckUnit,
  champion: ChampionInfo,
  compact: Boolean = false,
  ultraCompact: Boolean = false,
  onClick: () -> Unit
) {
  val borderCol = costColor(champion.cost)
  val tileW = when {
    ultraCompact -> 33.dp
    compact -> 34.dp
    else -> 39.dp
  }
  val portraitSize = when {
    ultraCompact -> 30.dp
    compact -> 33.dp
    else -> 38.dp
  }
  val itemSize = when {
    ultraCompact -> 9.5.dp
    compact -> 10.dp
    else -> 12.dp
  }
  val starsHeight = when {
    ultraCompact -> 7.dp
    compact -> 9.dp
    else -> 10.dp
  }
  val starFont = when {
    ultraCompact -> 6.5.sp
    compact -> 7.sp
    else -> 7.5.sp
  }
  val nameFont = when {
    ultraCompact -> 6.5.sp
    compact -> 7.sp
    else -> 7.5.sp
  }
  val lockSize = when {
    ultraCompact -> 9.5.dp
    compact -> 10.dp
    else -> 12.dp
  }
  val lockIconSize = when {
    ultraCompact -> 6.dp
    compact -> 6.5.dp
    else -> 7.5.dp
  }
  val itemsRowHeight = when {
    ultraCompact -> 10.dp
    compact -> 11.dp
    else -> 13.dp
  }
  Column(
    modifier = Modifier
      .width(tileW)
      .clickable { onClick() },
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(modifier = Modifier.height(starsHeight), contentAlignment = Alignment.Center) {
      if (unit.targetStars >= 3) {
        Text(
          text = "★★★",
          color = Color(0xFFFBBF24),
          fontSize = starFont,
          lineHeight = 7.5.sp,
          fontWeight = FontWeight.ExtraBold
        )
      }
    }

    Box(
      modifier = Modifier
        .size(portraitSize)
        .clip(RoundedCornerShape(5.dp))
        .border(1.5.dp, borderCol, RoundedCornerShape(5.dp))
        .background(LolchessPanelBg)
    ) {
      CachedIconImage(
        url = champion.portraitUrl,
        contentDescription = champion.name,
        decodeSizePx = 96,
        modifier = Modifier.fillMaxSize()
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(PortraitScrimBrush)
      )
      Text(
        text = champion.name,
        color = Color.White,
        fontSize = nameFont,
        lineHeight = 7.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 1.dp, vertical = 1.dp)
      )

      if (champion.isUnlockable) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(1.dp)
            .size(lockSize)
            .clip(RoundedCornerShape(3.dp))
            .background(Color.Black.copy(alpha = 0.84f))
            .border(0.7.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(3.dp)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "해금 필요",
            tint = Color.White,
            modifier = Modifier.size(lockIconSize)
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(if (compact || ultraCompact) 1.dp else 2.dp))
    Row(
      modifier = Modifier.height(itemsRowHeight),
      horizontalArrangement = Arrangement.spacedBy(1.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      unit.itemIds.take(3).forEach { itemId ->
        val item = TftRepository.findCompletedItem(itemId)
        if (item != null) {
          CachedIconImage(
            url = item.iconUrl,
            contentDescription = item.name,
            decodeSizePx = 36,
            modifier = Modifier
              .size(itemSize)
              .clip(RoundedCornerShape(2.dp))
              .border(0.5.dp, LolchessHexGold.copy(alpha = 0.75f), RoundedCornerShape(2.dp))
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
      itemsIndexed(
        results,
        key = { idx, item -> "${item.id}_$idx" },
        contentType = { _, _ -> "item_row" }
      ) { _, item ->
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
      itemsIndexed(
        filtered,
        key = { idx, aug -> "${aug.id}_$idx" },
        contentType = { _, _ -> "augment_card" }
      ) { _, aug ->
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
