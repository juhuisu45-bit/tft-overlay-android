package com.tftoverlay.app.ui.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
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
import com.tftoverlay.app.ui.theme.HextechGold
import com.tftoverlay.app.ui.theme.HextechGoldBright
import com.tftoverlay.app.ui.theme.HextechSurfaceElevated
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

/**
 * 롤체지지 모바일 스타일 4행 × 7열 육각형 배치도.
 * 각 칸에 실제 챔피언 초상화, 별(★), 해금 자물쇠(🔒), 하단 아이템 아이콘을 표시하며
 * 챔피언을 탭하면 상세 모달이 열립니다.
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
      .height(if (isLandscape) 158.dp else 196.dp)
      .background(Color(0xFF10131A), RoundedCornerShape(8.dp))
      .border(1.dp, HextechBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
      .padding(horizontal = 4.dp, vertical = 5.dp)
  ) {
    val density = LocalDensity.current
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }

    val radiusByW = widthPx / (7.55f * sqrt(3f))
    val radiusByH = (heightPx - 10f) / (rows * 1.48f + 0.58f)
    val radius = minOf(radiusByW, radiusByH)
    val hexW = sqrt(3f) * radius
    val totalGridW = hexW * (cols + 0.5f)
    val totalGridH = radius * (1.48f * (rows - 1) + 2f)
    val startX = (widthPx - totalGridW) / 2f + hexW / 2f
    val startY = (heightPx - totalGridH) / 2f + radius

    fun hexCenter(r: Int, c: Int): Offset {
      val rowOffset = if (r % 2 == 1) hexW / 2f else 0f
      val cx = startX + c * hexW + rowOffset
      val cy = startY + r * (radius * 1.48f)
      return Offset(cx, cy)
    }

  // 1. 빈 육각 그리드 배경 먼저 렌더 (Path 객체 1개 재사용으로 GC 부담 제거)
    val reusablePath = remember { Path() }
    Canvas(modifier = Modifier.fillMaxSize()) {
      for (r in 0 until rows) {
        for (c in 0 until cols) {
          val center = hexCenter(r, c)
          reusablePath.reset()
          for (i in 0 until 6) {
            val angleRad = Math.toRadians((60 * i - 30).toDouble())
            val px = center.x + (radius * 0.92f) * cos(angleRad).toFloat()
            val py = center.y + (radius * 0.92f) * sin(angleRad).toFloat()
            if (i == 0) reusablePath.moveTo(px, py) else reusablePath.lineTo(px, py)
          }
          reusablePath.close()
          drawPath(reusablePath, color = HextechSurfaceElevated.copy(alpha = 0.45f))
          drawPath(reusablePath, color = HextechBorder.copy(alpha = 0.65f), style = Stroke(width = 1.4f))
        }
      }
    }

    // 2. 배치된 챔피언을 3개 Z-레이어로 분리 렌더:
    //    - zIndex 1: 모든 챔피언 육각형 초상화 + 코스트 테두리
    //    - zIndex 2: 별(★) + 해금 자물쇠(🔒)
    //    - zIndex 3: 하단 아이템 아이콘 (항상 최상단 -> 아래/옆 육각형이 아이템을 절대 가리지 않음!)
    val hexWidthDp = with(density) { (hexW * 0.95f).toDp() }
    val hexHeightDp = with(density) { (radius * 1.90f).toDp() }
    val boxW = hexW * 0.95f
    val boxH = radius * 1.90f
    val placedUnits = units
      .mapNotNull { unit ->
        val champ = TftRepository.findChampion(unit.championId) ?: return@mapNotNull null
        unit to champ
      }
      .sortedWith(compareBy<Pair<DeckUnit, ChampionInfo>>({ it.first.row }, { it.first.col }))

    // 레이어 1: 챔피언 육각형 초상화 + 이름 + 코스트 테두리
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
          .clickable { onChampionClick(champ) },
        contentAlignment = Alignment.Center
      ) {
        // 초상화 육각형 클립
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
          // 하단 이름 가독성용 그라데이션
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.82f))
                )
              )
          )
          // 챔피언 이름
          Text(
            text = champ.name,
            color = Color.White,
            fontSize = 8.sp,
            lineHeight = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = if (unit.itemIds.isNotEmpty()) 12.dp else 5.dp, start = 2.dp, end = 2.dp)
          )
        }

        // 코스트 컬러 육각 테두리
        Canvas(modifier = Modifier.fillMaxSize()) {
          val cx = size.width / 2f
          val cy = size.height / 2f
          val r = min(size.width / sqrt(3f), size.height / 2f) * 0.97f
          val p = Path().apply {
            for (i in 0 until 6) {
              val angle = Math.toRadians((60 * i - 30).toDouble())
              val px = cx + r * cos(angle).toFloat()
              val py = cy + r * sin(angle).toFloat()
              if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
          }
          drawPath(p, color = borderCol, style = Stroke(width = if (unit.isCarry) 4.2f else 3.0f))
        }
      }
    }

    // 레이어 2: 상단 별(★) + 해금 자물쇠(🔒) (모든 육각형 위에 표시)
    placedUnits.forEach { (unit, champ) ->
      if (unit.targetStars < 1 && !champ.isUnlockable) return@forEach
      val center = hexCenter(unit.row, unit.col)

      Box(
        modifier = Modifier
          .zIndex(2f)
          .offset {
            IntOffset(
              (center.x - boxW / 2f).roundToInt(),
              (center.y - boxH / 2f).roundToInt()
            )
          }
          .size(width = hexWidthDp, height = hexHeightDp)
      ) {
        if (unit.targetStars >= 1) {
          val starText = "★".repeat(unit.targetStars.coerceIn(1, 3))
          Text(
            text = starText,
            color = if (unit.targetStars >= 3) HextechGold else HextechGoldBright,
            fontSize = if (unit.targetStars >= 3) 8.sp else 7.sp,
            lineHeight = 8.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
              .align(Alignment.TopCenter)
              .offset(y = (-3).dp)
              .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
              .padding(horizontal = 3.dp)
          )
        }

        if (champ.isUnlockable) {
          Box(
            modifier = Modifier
              .align(Alignment.TopStart)
              .offset(x = 1.dp, y = 7.dp)
              .size(13.dp)
              .clip(CircleShape)
              .background(Color.Black.copy(alpha = 0.82f))
              .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape),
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
    }

    // 레이어 3: 챔피언 하단 실제 아이템 아이콘 (최상단 zIndex 3 -> 어떤 육각형에도 가려지지 않음)
    placedUnits.forEach { (unit, champ) ->
      if (unit.itemIds.isEmpty()) return@forEach
      val center = hexCenter(unit.row, unit.col)

      Box(
        modifier = Modifier
          .zIndex(3f)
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
            .offset(y = 1.dp)
            .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(3.dp))
            .padding(1.dp)
            .clickable { onChampionClick(champ) },
          horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
          unit.itemIds.take(3).forEach { itemId ->
            val item = TftRepository.findCompletedItem(itemId)
            if (item != null) {
              AsyncImage(
                model = item.iconUrl,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(if (isLandscape) 11.dp else 13.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .border(0.8.dp, HextechGold.copy(alpha = 0.9f), RoundedCornerShape(2.dp))
                  .background(HextechBg)
              )
            }
          }
        }
      }
    }
  }
}
