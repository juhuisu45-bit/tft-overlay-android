package com.tftoverlay.app.data

import com.tftoverlay.app.overlay.OverlayStateStore
import com.tftoverlay.app.sync.MetaSyncScheduler
import com.tftoverlay.app.ui.overlay.OverlayLayoutPolicy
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

  @Test
  fun overlayLayoutPolicy_landscapeBuilderShowsFullHexBoardAtAGlanceAndStaysOnScreen() {
    val landscapeScreens = listOf(800 to 360, 860 to 384, 915 to 412)
    landscapeScreens.forEach { (w, h) ->
      PanelSize.entries.forEach { size ->
        val panelW = OverlayLayoutPolicy.panelWidthDp(w, h, size, isBuilderOpen = true)
        val detailH = OverlayLayoutPolicy.detailHeightDp(w, h, size)
        val boardH = OverlayLayoutPolicy.hexBoardHeightDp(w, h, detailH)

        // 가로 배치툴 폭: 4x7 육각 배치도가 또렷하되 게임 화면의 과반을 크게 넘지 않도록 제한
        assertTrue("Landscape builder width too narrow on ${w}x$h ($size): $panelW", panelW >= 416)
        assertTrue("Landscape builder width too wide on ${w}x$h ($size): $panelW", panelW <= (w * 0.56f).toInt())

        // 가로 배치툴 보드 높이: 상단 완성본 스트립 고정 상태에서도 4행 챔피언이 한눈에 또렷해야 함
        assertTrue("Landscape hex board too short on ${w}x$h: $boardH", boardH >= 198)

        // 상단 여백(4) + 통합 헤더(33) + 고정 완성본 스트립(53) + Lv.5~10 탭(21) + 육각 보드 + 활성 시너지(24) + 여백(10)이 스크롤 없이 수용
        val visibleOverhead = 4 + 33 + 53 + 21 + 24 + 10
        assertTrue(
          "Pinned strip + full 4x7 board + Lv tabs + traits must fit without scroll on ${w}x$h: ${visibleOverhead + boardH} > $detailH",
          visibleOverhead + boardH <= detailH
        )
      }
    }

    // 슬림 바가 화면 하단 근처(y=700px)에 있다가 배치툴을 펼쳤을 때 화면 밖으로 잘리지 않게 상단 보정
    val (_, clampedY) = OverlayLayoutPolicy.clampedPanelOrigin(
      xPx = 1800,
      yPx = 700,
      panelWidthPx = 1250,
      panelHeightPx = 1080,
      screenWidthPx = 2580,
      screenHeightPx = 1152,
      topMarginPx = 12,
      bottomMarginPx = 12
    )
    assertTrue("Expanded panel bottom must stay inside screen height", clampedY + 1080 <= 1152 - 12)
    assertTrue("Expanded panel top must respect top margin", clampedY >= 12)

    // 세로 모드 기본값 유지 검증
    assertEquals(206, OverlayLayoutPolicy.hexBoardHeightDp(412, 915, 530))
    assertEquals(374, OverlayLayoutPolicy.panelWidthDp(412, 915, PanelSize.MEDIUM, isBuilderOpen = true))
  }

  @Test
  fun deckListScrollRestoration_keepsExactScrollOrScrollsToLastViewedDeck() {
    val deckIds = (1..42).map { "s19-%02d".format(it) }

    // 1. 보고 있던 덱이 직전 스크롤 화면(12..14) 안에 있으면 원래 index/offset 그대로 유지
    assertEquals(
      12 to 84,
      OverlayLayoutPolicy.resolveDeckListScrollTarget(
        deckIds = deckIds,
        savedIndex = 12,
        savedOffset = 84,
        lastViewedDeckId = "s19-14",
        estimatedVisibleRows = 3
      )
    )

    // 2. 화면 회전·하단 잘림·순서 변경 등으로 보고 있던 덱이 저장된 구간 밖에 있으면 해당 덱 위치로 바로 이동
    assertEquals(
      19 to 0,
      OverlayLayoutPolicy.resolveDeckListScrollTarget(
        deckIds = deckIds,
        savedIndex = 0,
        savedOffset = 0,
        lastViewedDeckId = "s19-20",
        estimatedVisibleRows = 3
      )
    )
    assertEquals(
      15 to 0,
      OverlayLayoutPolicy.resolveDeckListScrollTarget(
        deckIds = deckIds,
        savedIndex = 12,
        savedOffset = 60,
        lastViewedDeckId = "s19-16",
        estimatedVisibleRows = 2
      )
    )

    // 3. lastViewedDeckId가 없거나 필터 결과에 없으면 저장된 스크롤 위치를 유효 범위로 보정해 유지
    assertEquals(
      8 to 40,
      OverlayLayoutPolicy.resolveDeckListScrollTarget(
        deckIds = deckIds,
        savedIndex = 8,
        savedOffset = 40,
        lastViewedDeckId = null
      )
    )
    assertEquals(
      41 to 10,
      OverlayLayoutPolicy.resolveDeckListScrollTarget(
        deckIds = deckIds,
        savedIndex = 99,
        savedOffset = 10,
        lastViewedDeckId = "non-existent"
      )
    )

    // 4. OverlayStateStore가 상세 -> 목록 복귀 시에만 1회 보고 있던 덱 복원 플래그를 켜고, 스크롤 위치를 유지하는지 검증
    try {
      OverlayStateStore.saveDeckListScroll(14, 72)
      OverlayStateStore.setExpandedDeckId("s19-16")
      assertFalse(OverlayStateStore.consumeEnsureLastViewedDeckVisible())
      OverlayStateStore.setExpandedDeckId(null)
      assertTrue(OverlayStateStore.consumeEnsureLastViewedDeckVisible())
      assertFalse(OverlayStateStore.consumeEnsureLastViewedDeckVisible())
      assertEquals("s19-16", OverlayStateStore.lastViewedDeckId.value)
      assertEquals(14, OverlayStateStore.deckListScrollIndex.value)
      assertEquals(72, OverlayStateStore.deckListScrollOffset.value)
    } finally {
      OverlayStateStore.setExpandedDeckId(null)
      OverlayStateStore.consumeEnsureLastViewedDeckVisible()
      OverlayStateStore.saveDeckListScroll(0, 0)
    }
  }
}
