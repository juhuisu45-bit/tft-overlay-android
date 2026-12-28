package com.tftoverlay.app.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.tftoverlay.app.data.ChampionInfo
import com.tftoverlay.app.data.DeckUnit
import com.tftoverlay.app.data.TftRepository
import com.tftoverlay.app.ui.theme.HextechBg
import com.tftoverlay.app.ui.theme.HextechBorder
import com.tftoverlay.app.ui.theme.costColor
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 뾰족한 상단 정육각형 클리핑 Shape.
 */
val PointyHexagonShape = GenericShape { size, _ ->
  val cx = size.width / 2f
  val cy = size.height / 2f
  val radius = min(size.width / sqrt(3f), size.height / 2f)
  for (i in 0 until 6) {
    val angle = Math.toRadians((60 * i - 30).toDouble())
    val px = cx + radius * cos(angle).toFloat()
    val py = cy + radius * sin(angle).toFloat()
    if (i == 0) moveTo(px, py) else lineTo(px, py)
  }
  close()
}

private val HexNameScrim = Brush.verticalGradient(
  colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.86f))
)

private val StarShadow = Shadow(
  color = Color.Black,
  offset = Offset(0f, 1.5f),
  blurRadius = 3.5f
)

private val NameShadow = Shadow(
  color = Color.Black,
  offset = Offset(0f, 1f),
  blurRadius = 2.5f
)

/**
 * 롤체지지 모바일 스타일 4행 × 7열 정육각형 배치도:
 * - 정육각형 6방향 균일 간격 (수평/대각선 이격 동일, 찌그러짐 없음)
 * - 엄격한 4단계 렌더 우선순위(zIndex):
 *   0: 빈 육각 그리드
 *   1: 모든 챔피언 초상화 + 코스트 테두리 + 이름
 *   4: 해금 자물쇠(🔒)
 *   6: 상단 별(★/★★/★★★) — 배경 박스 없이 깔끔한 외곽 그림자
 *  10: 하단 아이템 아이콘 (항상 최상단 우선 렌더 -> 아래/옆 챔피언 육각형·별 위로 또렷하게 표시)
 */
