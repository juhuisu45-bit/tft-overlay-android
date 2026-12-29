package com.tftoverlay.app.data

import com.tftoverlay.app.sync.MetaSyncScheduler
import com.tftoverlay.app.util.AppUpdateManager
import com.tftoverlay.app.util.DeckAssistHelper
import com.tftoverlay.app.util.KoreanSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class TftRepositoryTest {
  @Test
  fun completedItems_matrixHas36Recipes() {
    assertEquals(36, TftRepository.completedItems.size)
  }

  @Test
  fun findCompletedItems_twoComponentsMatchesOrderAgnostic() {
    val a = TftRepository.findCompletedItems("bf", "tear")
    val b = TftRepository.findCompletedItems("tear", "bf")
    assertEquals(1, a.size)
    assertEquals("쇼진의 창", a.first().name)
    assertEquals(a, b)
  }

  @Test
  fun levelOdds_eachRowSumsTo100() {
    TftRepository.levelOddsTable.forEach { row ->
      assertEquals("Level ${row.level} odds should sum to 100", 100, row.odds.sum())
    }
  }

  @Test
  fun decks_allUnitsAndItemsResolveCleanly() {
    assertTrue("Expected at least 15 decks", TftRepository.decks.size >= 15)
    TftRepository.decks.forEach { deck ->
      assertEquals(listOf(5, 6, 7, 8, 9, 10), deck.levelLineups.keys.sorted())
      (deck.finalUnits + deck.levelLineups.values.flatten()).forEach { unit ->
        val champ = TftRepository.findChampion(unit.championId)
        assertNotNull("Champion ${unit.championId} missing in ${deck.id}", champ)
        unit.itemIds.forEach { itemId ->
          assertNotNull("Item $itemId missing in ${deck.id}", TftRepository.findCompletedItem(itemId))
        }
      }
    }
    val evelynn = TftRepository.findChampion("Evelynn")
    assertNotNull(evelynn?.unlockCondition)
  }

  @Test
  fun midnightDelay_calculatesExactTimeUntilNext0700() {
    val evening = LocalDateTime.of(2026, 12, 28, 22, 30, 0)
    assertEquals(510 * 60 * 1000L, MetaSyncScheduler.calculateDelayMillisUntilNextSync(evening))
    assertEquals("12/29 07:00", MetaSyncScheduler.nextSyncDisplayLabel(evening))

    val earlyMorning = LocalDateTime.of(2026, 12, 29, 6, 0, 0)
    assertEquals(60 * 60 * 1000L, MetaSyncScheduler.calculateDelayMillisUntilNextSync(earlyMorning))
    assertEquals("12/29 07:00", MetaSyncScheduler.nextSyncDisplayLabel(earlyMorning))
  }

  @Test
  fun remoteMetaJson_parsesCustomDeckAndDynamicChampion() {
    val sampleJson = """
      {
        "updatedAt": "2026-12-28 23:30 KST",
        "patch": "16.24.1",
        "source": "Riot Official TFT Match API",
        "champions": [
          {
            "id": "FutureCarry",
            "name": "신규시즌캐리",
            "cost": 5,
            "portraitUrl": "https://example.com/future.png",
            "traits": ["신규시너지"],
            "role": "메인 캐리",
            "recommendedItemIds": ["shojin", "jg", "rabadon"],
            "unlockCondition": "신규 시너지 3명 배치"
          }
        ],
        "decks": [
          {
            "id": "custom-1",
            "name": "테스트 원격 메타 덱",
            "tier": "S",
            "finalUnits": [
              { "championId": "FutureCarry", "row": 3, "col": 6, "isCarry": true, "targetStars": 2, "itemIds": ["shojin", "jg"] }
            ]
          }
        ]
      }
    """.trimIndent()
    try {
      val parsed = TftRepository.applyRemoteMetaBundle(sampleJson)
      assertEquals(1, parsed.size)
      assertEquals("테스트 원격 메타 덱", parsed.first().name)
      val dynamicChamp = TftRepository.findChampion("FutureCarry")
      assertNotNull(dynamicChamp)
      assertEquals("신규시즌캐리", dynamicChamp?.name)
      assertEquals("신규 시너지 3명 배치", dynamicChamp?.unlockCondition)
      assertEquals(
        "https://raw.githubusercontent.com/myid/tft-overlay/main/meta/meta_decks.json",
        TftRepository.normalizeRemoteMetaUrl("myid/tft-overlay")
      )
    } finally {
      TftRepository.clearRemoteOverrides()
    }
  }

  @Test
  fun koreanChoseongSearch_matchesDecksAndAugments() {
    assertTrue(KoreanSearch.matches("무법자 키아나 리롤", "ㅋㅇㄴ"))
    assertTrue(KoreanSearch.matches("무법자 키아나 리롤", "ㅁㅂㅈ"))
    assertTrue(KoreanSearch.matches("별이 빛나는 밤", "ㅂㅇㅂㄴ"))
    assertTrue(KoreanSearch.matches("프리즘 티켓", "ㅍㄹㅈ"))
    assertFalse(KoreanSearch.matches("무법자 키아나 리롤", "ㅇㅅ"))
    assertTrue(TftRepository.augments.size >= 25)
  }

  @Test
  fun appUpdateManager_comparesSemanticVersionsAndExtractsRepo() {
    assertTrue(AppUpdateManager.isNewerVersion("v1.0.4", "1.0.3"))
    assertTrue(AppUpdateManager.isNewerVersion("1.1.0", "1.0.9"))
    assertFalse(AppUpdateManager.isNewerVersion("v1.0.3", "1.0.3"))
    assertFalse(AppUpdateManager.isNewerVersion("v1.0.2", "1.0.3"))
    assertEquals(
      "juhuisu45-bit/tft-overlay-android",
      AppUpdateManager.extractGithubRepo("https://raw.githubusercontent.com/juhuisu45-bit/tft-overlay-android/main/meta/meta_decks.json")
    )
  }

  @Test
  fun overlaySettings_defaultsKeepWindowOpenOnOutsideTouchAndSupportAll4Shapes() {
    val defaults = OverlaySettings()
    assertFalse("Default should keep window open on outside touch", defaults.collapseOnOutsideTouch)
    assertTrue("Edge snap should be enabled by default", defaults.edgeSnapEnabled)
    assertTrue("Auto dim should be enabled by default", defaults.autoDimBubble)
    assertEquals(BubbleShape.HEXAGON, defaults.bubbleShape)
    assertEquals(52, defaults.bubbleSizeDp)
    assertEquals(0xFFC9A86AL, defaults.bubbleBorderColorHex)
    assertEquals(listOf("동그라미", "네모", "육각형", "세모"), BubbleShape.entries.map { it.label })
  }

  @Test
  fun deckAssistHelper_matchesComponentsSubtraictsCheckedAndGeneratesTempo() {
    val assetFile = java.io.File("src/main/assets/season19_meta.json")
    try {
      val parsed = TftRepository.applyRemoteMetaBundle(assetFile.readText())
      val qiyana = parsed.first { it.id == "s19-01" }

      // 1. 보유 재료로 덱 각보기: 장갑 + 여눈 -> 정의의 손길 바로 제작 가능 & 100% 일치
      val match = DeckAssistHelper.matchDeckWithComponents(qiyana, mapOf("glove" to 1, "tear" to 1))
      assertEquals(100, match.matchPercent)
      assertTrue(match.craftableItems.any { it.id == "hoj" })

      // 2. 완성템 체크 -> 남은 초밥 재료 자동 차감 (hoj 2개 중 1개 완료 -> 장갑 1, 여눈 1 차감)
      val before = DeckAssistHelper.computeRemainingComponents(qiyana, emptyMap())
      val after = DeckAssistHelper.computeRemainingComponents(qiyana, mapOf("hoj" to 1))
      val gloveBefore = before.remainingByComponent.first { it.first.id == "glove" }.second
      val gloveAfter = after.remainingByComponent.first { it.first.id == "glove" }.second
      assertEquals(gloveBefore - 1, gloveAfter)
      assertEquals(1, after.totalItemsChecked)

      // 3. 라운드별 템포 치트시트
      val tempo = DeckAssistHelper.tempoCheatSheet(qiyana)
      assertTrue("6렙 리롤 타이밍 포함되어야 함: $tempo", tempo.contains("6렙") && tempo.contains("3성"))
    } finally {
      TftRepository.clearRemoteOverrides()
    }
  }

  @Test
  fun bundledSeason19Assets_hasValidDecksUniqueIdsAndNoHexOverlaps() {
    val assetFile = java.io.File("src/main/assets/season19_meta.json")
    assertTrue("season19_meta.json should exist", assetFile.exists())
    try {
      val parsed = TftRepository.applyRemoteMetaBundle(assetFile.readText())
      assertTrue("Expected at least 40 decks, got ${parsed.size}", parsed.size >= 40)
      assertEquals("All deck IDs must be unique", parsed.size, parsed.map { it.id }.toSet().size)
      parsed.forEach { deck ->
        assertEquals(listOf(5, 6, 7, 8, 9, 10), deck.levelLineups.keys.sorted())
        val finalCoords = deck.finalUnits.map { it.row to it.col }
        assertEquals("Duplicate hex coords in finalUnits of ${deck.id} (${deck.name})", finalCoords.size, finalCoords.toSet().size)
        deck.levelLineups.forEach { (lv, units) ->
          val lvCoords = units.map { it.row to it.col }
          assertEquals("Duplicate hex coords in Lv.$lv of ${deck.id} (${deck.name})", lvCoords.size, lvCoords.toSet().size)
        }
        (deck.finalUnits + deck.levelLineups.values.flatten()).forEach { u ->
          val champ = TftRepository.findChampion(u.championId)
          assertNotNull("Missing champ ${u.championId} in ${deck.name}", champ)
          assertTrue(
            "Champ ${champ!!.name} must use Season 19 portrait URL: ${champ.portraitUrl}",
            champ.portraitUrl.startsWith("https://cdn.lolchess.gg/upload/images/champions/")
          )
          champ.unlockCondition?.let { cond ->
            assertFalse("Placeholder unlock text on ${champ.name}: $cond", cond.contains("해금 조건 달성"))
          }
          u.itemIds.forEach { itId ->
            assertNotNull("Missing item $itId in ${deck.name}", TftRepository.findCompletedItem(itId))
          }
        }
      }
      // Verify exact Season 19 Lv.5 lineup for 무법자 키아나 리롤
      val qiyanaDeck = parsed.first { it.id == "s19-01" }
      val lv5 = qiyanaDeck.levelLineups[5]!!
      assertEquals(listOf("Qiyana", "Gragas", "Ekko", "Evelynn", "Kennen"), lv5.map { it.championId })
      assertEquals(listOf("hoj", "eon", "hoj"), lv5[0].itemIds)
      assertEquals(listOf("sunfire", "evenshroud"), lv5[1].itemIds)
      assertEquals("서로 다른 K/DA 또는 무법자 챔피언 3명", TftRepository.findChampion("Evelynn")?.unlockCondition)
      assertEquals(7, TftRepository.findChampion("Smeech")?.cost)
    } finally {
      TftRepository.clearRemoteOverrides()
    }
  }

  @Test
  fun parseRemoteMetaDecks_disambiguatesDuplicateDeckIds() {
    val dupJson = """
      {
        "updatedAt": "2026-12-30T00:00:00+09:00",
        "decks": [
          {
            "id": "s19-09",
            "name": "클래식 재즈 진",
            "tier": "A",
            "finalUnits": [{"championId": "Jhin", "row": 3, "col": 6, "isCarry": true, "targetStars": 2, "itemIds": ["ie"]}]
          },
          {
            "id": "s19-09",
            "name": "95 블라디미르 밸류",
            "tier": "A",
            "finalUnits": [{"championId": "Vladimir", "row": 0, "col": 3, "isCarry": true, "targetStars": 2, "itemIds": ["warmog"]}]
          }
        ]
      }
    """.trimIndent()
    val parsed = TftRepository.parseRemoteMetaDecks(dupJson)
    assertEquals(2, parsed.size)
    assertEquals(2, parsed.map { it.id }.distinct().size)
    assertEquals(listOf("s19-09", "s19-09_2"), parsed.map { it.id })
  }
}
