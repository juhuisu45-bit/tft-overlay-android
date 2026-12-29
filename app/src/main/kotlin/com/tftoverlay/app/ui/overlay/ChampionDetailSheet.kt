package com.tftoverlay.app.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tftoverlay.app.data.ChampionInfo
import com.tftoverlay.app.data.TftRepository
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
import com.tftoverlay.app.ui.theme.costColor

/**
 * 챔피언을 탭했을 때 표시되는 상세 정보 팝업:
 * - 챔피언 초상화 / 코스트 / 시너지 / 역할
 * - 해금 조건 (잠금 챔피언이면 강조 카드, 기본 챔피언이면 기본 등장 안내)
 * - 어울리는 추천 아이템 (베스트 3신기 + 대체 아이템 + 재료 아이콘 조합식)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChampionDetailOverlay(
  champion: ChampionInfo,
  onDismiss: () -> Unit
) {
  val borderCol = costColor(champion.cost)
  val recommendedItems = remember(champion.id) {
    champion.recommendedItemIds.mapNotNull { TftRepository.findCompletedItem(it) }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.72f))
      .clickable(
        indication = null,
        interactionSource = remember { MutableInteractionSource() }
      ) { onDismiss() }
      .padding(10.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .clip(RoundedCornerShape(12.dp))
        .background(HextechBg)
        .border(1.4.dp, borderCol, RoundedCornerShape(12.dp))
        .clickable(
          indication = null,
          interactionSource = remember { MutableInteractionSource() }
        ) {}
    ) {
      // 상단 챔피언 헤더
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(HextechSurface)
          .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        AsyncImage(
          model = champion.portraitUrl,
          contentDescription = champion.name,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(2.dp, borderCol, RoundedCornerShape(8.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = champion.name,
              color = TextPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "${champion.cost}코스트",
              color = borderCol,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(borderCol.copy(alpha = 0.16f))
                .padding(horizontal = 5.dp, vertical = 1.dp)
            )
          }
          Text(
            text = champion.role,
            color = TextSecondary,
            fontSize = 10.sp
          )
          Spacer(modifier = Modifier.height(3.dp))
          FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            champion.traits.forEach { trait ->
              Text(
                text = trait,
                color = HextechCyan,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(HextechCyan.copy(alpha = 0.14f))
                  .padding(horizontal = 5.dp, vertical = 1.dp)
              )
            }
          }
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
          Icon(Icons.Default.Close, contentDescription = "닫기", tint = TextPrimary, modifier = Modifier.size(18.dp))
        }
      }

      HorizontalDivider(color = HextechBorder, thickness = 1.dp)

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // 1. 해금 방법 섹션
        item {
          if (champion.isUnlockable) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(HextechGoldDim.copy(alpha = 0.25f))
                .border(1.2.dp, HextechGold, RoundedCornerShape(9.dp))
                .padding(10.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = null,
                  tint = HextechGold,
                  modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "해금 조건 (미달성 시 상점 미등장)",
                  color = HextechGoldBright,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.ExtraBold
                )
              }
              Spacer(modifier = Modifier.height(5.dp))
              Text(
                text = champion.unlockCondition.orEmpty(),
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 17.sp
              )
            }
          } else {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(HextechSurface)
                .border(1.dp, HextechBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.LockOpen,
                contentDescription = null,
                tint = SuccessGreen,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "기본 등장 챔피언 (별도 해금 조건 없이 상점 등장)",
                color = TextSecondary,
                fontSize = 10.sp
              )
            }
          }
        }

        // 2. 아이템 시너지 팁
        item {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(HextechSurfaceElevated.copy(alpha = 0.65f))
              .padding(8.dp)
          ) {
            Text(
              text = "어울리는 추천 아이템",
              color = HextechGold,
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = champion.itemSynergyTip,
              color = TextSecondary,
              fontSize = 10.sp,
              lineHeight = 14.sp
            )
          }
        }

        // 3. 추천 아이템 목록 (실제 아이템 아이콘 + 조합 재료 아이콘)
        itemsIndexed(recommendedItems, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
          val isBis = idx < 3
          val c1 = TftRepository.findComponent(item.comp1Id)
          val c2 = TftRepository.findComponent(item.comp2Id)

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(if (isBis) HextechSurface else HextechSurface.copy(alpha = 0.6f))
              .border(
                width = 1.dp,
                color = if (isBis) HextechGold.copy(alpha = 0.7f) else HextechBorder,
                shape = RoundedCornerShape(8.dp)
              )
              .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            AsyncImage(
              model = item.iconUrl,
              contentDescription = item.name,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, if (isBis) HextechGold else HextechBorder, RoundedCornerShape(6.dp))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                  text = item.name,
                  color = if (isBis) HextechGoldBright else TextPrimary,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (isBis) "베스트" else "대체",
                  color = if (isBis) HextechBg else TextSecondary,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.ExtraBold,
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (isBis) HextechGold else HextechSurfaceElevated)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
                )
              }
              Spacer(modifier = Modifier.height(3.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (c1 != null) {
                  AsyncImage(
                    model = c1.iconUrl,
                    contentDescription = c1.shortName,
                    modifier = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp))
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(c1.shortName, color = HextechCyan, fontSize = 9.sp)
                }
                Text(" + ", color = TextMuted, fontSize = 9.sp)
                if (c2 != null) {
                  AsyncImage(
                    model = c2.iconUrl,
                    contentDescription = c2.shortName,
                    modifier = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp))
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(c2.shortName, color = HextechCyan, fontSize = 9.sp)
                }
              }
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = item.effect,
                color = TextSecondary,
                fontSize = 9.sp,
                lineHeight = 12.sp
              )
            }
          }
        }
      }
    }
  }
}