@Composable
fun HexBoardCanvas(
  units: List<DeckUnit>,
  onChampionClick: (ChampionInfo) -> Unit,
  modifier: Modifier = Modifier
) {
  val rows = 4
  val cols = 7

  val config = LocalConfiguration.current
  val isLandscape = config.screenWidthDp > config.screenHeightDp

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(if (isLandscape) 166.dp else 206.dp)
      .background(Color(0xFF10131A), RoundedCornerShape(8.dp))
      .border(1.dp, HextechBorder.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
      .padding(horizontal = 4.dp, vertical = 6.dp)
  ) {
    val density = LocalDensity.current
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }

    // 상단 별(★★★)과 하단 아이템 아이콘 여유 공간 확보
    val topMarginPx = with(density) { 5.dp.toPx() }
    val bottomMarginPx = with(density) { 6.dp.toPx() }
    val usableH = (heightPx - topMarginPx - bottomMarginPx).coerceAtLeast(40f)

    // 6방향 간격이 완벽하게 동일한 정육각형 기하학:
    // 가로 중심 간격 = sqrt(3) * stepR, 세로 중심 간격 = 1.5 * stepR
    val stepRByW = widthPx / ((cols + 0.5f) * sqrt(3f))
    val stepRByH = usableH / (1.5f * (rows - 1) + 2f)
    val stepR = minOf(stepRByW, stepRByH)

    val pitchX = sqrt(3f) * stepR
    val pitchY = 1.5f * stepR
    val drawR = stepR * 0.945f // 빈 칸과 챔피언 칸 모두 동일한 94.5% 반지름 -> 6방향 균일 밀착 간격

    val totalGridW = pitchX * (cols + 0.5f)
    val totalGridH = pitchY * (rows - 1) + 2f * stepR
    val startX = (widthPx - totalGridW) / 2f + pitchX / 2f
    val startY = topMarginPx + (usableH - totalGridH) / 2f + stepR

    fun hexCenter(r: Int, c: Int): Offset {
      val rowOffset = if (r % 2 == 1) pitchX / 2f else 0f
      return Offset(startX + c * pitchX + rowOffset, startY + r * pitchY)
    }

    // Layer 0: 빈 육각 그리드 배경
    val reusablePath = remember { Path() }
    Canvas(modifier = Modifier.fillMaxSize().zIndex(0f)) {
      for (r in 0 until rows) {
        for (c in 0 until cols) {
          val center = hexCenter(r, c)
          reusablePath.reset()
          for (i in 0 until 6) {
            val angleRad = Math.toRadians((60 * i - 30).toDouble())
            val px = center.x + drawR * cos(angleRad).toFloat()
            val py = center.y + drawR * sin(angleRad).toFloat()
            if (i == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
          }
          reusablePath.close()
          drawPath(reusablePath, color = Color(0xFF1A1E29))
          drawPath(reusablePath, color = Color(0xFF2D3446), style = Stroke(width = 1.4f))
        }
      }
    }

    val boxW = sqrt(3f) * drawR
    val boxH = 2f * drawR
    val hexWidthDp = with(density) { boxW.toDp() }
    val hexHeightDp = with(density) { boxH.toDp() }
    val itemIconSize = if (isLandscape) 10.dp else 11.dp

    val placedUnits = units
      .mapNotNull { unit ->
        val champ = TftRepository.findChampion(unit.championId) ?: return@mapNotNull null
        unit to champ
      }
      .sortedWith(compareBy<Pair<DeckUnit, ChampionInfo>>({ it.first.row }, { it.first.col }))

    // Layer 1 (zIndex 1f): 모든 챔피언 육각형 초상화 + 이름 + 코스트 테두리
    placedUnits.forEach { (unit, champ) ->
      val center = hexCenter(unit.row, unit.col)
      val borderCol = costColor(champ.cost)

      Box(
        modifier = Modifier
          .zIndex(1f)
          .offset {
            IntOffset(
              (center.x - boxW / 2f).roundToInt(),
              (center.y - boxH / 2f).roundToInt()
            )
          }
          .size(width = hexWidthDp, height = hexHeightDp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { onChampionClick(champ) },
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .clip(PointyHexagonShape)
            .background(HextechBg)
        ) {
          AsyncImage(
            model = champ.portraitUrl,
            contentDescription = champ.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(HexNameScrim)
          )
          Text(
            text = champ.name,
            style = TextStyle(
              color = Color.White,
              fontSize = if (isLandscape) 7.5.sp else 8.sp,
              lineHeight = 9.sp,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              shadow = NameShadow
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .fillMaxWidth()
              .padding(
                bottom = if (unit.itemIds.isNotEmpty()) (if (isLandscape) 9.5.dp else 11.dp) else 6.dp,
                start = 3.dp,
                end = 3.dp
              )
          )
        }

        // 정육각형 코스트 테두리
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cx = size.width / 2f
          val cy = size.height / 2f
          val strokeW = if (unit.isCarry) 3.8f else 3.0f
          val r = min(size.width / sqrt(3f), size.height / 2f) - strokeW / 2f
          val p = Path().apply {
            for (i in 0 until 6) {
              val angle = Math.toRadians((60 * i - 30).toDouble())
              val px = cx + r * cos(angle).toFloat()
              val py = cy + r * sin(angle).toFloat()
              if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
          }
          drawPath(p, color = borderCol, style = Stroke(width = strokeW))
        }
      }
    }

    // Layer 2 (zIndex 4f): 해금 챔피언 자물쇠 배지 (🔒)
    placedUnits.forEach { (unit, champ) ->
      if (!champ.isUnlockable) return@forEach
      val center = hexCenter(unit.row, unit.col)

      Box(
        modifier = Modifier
          .zIndex(4f)
          .offset {
            IntOffset(
              (center.x - boxW / 2f).roundToInt(),
              (center.y - boxH / 2f).roundToInt()
            )
          }
          .size(width = hexWidthDp, height = hexHeightDp)
      ) {
        Box(
          modifier = Modifier
            .align(Alignment.TopStart)
            .offset(x = (-1).dp, y = 8.dp)
            .size(13.dp)
            .clip(CircleShape)
            .background(Color(0xDD0E1118))
            .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape),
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

    // Layer 3 (zIndex 6f): 상단 별(★/★★/★★★) — 검은 박스 없이 그림자 처리로 깔끔하게
    placedUnits.forEach { (unit, _) ->
      if (unit.targetStars < 1) return@forEach
      val center = hexCenter(unit.row, unit.col)
      val starText = "★".repeat(unit.targetStars.coerceIn(1, 3))
      val starColor = when {
        unit.targetStars >= 3 -> Color(0xFFFBBF24)
        unit.targetStars == 2 -> Color(0xFFFDE047)
        else -> Color(0xFFCBD5E1)
      }

      Box(
        modifier = Modifier
          .zIndex(6f)
          .offset {
            IntOffset(
              (center.x - boxW / 2f).roundToInt(),
              (center.y - boxH / 2f).roundToInt()
            )
          }
          .size(width = hexWidthDp, height = hexHeightDp)
      ) {
        Text(
          text = starText,
          style = TextStyle(
            color = starColor,
            fontSize = if (unit.targetStars >= 3) 9.sp else 8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-0.5).sp,
            shadow = StarShadow
          ),
          modifier = Modifier
            .align(Alignment.TopCenter)
            .offset(y = (-4).dp)
        )
      }
    }

    // Layer 4 (zIndex 10f — 최상위 렌더 우선순위): 챔피언 하단 아이템 아이콘
    // 모든 육각형 초상화·테두리·아랫줄 별보다 항상 앞에서 또렷하게 렌더링!
    placedUnits.forEach { (unit, champ) ->
      if (unit.itemIds.isEmpty()) return@forEach
      val center = hexCenter(unit.row, unit.col)

      Box(
        modifier = Modifier
          .zIndex(10f)
          .offset {
            IntOffset(
              (center.x - boxW / 2f).roundToInt(),
              (center.y - boxH / 2f).roundToInt()
            )
          }
          .size(width = hexWidthDp, height = hexHeightDp)
      ) {
        Row(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .wrapContentWidth(unbounded = true)
            .offset(y = (-1).dp)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null
            ) { onChampionClick(champ) },
          horizontalArrangement = Arrangement.spacedBy(0.5.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          unit.itemIds.take(3).forEach { itemId ->
            val item = TftRepository.findCompletedItem(itemId)
            if (item != null) {
              AsyncImage(
                model = item.iconUrl,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(itemIconSize)
                  .clip(RoundedCornerShape(2.dp))
                  .border(0.9.dp, Color(0xFF0B0E14), RoundedCornerShape(2.dp))
                  .background(HextechBg)
              )
            }
          }
        }
      }
    }
  }
}
