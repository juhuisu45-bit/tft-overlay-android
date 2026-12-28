package com.tftoverlay.app.util

import com.tftoverlay.app.data.CompletedItem
import com.tftoverlay.app.data.ItemComponent
import com.tftoverlay.app.data.TftDeck
import com.tftoverlay.app.data.TftRepository

data class DeckItemMatchResult(
  val deck: TftDeck,
  val matchPercent: Int,
  val matchedComponentCount: Int,
  val totalHeldCount: Int,
  val craftableItems: List<CompletedItem>
)

data class DeckRemainingComponents(
  val remainingByComponent: List<Pair<ItemComponent, Int>>,
  val totalItemsNeeded: Int,
  val totalItemsChecked: Int
)

object DeckAssistHelper {

  /**
   * 보유 중인 재료 아이템(compId -> 개수)으로 각 추천 덱의 적합도(%)와
   * 지금 당장 조합 가능한 핵심 완성템 목록을 계산합니다.
   */
  fun matchDeckWithComponents(
    deck: TftDeck,
    heldComponents: Map<String, Int>
  ): DeckItemMatchResult {
    val totalHeld = heldComponents.values.sum()
    if (totalHeld <= 0) {
      return DeckItemMatchResult(deck, 0, 0, 0, emptyList())
    }

    val deckItems = deck.finalUnits.flatMap { it.itemIds }
      .mapNotNull { TftRepository.findCompletedItem(it) }

    // 1. 덱이 필요로 하는 전체 재료 개수 집계
    val neededComp = mutableMapOf<String, Int>()
    deckItems.forEach { item ->
      neededComp[item.comp1Id] = (neededComp[item.comp1Id] ?: 0) + 1
      neededComp[item.comp2Id] = (neededComp[item.comp2Id] ?: 0) + 1
    }

    var matchedComp = 0
    heldComponents.forEach { (compId, heldCnt) ->
      val needCnt = neededComp[compId] ?: 0
      matchedComp += minOf(heldCnt, needCnt)
    }

    // 2. 현재 보유 재료로 바로 조합 가능한 덱 핵심 완성템 그리디 매칭
    val pool = heldComponents.toMutableMap()
    val craftable = mutableListOf<CompletedItem>()
    deckItems.forEach { item ->
      if (item.comp1Id == item.comp2Id) {
        val have = pool[item.comp1Id] ?: 0
        if (have >= 2) {
          pool[item.comp1Id] = have - 2
          craftable.add(item)
        }
      } else {
        val h1 = pool[item.comp1Id] ?: 0
        val h2 = pool[item.comp2Id] ?: 0
        if (h1 >= 1 && h2 >= 1) {
          pool[item.comp1Id] = h1 - 1
          pool[item.comp2Id] = h2 - 1
          craftable.add(item)
        }
      }
    }

    val pct = ((matchedComp * 100f) / totalHeld).toInt().coerceIn(0, 100)
    return DeckItemMatchResult(
      deck = deck,
      matchPercent = pct,
      matchedComponentCount = matchedComp,
      totalHeldCount = totalHeld,
      craftableItems = craftable
    )
  }

  /**
   * 이미 완성 체크한 아이템을 차감한 뒤 초밥집에서 남은 필요 재료 개수를 계산합니다.
   */
  fun computeRemainingComponents(
    deck: TftDeck,
    checkedCounts: Map<String, Int>
  ): DeckRemainingComponents {
    val neededByItem = linkedMapOf<String, Int>()
    deck.finalUnits.flatMap { it.itemIds }.forEach { itemId ->
      neededByItem[itemId] = (neededByItem[itemId] ?: 0) + 1
    }

    val totalCompNeeded = linkedMapOf<String, Int>()
    val remainingComp = linkedMapOf<String, Int>()
    var totalNeeded = 0
    var totalChecked = 0

    neededByItem.forEach { (itemId, needCnt) ->
      val item = TftRepository.findCompletedItem(itemId) ?: return@forEach
      val doneCnt = (checkedCounts[itemId] ?: 0).coerceIn(0, needCnt)
      val leftCnt = (needCnt - doneCnt).coerceAtLeast(0)
      totalNeeded += needCnt
      totalChecked += doneCnt

      totalCompNeeded[item.comp1Id] = (totalCompNeeded[item.comp1Id] ?: 0) + needCnt
      totalCompNeeded[item.comp2Id] = (totalCompNeeded[item.comp2Id] ?: 0) + needCnt

      remainingComp[item.comp1Id] = (remainingComp[item.comp1Id] ?: 0) + leftCnt
      remainingComp[item.comp2Id] = (remainingComp[item.comp2Id] ?: 0) + leftCnt
    }

    val sorted = totalCompNeeded.keys
      .mapNotNull { compId ->
        val comp = TftRepository.findComponent(compId) ?: return@mapNotNull null
        comp to (remainingComp[compId] ?: 0)
      }
      .sortedWith(
        compareByDescending<Pair<ItemComponent, Int>> { it.second > 0 }
          .thenByDescending { it.second }
          .thenByDescending { totalCompNeeded[it.first.id] ?: 0 }
      )

    return DeckRemainingComponents(
      remainingByComponent = sorted,
      totalItemsNeeded = totalNeeded,
      totalItemsChecked = totalChecked
    )
  }

  /**
   * 덱의 운영 스타일과 3성작 핵심 기물을 바탕으로 라운드별 레벨업·리롤 1줄 치트시트를 생성합니다.
   */
  fun tempoCheatSheet(deck: TftDeck): String {
    val rerollTargets = deck.finalUnits
      .filter { it.targetStars >= 3 }
      .mapNotNull { TftRepository.findChampion(it.championId)?.name }
      .take(3)
    val targetText = if (rerollTargets.isNotEmpty()) " (${rerollTargets.joinToString("·")} 3성)" else ""
    val style = deck.playstyle

    return when {
      style.contains("5~6렙") || style.contains("5렙") ->
        "3-1 5렙 리롤 → 3-2 6렙 50킵$targetText → 완성 후 렙업"
      style.contains("6렙") ->
        "2-1 4렙 · 3-2 6렙 50킵 리롤$targetText → 이후 7~8렙"
      style.contains("7렙") ->
        "3-2 6렙 · 4-1 7렙 50킵 리롤$targetText → 8~9렙 밸류"
      style.contains("패스트 10") ->
        "경제·연승 운영 → 4-2 8렙 최소롤 → 5-1 9렙 → 10렙 7코 완성"
      style.contains("패스트 9") ->
        "2-1 4렙 · 3-2 6렙 → 4-2 8렙 버티기 → 5-1 9렙 고밸류 전환"
      style.contains("패스트 8~9") ->
        "2-1 4렙 · 2-5 5렙 · 3-2 6렙 · 4-2 8렙 안정화 → 5-2 9렙"
      else ->
        "2-1 4렙 · 2-5 5렙 · 3-2 6렙 · 4-2 8렙 롤다운 (4코 2성)"
    }
  }
}
