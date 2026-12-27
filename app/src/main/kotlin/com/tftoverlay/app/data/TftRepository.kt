package com.tftoverlay.app.data

import android.content.Context
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object TftRepository {

  private val json = Json { ignoreUnknownKeys = true }

  private const val DDRAGON_CHAMP = "https://ddragon.leagueoflegends.com/cdn/16.24.1/img/champion/"
  private const val CDRAGON_ITEM = "https://raw.communitydragon.org/latest/game/assets/maps/tft/icons/items/hexcore/"

  private fun champImg(key: String) = "${DDRAGON_CHAMP}${key}.png"
  private fun itemImg(file: String) = "${CDRAGON_ITEM}${file}.png"

  val components: List<ItemComponent> = listOf(
    ItemComponent("bf", "B.F. 대검", "대검", "공격력 +10%", 0xFFEAB308, itemImg("tft_item_bfsword")),
    ItemComponent("bow", "곡궁", "곡궁", "공속 +10%", 0xFFF97316, itemImg("tft_item_recurvebow")),
    ItemComponent("rod", "쓸데없이 큰 지팡이", "지팡이", "주문력 +10", 0xFFA855F7, itemImg("tft_item_needlesslylargerod")),
    ItemComponent("tear", "여신의 눈물", "여눈", "마나 +15", 0xFF38BDF8, itemImg("tft_item_tearofthegoddess")),
    ItemComponent("vest", "쇠사슬 조끼", "조끼", "방어력 +20", 0xFF94A3B8, itemImg("tft_item_chainvest")),
    ItemComponent("cloak", "음전자 망토", "망토", "마저 +20", 0xFF2DD4BF, itemImg("tft_item_negatroncloak")),
    ItemComponent("belt", "거인의 허리띠", "벨트", "체력 +150", 0xFFEF4444, itemImg("tft_item_giantsbelt")),
    ItemComponent("glove", "연습용 장갑", "장갑", "치명 +20%", 0xFF84CC16, itemImg("tft_item_sparringgloves"))
  )

  val completedItems: List<CompletedItem> = listOf(
    // 대검 조합
    CompletedItem("db", "죽음의 검", "bf", "bf", "추가 공격력 대폭 증가 + 피해 증폭", "AD", itemImg("tft_item_deathblade")),
    CompletedItem("gs", "거인 학살자", "bf", "bow", "최대 체력 높은 적에게 추가 피해", "AD", itemImg("tft_item_madredsbloodrazor")),
    CompletedItem("gb", "마법공학 총검", "bf", "rod", "피해 흡혈 + 체력 낮은 아군 회복", "유틸", itemImg("tft_item_hextechgunblade")),
    CompletedItem("shojin", "쇼진의 창", "bf", "tear", "기본 공격 시 추가 마나 회복", "AP", itemImg("tft_item_spearofshojin")),
    CompletedItem("eon", "밤의 끝자락", "bf", "vest", "체력 60% 이하 시 은신·어그로 해제", "AD", itemImg("tft_item_guardianangel")),
    CompletedItem("bt", "피바라기", "bf", "cloak", "모든 피해 흡혈 + 체력 40% 보호막", "AD", itemImg("tft_item_bloodthirster")),
    CompletedItem("sterak", "스테락의 도전", "bf", "belt", "체력 60% 이하 시 최대 체력·공격력 증가", "AD", itemImg("tft_item_steraksgage")),
    CompletedItem("ie", "무한의 대검", "bf", "glove", "스킬 치명타 적용 + 높은 치명타 확률", "AD", itemImg("tft_item_infinityedge")),
    // 곡궁 조합
    CompletedItem("rfc", "붉은 덩굴정령", "bow", "bow", "높은 공속 + 적 불태우기·치유 감소", "AD", itemImg("tft_item_rapidfirecannon")),
    CompletedItem("guinsoo", "구인수의 격노검", "bow", "rod", "공격할 때마다 공속 무한 중첩", "AD", itemImg("tft_item_guinsoosrageblade")),
    CompletedItem("shiv", "공허의 지팡이", "bow", "tear", "공속 + 스킬 마저 30% 파쇄", "AP", itemImg("tft_item_voidstaff")),
    CompletedItem("titan", "거인의 결의", "bow", "vest", "공격/피격 시 스택 쌓여 공격력·방마저 증가", "탱커", itemImg("tft_item_titansresolve")),
    CompletedItem("kraken", "크라켄의 분노", "bow", "cloak", "기본 공격마다 추가 공격력 중첩", "AD", itemImg("tft_item_krakenslayer")),
    CompletedItem("nashor", "내셔의 이빨", "bow", "belt", "스킬 사용 후 5초간 공격 속도 대폭 증가", "AP", itemImg("tft_item_leviathan")),
    CompletedItem("lw", "최후의 속삭임", "bow", "glove", "물리 피해 시 대상 방어력 30% 파쇄", "AD", itemImg("tft_item_lastwhisper")),
    // 지팡이 조합
    CompletedItem("rabadon", "라바돈의 죽음모자", "rod", "rod", "주문력 대폭 증가 + 피해 증폭", "AP", itemImg("tft_item_rabadonsdeathcap")),
    CompletedItem("archangel", "대천사의 지팡이", "rod", "tear", "전투 중 5초마다 주문력 지속 증가", "AP", itemImg("tft_item_archangelsstaff")),
    CompletedItem("crownguard", "크라운가드", "rod", "vest", "전투 시작 시 보호막, 깨지면 주문력 증가", "탱커", itemImg("tft_item_crownguard")),
    CompletedItem("spark", "이온 충격기", "rod", "cloak", "주변 적 마저 30% 감소 + 스킬 시전 시 감전", "탱커", itemImg("tft_item_ionicspark")),
    CompletedItem("morello", "모렐로노미콘", "rod", "belt", "스킬 피해 시 불태우기 + 치유 감소", "AP", itemImg("tft_item_morellonomicon")),
    CompletedItem("jg", "보석 건틀릿", "rod", "glove", "스킬 치명타 적용 + 높은 주문력", "AP", itemImg("tft_item_jeweledgauntlet")),
    // 여눈 조합
    CompletedItem("blue", "푸른 파수꾼", "tear", "tear", "최대 마나 감소 + 처치 관여 시 피해 증폭", "AP", itemImg("tft_item_bluebuff")),
    CompletedItem("vow", "수호자의 맹세", "tear", "vest", "시작 마나 대폭 증가 + 체력 40% 보호막", "탱커", itemImg("tft_item_frozenheart")),
    CompletedItem("adaptive", "적응형 투구", "tear", "cloak", "전열: 방마저+피격마나 / 후열: 주문력+초당마나", "유틸", itemImg("tft_item_adaptivehelm")),
    CompletedItem("redemption", "정령의 형상", "tear", "belt", "주기적 체력 회복 + 받는 피해 감소", "탱커", itemImg("tft_item_spiritvisagerr")),
    CompletedItem("hoj", "정의의 손길", "tear", "glove", "공격력/주문력 + 모든 피해 흡혈", "유틸", itemImg("tft_item_unstableconcoction")),
    // 조끼 조합
    CompletedItem("bramble", "덤불 조끼", "vest", "vest", "방어력 대폭 증가 + 치명타 추가 피해 감소", "탱커", itemImg("tft_item_bramblevest")),
    CompletedItem("gargoyle", "가고일 돌갑옷", "vest", "cloak", "자신을 노리는 적 수만큼 방어력·마저 증가", "탱커", itemImg("tft_item_gargoylestoneplate")),
    CompletedItem("sunfire", "태양불꽃 망토", "vest", "belt", "주변 적 2초마다 불태우기 + 치유 감소", "탱커", itemImg("tft_item_redbuff")),
    CompletedItem("steadfast", "굳건한 심장", "vest", "glove", "받는 피해 감소 (체력 50% 이상 시 강화)", "탱커", itemImg("tft_item_nightharvester")),
    // 망토 조합
    CompletedItem("dclaw", "용의 발톱", "cloak", "cloak", "마저 대폭 증가 + 주기적 최대 체력 회복", "탱커", itemImg("tft_item_dragonsclaw")),
    CompletedItem("evenshroud", "저녁갑주", "cloak", "belt", "주변 적 방어력 30% 파쇄 + 초반 방마저", "탱커", itemImg("tft_item_spectralgauntlet")),
    CompletedItem("qss", "수은", "cloak", "glove", "전투 시작 18초간 군중 제어(CC) 면역 + 공속", "AD", itemImg("tft_item_quicksilver")),
    // 벨트 조합
    CompletedItem("warmog", "워모그의 갑옷", "belt", "belt", "최대 체력 대폭 증가 (+추가 최대 체력%)", "탱커", itemImg("tft_item_warmogsarmor")),
    CompletedItem("guardbreaker", "타격대의 철퇴", "belt", "glove", "보호막·치명타 시 피해 증폭", "유틸", itemImg("tft_item_powergauntlet")),
    // 장갑 조합
    CompletedItem("tg", "도적의 장갑", "glove", "glove", "매 라운드 무작위 완성 아이템 2개 장착", "유틸", itemImg("tft_item_thiefsgloves"))
  )

  private val componentMap: Map<String, ItemComponent> = components.associateBy { it.id }

  private val itemMap: Map<String, CompletedItem> = completedItems.associateBy { it.id }

  private val builtInChampions: Map<String, ChampionInfo> = listOf(
    // 무법자 키아나 리롤 코어
    ChampionInfo(
      id = "Kennen", name = "케넨", cost = 1, portraitUrl = champImg("Kennen"),
      traits = listOf("True Damage", "수호자"), role = "초반 전열 CC·탱커",
      recommendedItemIds = listOf("sunfire", "evenshroud", "warmog", "gargoyle", "redemption"),
      itemSynergyTip = "초반 체력 관리용 태양불꽃 망토나 방어력 파쇄용 저녁갑주 효율이 좋습니다."
    ),
    ChampionInfo(
      id = "Gragas", name = "그라가스", cost = 2, portraitUrl = champImg("Gragas"),
      traits = listOf("디스코", "난동꾼", "주문술사"), role = "메인 탱커 (회복형)",
      recommendedItemIds = listOf("sunfire", "evenshroud", "warmog", "gargoyle", "dclaw", "redemption"),
      itemSynergyTip = "키아나 물리 딜을 보조하는 저녁갑주(방깎)와 치감용 태양불꽃 망토 조합이 베스트입니다."
    ),
    ChampionInfo(
      id = "Qiyana", name = "키아나", cost = 2, portraitUrl = champImg("Qiyana"),
      traits = listOf("True Damage", "무법자"), role = "메인 AD 근접 캐리",
      recommendedItemIds = listOf("hoj", "eon", "bt", "ie", "titan", "sterak"),
      itemSynergyTip = "근접 진입 후 생존이 핵심! 밤의 끝자락으로 어그로를 풀고 정의의 손길/피바라기로 버티며 폭딜합니다."
    ),
    ChampionInfo(
      id = "Ekko", name = "에코", cost = 3, portraitUrl = champImg("Ekko"),
      traits = listOf("True Damage", "수호자", "주문술사"), role = "핵심 3성 메인 탱커",
      recommendedItemIds = listOf("sunfire", "evenshroud", "vow", "gargoyle", "spark", "warmog"),
      itemSynergyTip = "보호막 회전율이 높아 수호자의 맹세·가고일·저녁갑주(또는 이블린용 이온 충격기)로 앞라인을 오래 버팁니다."
    ),
    ChampionInfo(
      id = "Evelynn", name = "이블린", cost = 3, portraitUrl = champImg("Evelynn"),
      traits = listOf("K/DA", "무법자"), role = "메인 AP 근접 암살 캐리",
      recommendedItemIds = listOf("jg", "rabadon", "gb", "hoj", "bt", "crownguard"),
      itemSynergyTip = "보석 건틀릿 + 흡혈(마법공학 총검/정의의 손길) 조합으로 광역 스킬 폭딜과 생존을 동시에 챙깁니다.",
      unlockCondition = "서로 다른 K/DA 또는 무법자 챔피언 3명"
    ),
    ChampionInfo(
      id = "KSante", name = "크산테", cost = 1, portraitUrl = champImg("KSante"),
      traits = listOf("Heartsteel", "수호자"), role = "전열 탱커·시너지",
      recommendedItemIds = listOf("warmog", "gargoyle", "bramble", "dclaw", "redemption"),
      itemSynergyTip = "남는 방어 아이템이나 도적의 장갑을 장착해 서브 탱커로 활용합니다."
    ),
    ChampionInfo(
      id = "Graves", name = "그레이브즈", cost = 4, portraitUrl = champImg("Graves"),
      traits = listOf("무법자", "처형자"), role = "후반 서브 AD 딜러",
      recommendedItemIds = listOf("tg", "bt", "ie", "sterak", "eon", "lw"),
      itemSynergyTip = "4코스트 서브 캐리로 도적의 장갑이나 남는 AD 딜템(피바라기·무한의 대검) 효율이 뛰어납니다."
    ),
    ChampionInfo(
      id = "Aurora", name = "오로라", cost = 4, portraitUrl = champImg("Aurora"),
      traits = listOf("K/DA", "주문술사"), role = "후반 서브 AP·유틸 캐리",
      recommendedItemIds = listOf("shiv", "morello", "shojin", "jg", "rabadon", "nashor"),
      itemSynergyTip = "공허의 지팡이(마저 파쇄)와 모렐로노미콘(치감)으로 이블린의 마법 대미지를 극대화합니다."
    ),
    // 전쟁기계 비치팝 애쉬
    ChampionInfo(
      id = "Ashe", name = "애쉬", cost = 2, portraitUrl = champImg("Ashe"),
      traits = listOf("비치팝", "사수"), role = "메인 AD 지속딜 캐리",
      recommendedItemIds = listOf("guinsoo", "kraken", "ie", "lw", "gs", "db"),
      itemSynergyTip = "구인수의 격노검을 최우선으로 만들고, 크라켄의 분노·무한의 대검으로 후반 DPS를 폭발시킵니다.",
      unlockCondition = "비치팝 챔피언에게 완성 아이템 2개 장착"
    ),
    ChampionInfo(
      id = "Amumu", name = "아무무", cost = 3, portraitUrl = champImg("Amumu"),
      traits = listOf("전쟁기계", "수호자"), role = "메인 탱커",
      recommendedItemIds = listOf("gargoyle", "warmog", "dclaw", "bramble", "redemption"),
      itemSynergyTip = "피해 감소와 높은 체력 시너지가 좋아 워모그 + 가고일 + 정령의 형상 3신기가 최상입니다."
    ),
    ChampionInfo(
      id = "Nautilus", name = "노틸러스", cost = 4, portraitUrl = champImg("Nautilus"),
      traits = listOf("전쟁기계", "비치팝"), role = "광역 CC 메인 탱커",
      recommendedItemIds = listOf("vow", "warmog", "evenshroud", "sunfire", "gargoyle"),
      itemSynergyTip = "수호자의 맹세로 광역 기절을 빠르게 1회 이상 띄우고 저녁갑주로 애쉬 딜을 지원하세요."
    ),
    ChampionInfo(
      id = "Braum", name = "브라움", cost = 3, portraitUrl = champImg("Braum"),
      traits = listOf("전쟁기계", "선봉대"), role = "전열 탱커",
      recommendedItemIds = listOf("bramble", "dclaw", "sunfire", "warmog"),
      itemSynergyTip = "방어력/마저 아이템을 두르면 전열 유지력이 크게 올라갑니다."
    ),
    ChampionInfo(
      id = "Jinx", name = "징크스", cost = 3, portraitUrl = champImg("Jinx"),
      traits = listOf("비치팝", "속사포"), role = "서브 원거리 AD 딜러",
      recommendedItemIds = listOf("guinsoo", "lw", "rfc", "ie", "gs"),
      itemSynergyTip = "붉은 덩굴정령이나 최후의 속삭임으로 광역 치감·방깎 역할을 완벽히 수행합니다."
    ),
    ChampionInfo(
      id = "Zeri", name = "제리", cost = 4, portraitUrl = champImg("Zeri"),
      traits = listOf("비치팝", "속사포"), role = "후반 듀오 AD 캐리",
      recommendedItemIds = listOf("guinsoo", "ie", "gs", "kraken", "qss"),
      itemSynergyTip = "구인수 + 무한의 대검 + 수은으로 후반 캐리력을 완성합니다."
    ),
    // 재즈 아리 & 오로라 밸류
    ChampionInfo(
      id = "Ahri", name = "아리", cost = 4, portraitUrl = champImg("Ahri"),
      traits = listOf("K/DA", "주문술사"), role = "메인 AP 폭딜 캐리",
      recommendedItemIds = listOf("blue", "nashor", "jg", "rabadon", "shojin", "gb"),
      itemSynergyTip = "낮은 마나통 덕분에 푸른 파수꾼 + 내셔의 이빨 + 보석 건틀릿 조합 시 스킬 회전이 압도적입니다."
    ),
    ChampionInfo(
      id = "Seraphine", name = "세라핀", cost = 2, portraitUrl = champImg("Seraphine"),
      traits = listOf("K/DA", "주문술사"), role = "초중반 빌드업 & 유틸 AP",
      recommendedItemIds = listOf("shojin", "morello", "shiv", "archangel", "jg"),
      itemSynergyTip = "초반 아리/오로라 아이템 거치대로 활용하며, 모렐로·공허의 지팡이로 팀 전체 딜을 올려줍니다.",
      unlockCondition = "2스테이지 공동 선택 전 상점 리롤 4회"
    ),
    ChampionInfo(
      id = "Neeko", name = "니코", cost = 3, portraitUrl = champImg("Neeko"),
      traits = listOf("K/DA", "수호자"), role = "메인 탱커",
      recommendedItemIds = listOf("warmog", "gargoyle", "spark", "crownguard", "redemption"),
      itemSynergyTip = "체력 비례 보호막 효율이 높아 워모그 + 이온 충격기(마저 파쇄)가 핵심입니다."
    ),
    ChampionInfo(
      id = "Bard", name = "바드", cost = 2, portraitUrl = champImg("Bard"),
      traits = listOf("재즈", "현혹술사"), role = "시너지·서브 딜러",
      recommendedItemIds = listOf("shojin", "guinsoo", "archangel", "morello"),
      itemSynergyTip = "재즈 시너지 핵심 기물로, 남는 마나/공속 아이템을 줍니다."
    ),
    ChampionInfo(
      id = "MissFortune", name = "미스 포츈", cost = 3, portraitUrl = champImg("MissFortune"),
      traits = listOf("재즈", "거물"), role = "시너지·서브 원딜",
      recommendedItemIds = listOf("ie", "lw", "gs", "rfc"),
      itemSynergyTip = "재즈 시너지 확보 및 남는 AD 아이템 거치대로 훌륭합니다."
    ),
    ChampionInfo(
      id = "Sona", name = "소나", cost = 5, portraitUrl = champImg("Sona"),
      traits = listOf("주문술사", "믹스마스터"), role = "5코스트 핵심 유틸·버퍼",
      recommendedItemIds = listOf("guinsoo", "shojin", "rfc", "archangel"),
      itemSynergyTip = "공속/마나 아이템(구인수·쇼진)을 주면 아군 전체 공속·보호막 버프 회전율이 급상승합니다."
    ),
    ChampionInfo(
      id = "Rakan", name = "라칸", cost = 5, portraitUrl = champImg("Rakan"),
      traits = listOf("재즈", "수호자"), role = "후반 밸류 메인 탱커·CC",
      recommendedItemIds = listOf("vow", "warmog", "dclaw", "gargoyle", "spark"),
      itemSynergyTip = "광역 도발/에어본과 보호막이 강력해 수호자의 맹세·워모그 효율이 최상입니다.",
      unlockCondition = "8레벨 이상에서 4연승 또는 3연패 달성"
    ),
    // 재주꾼 베인·드레이븐 & 알리스타
    ChampionInfo(
      id = "Vayne", name = "베인", cost = 2, portraitUrl = champImg("Vayne"),
      traits = listOf("재주꾼", "사수"), role = "메인 3성 고정피해 원딜",
      recommendedItemIds = listOf("guinsoo", "kraken", "gs", "ie", "qss"),
      itemSynergyTip = "공속이 곧 고정 피해 횟수! 구인수 1~2개 + 크라켄/거인 학살자가 베스트입니다."
    ),
    ChampionInfo(
      id = "Draven", name = "드레이븐", cost = 3, portraitUrl = champImg("Draven"),
      traits = listOf("재주꾼", "처형자"), role = "메인 3성 폭딜 원딜",
      recommendedItemIds = listOf("ie", "lw", "bt", "guinsoo", "gs"),
      itemSynergyTip = "도끼 한 방 대미지를 극대화하는 무한의 대검 + 최후의 속삭임 + 피바라기가 핵심입니다."
    ),
    ChampionInfo(
      id = "Alistar", name = "알리스타", cost = 4, portraitUrl = champImg("Alistar"),
      traits = listOf("재주꾼", "선봉대"), role = "핵심 메인 탱커",
      recommendedItemIds = listOf("gargoyle", "warmog", "bramble", "dclaw", "evenshroud"),
      itemSynergyTip = "단독 1열 배치 시 가고일 돌갑옷 + 워모그로 압도적인 탱킹력을 발휘합니다.",
      unlockCondition = "7레벨 이상에서 주문술사/사수에게 쇠사슬 조끼 장착"
    ),
    ChampionInfo(
      id = "Mordekaiser", name = "모데카이저", cost = 3, portraitUrl = champImg("Mordekaiser"),
      traits = listOf("펜타킬", "선봉대"), role = "전열 탱커·브루저",
      recommendedItemIds = listOf("crownguard", "warmog", "spark", "dclaw", "sunfire"),
      itemSynergyTip = "보호막 계수가 좋아 크라운가드·워모그·태양불꽃 망토가 잘 어울립니다."
    ),
    // 하이퍼팝 직스·룰루 리롤
    ChampionInfo(
      id = "Ziggs", name = "직스", cost = 1, portraitUrl = champImg("Ziggs"),
      traits = listOf("하이퍼팝", "현혹술사"), role = "초반 핵심 3성 AP 캐리",
      recommendedItemIds = listOf("shojin", "jg", "nashor", "rabadon", "morello"),
      itemSynergyTip = "스킬 회전이 빠를수록 하이퍼팝 아군 마나·공속 버프가 폭발합니다. 쇼진 + 내셔 필수!"
    ),
    ChampionInfo(
      id = "Lulu", name = "룰루", cost = 2, portraitUrl = champImg("Lulu"),
      traits = listOf("하이퍼팝", "주문술사"), role = "메인 3성 AP·버퍼 캐리",
      recommendedItemIds = listOf("shojin", "blue", "jg", "rabadon", "archangel"),
      itemSynergyTip = "스킬 2회마다 광역 기절을 걸어 쇼진/푸른 파수꾼 + 보석 건틀릿 효율이 매우 높습니다.",
      unlockCondition = "활성화된 하이퍼팝 챔피언이 스킬 총 10회 시전"
    ),
    ChampionInfo(
      id = "Blitzcrank", name = "블리츠크랭크", cost = 4, portraitUrl = champImg("Blitzcrank"),
      traits = listOf("디스코", "선봉대"), role = "메인 탱커",
      recommendedItemIds = listOf("warmog", "gargoyle", "dclaw", "bramble", "spark"),
      itemSynergyTip = "보호막과 주기적 광역 마법 피해 덕분에 워모그 + 이온 충격기 시너지가 뛰어납니다."
    ),
    ChampionInfo(
      id = "Malzahar", name = "말자하", cost = 3, portraitUrl = champImg("Malzahar"),
      traits = listOf("주문술사", "현혹술사"), role = "지속딜 AP 캐리",
      recommendedItemIds = listOf("morello", "shiv", "shojin", "archangel", "blue"),
      itemSynergyTip = "도트 피해가 전이되어 모렐로노미콘 + 공허의 지팡이 효율이 최상급입니다."
    )
  ).associateBy { it.id }

  private val builtInDecks: List<TftDeck> = listOf(
    // 1. 사용자 첨부 스크린샷과 동일한 핵심 덱: 무법자 키아나 리롤
    TftDeck(
      id = "renegade-qiyana-reroll",
      name = "무법자 키아나 리롤",
      tier = DeckTier.S,
      playstyle = "6렙 리롤",
      difficulty = "보통",
      avgPlace = "3.78",
      teamCode = "012f3a1c0b1e281d3400TFTSet19",
      traits = listOf("True Damage 4", "무법자 4", "K/DA 3", "수호자 2"),
      finalUnits = listOf(
        DeckUnit("Kennen", 0, 4, targetStars = 2),
        DeckUnit("Gragas", 0, 1, targetStars = 3, itemIds = listOf("sunfire", "evenshroud")),
        DeckUnit("Qiyana", 0, 0, isCarry = true, targetStars = 3, itemIds = listOf("hoj", "eon", "hoj")),
        DeckUnit("Ekko", 0, 2, isCarry = true, targetStars = 3, itemIds = listOf("sunfire", "evenshroud", "vow")),
        DeckUnit("Evelynn", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("jg", "rabadon", "gb")),
        DeckUnit("KSante", 0, 5, targetStars = 2),
        DeckUnit("Graves", 2, 6, targetStars = 2, itemIds = listOf("tg")),
        DeckUnit("Aurora", 3, 6, targetStars = 2, itemIds = listOf("shiv"))
      ),
      levelLineups = mapOf(
        5 to listOf(
          DeckUnit("Qiyana", 0, 0, isCarry = true, targetStars = 2, itemIds = listOf("hoj", "eon", "hoj")),
          DeckUnit("Gragas", 0, 1, targetStars = 2, itemIds = listOf("sunfire", "evenshroud")),
          DeckUnit("Ekko", 0, 2, targetStars = 1),
          DeckUnit("Evelynn", 0, 3, targetStars = 1),
          DeckUnit("Kennen", 0, 4, targetStars = 2)
        ),
        6 to listOf(
          DeckUnit("Qiyana", 0, 0, isCarry = true, targetStars = 3, itemIds = listOf("hoj", "eon", "bt")),
          DeckUnit("Gragas", 0, 1, targetStars = 2, itemIds = listOf("sunfire", "evenshroud")),
          DeckUnit("Ekko", 0, 2, isCarry = true, targetStars = 2, itemIds = listOf("vow", "gargoyle")),
          DeckUnit("Evelynn", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("jg", "gb")),
          DeckUnit("Kennen", 0, 4, targetStars = 2),
          DeckUnit("KSante", 0, 5, targetStars = 2)
        ),
        7 to listOf(
          DeckUnit("Qiyana", 0, 0, isCarry = true, targetStars = 3, itemIds = listOf("hoj", "eon", "bt")),
          DeckUnit("Gragas", 0, 1, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Ekko", 0, 2, isCarry = true, targetStars = 3, itemIds = listOf("sunfire", "evenshroud", "vow")),
          DeckUnit("Evelynn", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("jg", "rabadon", "gb")),
          DeckUnit("Kennen", 0, 4, targetStars = 2),
          DeckUnit("KSante", 0, 5, targetStars = 2),
          DeckUnit("Graves", 2, 6, targetStars = 1, itemIds = listOf("tg"))
        ),
        8 to listOf(
          DeckUnit("Qiyana", 0, 0, isCarry = true, targetStars = 3, itemIds = listOf("hoj", "eon", "bt")),
          DeckUnit("Gragas", 0, 1, targetStars = 2),
          DeckUnit("Ekko", 0, 2, isCarry = true, targetStars = 3, itemIds = listOf("sunfire", "evenshroud", "vow")),
          DeckUnit("Evelynn", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("jg", "rabadon", "gb")),
          DeckUnit("Kennen", 0, 4, targetStars = 2),
          DeckUnit("KSante", 0, 5, targetStars = 2),
          DeckUnit("Graves", 2, 6, targetStars = 2, itemIds = listOf("tg")),
          DeckUnit("Aurora", 3, 6, targetStars = 2, itemIds = listOf("shiv"))
        ),
        9 to listOf(
          DeckUnit("Qiyana", 0, 0, isCarry = true, targetStars = 3, itemIds = listOf("hoj", "eon", "bt")),
          DeckUnit("Gragas", 0, 1, targetStars = 2),
          DeckUnit("Ekko", 0, 2, isCarry = true, targetStars = 3, itemIds = listOf("sunfire", "evenshroud", "vow")),
          DeckUnit("Evelynn", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("jg", "rabadon", "gb")),
          DeckUnit("Kennen", 0, 4, targetStars = 2),
          DeckUnit("KSante", 0, 5, targetStars = 2),
          DeckUnit("Graves", 2, 6, targetStars = 2, itemIds = listOf("tg")),
          DeckUnit("Aurora", 3, 6, targetStars = 2, itemIds = listOf("shiv", "morello")),
          DeckUnit("Sona", 3, 5, targetStars = 2, itemIds = listOf("shojin"))
        ),
        10 to listOf(
          DeckUnit("Qiyana", 0, 0, isCarry = true, targetStars = 3, itemIds = listOf("hoj", "eon", "bt")),
          DeckUnit("Gragas", 0, 1, targetStars = 2),
          DeckUnit("Ekko", 0, 2, isCarry = true, targetStars = 3, itemIds = listOf("sunfire", "evenshroud", "vow")),
          DeckUnit("Evelynn", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("jg", "rabadon", "gb")),
          DeckUnit("Kennen", 0, 4, targetStars = 2),
          DeckUnit("KSante", 0, 5, targetStars = 2),
          DeckUnit("Rakan", 0, 6, targetStars = 2, itemIds = listOf("warmog")),
          DeckUnit("Graves", 2, 6, targetStars = 2, itemIds = listOf("tg")),
          DeckUnit("Aurora", 3, 6, targetStars = 2, itemIds = listOf("shiv", "morello")),
          DeckUnit("Sona", 3, 5, targetStars = 2, itemIds = listOf("shojin", "guinsoo"))
        )
      ),
      recommendedAugments = listOf("별이 빛나는 밤", "프리즘 티켓", "흡혈의 활력", "무법자 문장"),
      guideTips = "초반 K/DA 또는 무법자 3명을 올려 이블린을 먼저 해금하세요! 6레벨 슬로우 리롤로 키아나 3성 → 7레벨에서 에코·이블린 3성작 후 8레벨에 오로라(마저 파쇄) 투입."
    ),

    // 2. 전쟁기계 비치팝 애쉬
    TftDeck(
      id = "war-machine-ashe",
      name = "전쟁기계 비치팝 애쉬",
      tier = DeckTier.S,
      playstyle = "6렙 리롤 / 패스트8",
      difficulty = "쉬움",
      avgPlace = "3.85",
      teamCode = "0132110a0f1b242c00TFTSet19",
      traits = listOf("비치팝 4", "전쟁기계 4", "속사포 2", "수호자 2"),
      finalUnits = listOf(
        DeckUnit("Amumu", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("gargoyle", "warmog", "dclaw")),
        DeckUnit("Nautilus", 0, 2, isCarry = true, targetStars = 2, itemIds = listOf("vow", "evenshroud")),
        DeckUnit("Braum", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
        DeckUnit("Mordekaiser", 0, 5, targetStars = 2),
        DeckUnit("Ashe", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "ie")),
        DeckUnit("Jinx", 3, 1, targetStars = 2, itemIds = listOf("lw", "rfc")),
        DeckUnit("Zeri", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("guinsoo", "gs"))
      ),
      levelLineups = mapOf(
        5 to listOf(
          DeckUnit("Amumu", 0, 3, targetStars = 2, itemIds = listOf("gargoyle")),
          DeckUnit("Braum", 0, 2, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("KSante", 0, 4, targetStars = 2),
          DeckUnit("Ashe", 3, 0, isCarry = true, targetStars = 2, itemIds = listOf("guinsoo", "kraken")),
          DeckUnit("Jinx", 3, 6, targetStars = 1, itemIds = listOf("lw"))
        ),
        6 to listOf(
          DeckUnit("Amumu", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("gargoyle", "warmog")),
          DeckUnit("Braum", 0, 2, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Mordekaiser", 0, 4, targetStars = 2),
          DeckUnit("KSante", 0, 5, targetStars = 2),
          DeckUnit("Ashe", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "ie")),
          DeckUnit("Jinx", 3, 6, targetStars = 2, itemIds = listOf("lw"))
        ),
        7 to listOf(
          DeckUnit("Amumu", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("gargoyle", "warmog", "dclaw")),
          DeckUnit("Nautilus", 0, 2, targetStars = 1, itemIds = listOf("vow", "evenshroud")),
          DeckUnit("Braum", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Mordekaiser", 0, 5, targetStars = 2),
          DeckUnit("Ashe", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "ie")),
          DeckUnit("Jinx", 3, 1, targetStars = 2, itemIds = listOf("lw")),
          DeckUnit("Zeri", 3, 6, targetStars = 1, itemIds = listOf("gs"))
        ),
        8 to listOf(
          DeckUnit("Amumu", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("gargoyle", "warmog", "dclaw")),
          DeckUnit("Nautilus", 0, 2, isCarry = true, targetStars = 2, itemIds = listOf("vow", "evenshroud")),
          DeckUnit("Braum", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Mordekaiser", 0, 5, targetStars = 2),
          DeckUnit("Blitzcrank", 0, 1, targetStars = 2),
          DeckUnit("Ashe", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "ie")),
          DeckUnit("Jinx", 3, 1, targetStars = 2, itemIds = listOf("lw", "rfc")),
          DeckUnit("Zeri", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("guinsoo", "gs"))
        ),
        9 to listOf(
          DeckUnit("Amumu", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("gargoyle", "warmog", "dclaw")),
          DeckUnit("Nautilus", 0, 2, isCarry = true, targetStars = 2, itemIds = listOf("vow", "evenshroud")),
          DeckUnit("Braum", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Mordekaiser", 0, 5, targetStars = 2),
          DeckUnit("Blitzcrank", 0, 1, targetStars = 2),
          DeckUnit("Ashe", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "ie")),
          DeckUnit("Jinx", 3, 1, targetStars = 2, itemIds = listOf("lw", "rfc")),
          DeckUnit("Zeri", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("guinsoo", "gs")),
          DeckUnit("Sona", 3, 5, targetStars = 2, itemIds = listOf("shojin"))
        ),
        10 to listOf(
          DeckUnit("Amumu", 0, 3, isCarry = true, targetStars = 3, itemIds = listOf("gargoyle", "warmog", "dclaw")),
          DeckUnit("Nautilus", 0, 2, isCarry = true, targetStars = 2, itemIds = listOf("vow", "evenshroud")),
          DeckUnit("Braum", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Mordekaiser", 0, 5, targetStars = 2),
          DeckUnit("Blitzcrank", 0, 1, targetStars = 2),
          DeckUnit("Rakan", 0, 6, targetStars = 2, itemIds = listOf("redemption")),
          DeckUnit("Ashe", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "ie")),
          DeckUnit("Jinx", 3, 1, targetStars = 2, itemIds = listOf("lw", "rfc")),
          DeckUnit("Zeri", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("guinsoo", "gs")),
          DeckUnit("Sona", 3, 5, targetStars = 2, itemIds = listOf("shojin"))
        )
      ),
      recommendedAugments = listOf("판도라의 아이템", "전쟁기계 심장", "펌핑 업", "단결된 의지"),
      guideTips = "초반 징크스/비치팝 기물에 완성템 2개를 빠르게 넣어 애쉬를 해금하세요. 6레벨에서 애쉬 3성작 후 8레벨 노틸러스·제리로 밸류업!"
    ),

    // 3. 재즈 아리 & 오로라 밸류
    TftDeck(
      id = "jazz-ahri-aurora",
      name = "재즈 아리 & 오로라 밸류",
      tier = DeckTier.A,
      playstyle = "패스트 8",
      difficulty = "보통",
      avgPlace = "4.04",
      teamCode = "010519212a31143800TFTSet19",
      traits = listOf("K/DA 5", "주문술사 4", "재즈 2", "수호자 2"),
      finalUnits = listOf(
        DeckUnit("Neeko", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
        DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "sunfire")),
        DeckUnit("Rakan", 0, 4, isCarry = true, targetStars = 2, itemIds = listOf("dclaw", "redemption")),
        DeckUnit("Seraphine", 3, 1, targetStars = 2, itemIds = listOf("morello")),
        DeckUnit("Bard", 3, 2, targetStars = 2),
        DeckUnit("Ahri", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("blue", "nashor", "jg")),
        DeckUnit("Aurora", 3, 5, isCarry = true, targetStars = 2, itemIds = listOf("shojin", "shiv", "rabadon")),
        DeckUnit("Sona", 3, 0, targetStars = 2, itemIds = listOf("guinsoo"))
      ),
      levelLineups = mapOf(
        5 to listOf(
          DeckUnit("Kennen", 0, 2, targetStars = 2, itemIds = listOf("warmog")),
          DeckUnit("Neeko", 0, 3, targetStars = 2, itemIds = listOf("spark")),
          DeckUnit("Seraphine", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("blue", "jg")),
          DeckUnit("Bard", 3, 5, targetStars = 1),
          DeckUnit("Lulu", 3, 0, targetStars = 1)
        ),
        6 to listOf(
          DeckUnit("Kennen", 0, 2, targetStars = 2),
          DeckUnit("Neeko", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "spark")),
          DeckUnit("Ekko", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Seraphine", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("blue", "nashor", "jg")),
          DeckUnit("Bard", 3, 5, targetStars = 2),
          DeckUnit("MissFortune", 3, 0, targetStars = 2)
        ),
        7 to listOf(
          DeckUnit("Neeko", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "sunfire")),
          DeckUnit("KSante", 0, 4, targetStars = 2),
          DeckUnit("Seraphine", 3, 1, targetStars = 2, itemIds = listOf("morello")),
          DeckUnit("Bard", 3, 2, targetStars = 2),
          DeckUnit("Ahri", 3, 6, isCarry = true, targetStars = 1, itemIds = listOf("blue", "nashor", "jg")),
          DeckUnit("Aurora", 3, 5, targetStars = 1, itemIds = listOf("shiv"))
        ),
        8 to listOf(
          DeckUnit("Neeko", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "sunfire")),
          DeckUnit("Blitzcrank", 0, 4, targetStars = 2, itemIds = listOf("dclaw")),
          DeckUnit("Seraphine", 3, 1, targetStars = 2, itemIds = listOf("morello")),
          DeckUnit("Bard", 3, 2, targetStars = 2),
          DeckUnit("MissFortune", 3, 0, targetStars = 2),
          DeckUnit("Ahri", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("blue", "nashor", "jg")),
          DeckUnit("Aurora", 3, 5, isCarry = true, targetStars = 2, itemIds = listOf("shojin", "shiv", "rabadon"))
        ),
        9 to listOf(
          DeckUnit("Neeko", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "sunfire")),
          DeckUnit("Rakan", 0, 4, isCarry = true, targetStars = 2, itemIds = listOf("dclaw", "redemption")),
          DeckUnit("Seraphine", 3, 1, targetStars = 2, itemIds = listOf("morello")),
          DeckUnit("Bard", 3, 2, targetStars = 2),
          DeckUnit("MissFortune", 3, 0, targetStars = 2),
          DeckUnit("Ahri", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("blue", "nashor", "jg")),
          DeckUnit("Aurora", 3, 5, isCarry = true, targetStars = 2, itemIds = listOf("shojin", "shiv", "rabadon")),
          DeckUnit("Sona", 3, 4, targetStars = 2, itemIds = listOf("guinsoo"))
        ),
        10 to listOf(
          DeckUnit("Neeko", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "sunfire")),
          DeckUnit("Rakan", 0, 4, isCarry = true, targetStars = 2, itemIds = listOf("dclaw", "redemption")),
          DeckUnit("Blitzcrank", 0, 5, targetStars = 2),
          DeckUnit("Seraphine", 3, 1, targetStars = 2, itemIds = listOf("morello")),
          DeckUnit("Bard", 3, 2, targetStars = 2),
          DeckUnit("MissFortune", 3, 0, targetStars = 2),
          DeckUnit("Ahri", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("blue", "nashor", "jg")),
          DeckUnit("Aurora", 3, 5, isCarry = true, targetStars = 2, itemIds = listOf("shojin", "shiv", "rabadon")),
          DeckUnit("Sona", 3, 4, targetStars = 2, itemIds = listOf("guinsoo"))
        )
      ),
      recommendedAugments = listOf("보석 연꽃", "레벨 업!", "마나 순환", "재즈의 열기"),
      guideTips = "세라핀에 아리 템을 맡겨 초반 연승 빌드업! 4-2에 8레벨 리롤로 아리·오로라·니코 2성 완성 후 9레벨 라칸·소나로 마무리."
    ),

    // 4. 재주꾼 베인·드레이븐 리롤
    TftDeck(
      id = "trickster-vayne-draven",
      name = "재주꾼 베인·드레이븐 리롤",
      tier = DeckTier.S,
      playstyle = "6~7렙 리롤",
      difficulty = "쉬움",
      avgPlace = "3.91",
      teamCode = "01220c11181e2b3300TFTSet19",
      traits = listOf("재주꾼 4", "선봉대 4", "사수 2", "처형자 2"),
      finalUnits = listOf(
        DeckUnit("Alistar", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("gargoyle", "warmog", "evenshroud")),
        DeckUnit("Mordekaiser", 0, 2, targetStars = 2, itemIds = listOf("sunfire", "dclaw")),
        DeckUnit("Braum", 0, 4, targetStars = 2),
        DeckUnit("Blitzcrank", 0, 5, targetStars = 2),
        DeckUnit("Vayne", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "gs")),
        DeckUnit("Draven", 3, 6, isCarry = true, targetStars = 3, itemIds = listOf("ie", "lw", "bt")),
        DeckUnit("Graves", 2, 5, targetStars = 2, itemIds = listOf("tg"))
      ),
      levelLineups = mapOf(
        5 to listOf(
          DeckUnit("Mordekaiser", 0, 3, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Braum", 0, 2, targetStars = 2, itemIds = listOf("warmog")),
          DeckUnit("KSante", 0, 4, targetStars = 2),
          DeckUnit("Vayne", 3, 0, isCarry = true, targetStars = 2, itemIds = listOf("guinsoo", "kraken")),
          DeckUnit("Draven", 3, 6, targetStars = 1, itemIds = listOf("ie"))
        ),
        6 to listOf(
          DeckUnit("Mordekaiser", 0, 3, targetStars = 2, itemIds = listOf("sunfire", "warmog")),
          DeckUnit("Braum", 0, 2, targetStars = 2),
          DeckUnit("KSante", 0, 4, targetStars = 2),
          DeckUnit("Vayne", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "gs")),
          DeckUnit("Draven", 3, 6, isCarry = true, targetStars = 2, itemIds = listOf("ie", "lw")),
          DeckUnit("Ashe", 3, 1, targetStars = 2)
        ),
        7 to listOf(
          DeckUnit("Alistar", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("gargoyle", "warmog", "evenshroud")),
          DeckUnit("Mordekaiser", 0, 2, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Braum", 0, 4, targetStars = 2),
          DeckUnit("Blitzcrank", 0, 5, targetStars = 1),
          DeckUnit("Vayne", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "gs")),
          DeckUnit("Draven", 3, 6, isCarry = true, targetStars = 3, itemIds = listOf("ie", "lw", "bt")),
          DeckUnit("Graves", 2, 5, targetStars = 1)
        ),
        8 to listOf(
          DeckUnit("Alistar", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("gargoyle", "warmog", "evenshroud")),
          DeckUnit("Mordekaiser", 0, 2, targetStars = 2, itemIds = listOf("sunfire", "dclaw")),
          DeckUnit("Braum", 0, 4, targetStars = 2),
          DeckUnit("Blitzcrank", 0, 5, targetStars = 2),
          DeckUnit("Vayne", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "gs")),
          DeckUnit("Draven", 3, 6, isCarry = true, targetStars = 3, itemIds = listOf("ie", "lw", "bt")),
          DeckUnit("Graves", 2, 5, targetStars = 2, itemIds = listOf("tg")),
          DeckUnit("Ashe", 3, 1, targetStars = 2)
        ),
        9 to listOf(
          DeckUnit("Alistar", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("gargoyle", "warmog", "evenshroud")),
          DeckUnit("Mordekaiser", 0, 2, targetStars = 2, itemIds = listOf("sunfire", "dclaw")),
          DeckUnit("Braum", 0, 4, targetStars = 2),
          DeckUnit("Blitzcrank", 0, 5, targetStars = 2),
          DeckUnit("Rakan", 0, 1, targetStars = 2),
          DeckUnit("Vayne", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "gs")),
          DeckUnit("Draven", 3, 6, isCarry = true, targetStars = 3, itemIds = listOf("ie", "lw", "bt")),
          DeckUnit("Graves", 2, 5, targetStars = 2, itemIds = listOf("tg")),
          DeckUnit("Ashe", 3, 1, targetStars = 2)
        ),
        10 to listOf(
          DeckUnit("Alistar", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("gargoyle", "warmog", "evenshroud")),
          DeckUnit("Mordekaiser", 0, 2, targetStars = 2, itemIds = listOf("sunfire", "dclaw")),
          DeckUnit("Braum", 0, 4, targetStars = 2),
          DeckUnit("Blitzcrank", 0, 5, targetStars = 2),
          DeckUnit("Rakan", 0, 1, targetStars = 2),
          DeckUnit("Vayne", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("guinsoo", "kraken", "gs")),
          DeckUnit("Draven", 3, 6, isCarry = true, targetStars = 3, itemIds = listOf("ie", "lw", "bt")),
          DeckUnit("Graves", 2, 5, targetStars = 2, itemIds = listOf("tg")),
          DeckUnit("Ashe", 3, 1, targetStars = 2),
          DeckUnit("Sona", 3, 3, targetStars = 2, itemIds = listOf("shojin"))
        )
      ),
      recommendedAugments = listOf("영웅 꾸러미", "프리즘 티켓", "큰 손", "최후의 저항"),
      guideTips = "7레벨 도달 시 베인이나 사수에게 쇠사슬 조끼를 잠시 올려 알리스타를 해금하세요! 베인·드레이븐 양쪽 코너 분산 배치가 핵심."
    ),

    // 5. 하이퍼팝 직스·룰루 리롤
    TftDeck(
      id = "hyperpop-ziggs-lulu",
      name = "하이퍼팝 직스·룰루 리롤",
      tier = DeckTier.A,
      playstyle = "5~6렙 리롤",
      difficulty = "쉬움",
      avgPlace = "4.15",
      teamCode = "013a17261f0e293000TFTSet19",
      traits = listOf("하이퍼팝 2", "주문술사 4", "현혹술사 2", "선봉대 2"),
      finalUnits = listOf(
        DeckUnit("Blitzcrank", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
        DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "dclaw")),
        DeckUnit("Gragas", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
        DeckUnit("Ziggs", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("shojin", "nashor", "jg")),
        DeckUnit("Lulu", 3, 1, isCarry = true, targetStars = 3, itemIds = listOf("blue", "jg", "rabadon")),
        DeckUnit("Malzahar", 3, 5, targetStars = 2, itemIds = listOf("morello", "shiv")),
        DeckUnit("Aurora", 3, 6, targetStars = 2, itemIds = listOf("rabadon"))
      ),
      levelLineups = mapOf(
        5 to listOf(
          DeckUnit("Gragas", 0, 3, targetStars = 2, itemIds = listOf("warmog")),
          DeckUnit("Kennen", 0, 2, targetStars = 2, itemIds = listOf("spark")),
          DeckUnit("Ziggs", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("shojin", "nashor")),
          DeckUnit("Lulu", 3, 1, isCarry = true, targetStars = 2, itemIds = listOf("blue", "jg")),
          DeckUnit("Bard", 3, 6, targetStars = 1)
        ),
        6 to listOf(
          DeckUnit("Gragas", 0, 3, targetStars = 2, itemIds = listOf("warmog", "sunfire")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("spark")),
          DeckUnit("Kennen", 0, 4, targetStars = 2),
          DeckUnit("Ziggs", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("shojin", "nashor", "jg")),
          DeckUnit("Lulu", 3, 1, isCarry = true, targetStars = 3, itemIds = listOf("blue", "jg", "rabadon")),
          DeckUnit("Malzahar", 3, 6, targetStars = 2, itemIds = listOf("morello"))
        ),
        7 to listOf(
          DeckUnit("Blitzcrank", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow")),
          DeckUnit("Gragas", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Ziggs", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("shojin", "nashor", "jg")),
          DeckUnit("Lulu", 3, 1, isCarry = true, targetStars = 3, itemIds = listOf("blue", "jg", "rabadon")),
          DeckUnit("Malzahar", 3, 5, targetStars = 2, itemIds = listOf("morello", "shiv")),
          DeckUnit("Aurora", 3, 6, targetStars = 1)
        ),
        8 to listOf(
          DeckUnit("Blitzcrank", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "dclaw")),
          DeckUnit("Gragas", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Neeko", 0, 1, targetStars = 2),
          DeckUnit("Ziggs", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("shojin", "nashor", "jg")),
          DeckUnit("Lulu", 3, 1, isCarry = true, targetStars = 3, itemIds = listOf("blue", "jg", "rabadon")),
          DeckUnit("Malzahar", 3, 5, targetStars = 2, itemIds = listOf("morello", "shiv")),
          DeckUnit("Aurora", 3, 6, targetStars = 2, itemIds = listOf("rabadon"))
        ),
        9 to listOf(
          DeckUnit("Blitzcrank", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "dclaw")),
          DeckUnit("Gragas", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Neeko", 0, 1, targetStars = 2),
          DeckUnit("Ziggs", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("shojin", "nashor", "jg")),
          DeckUnit("Lulu", 3, 1, isCarry = true, targetStars = 3, itemIds = listOf("blue", "jg", "rabadon")),
          DeckUnit("Malzahar", 3, 5, targetStars = 2, itemIds = listOf("morello", "shiv")),
          DeckUnit("Aurora", 3, 6, targetStars = 2, itemIds = listOf("rabadon")),
          DeckUnit("Sona", 3, 4, targetStars = 2, itemIds = listOf("guinsoo"))
        ),
        10 to listOf(
          DeckUnit("Blitzcrank", 0, 3, isCarry = true, targetStars = 2, itemIds = listOf("warmog", "gargoyle", "spark")),
          DeckUnit("Ekko", 0, 2, targetStars = 2, itemIds = listOf("vow", "dclaw")),
          DeckUnit("Gragas", 0, 4, targetStars = 2, itemIds = listOf("sunfire")),
          DeckUnit("Neeko", 0, 1, targetStars = 2),
          DeckUnit("Rakan", 0, 5, targetStars = 2),
          DeckUnit("Ziggs", 3, 0, isCarry = true, targetStars = 3, itemIds = listOf("shojin", "nashor", "jg")),
          DeckUnit("Lulu", 3, 1, isCarry = true, targetStars = 3, itemIds = listOf("blue", "jg", "rabadon")),
          DeckUnit("Malzahar", 3, 5, targetStars = 2, itemIds = listOf("morello", "shiv")),
          DeckUnit("Aurora", 3, 6, targetStars = 2, itemIds = listOf("rabadon")),
          DeckUnit("Sona", 3, 4, targetStars = 2, itemIds = listOf("guinsoo"))
        )
      ),
      recommendedAugments = listOf("황금 티켓", "마나 순환", "보석 연꽃", "깃털처럼 가볍게"),
      guideTips = "직스에게 마나/공속 템을 먼저 주어 스킬 10회를 빠르게 채워 룰루를 해금하세요! 직스·룰루를 인접 배치하면 서로 마나·공속 버프를 무한 공급합니다."
    )
  )

  val augments: List<AugmentInfo> = listOf(
    // 프리즘 (Prismatic)
    AugmentInfo("prismatic_ticket", "프리즘 티켓", DeckTier.S, AugmentGrade.PRISMATIC, "3.81", "리롤", "상점을 새로고침할 때마다 45% 확률로 무료 리롤 획득", "키아나·애쉬·베인 같은 2~3코 리롤 덱에서 1티어 필수 증강"),
    AugmentInfo("level_up", "레벨 업!", DeckTier.S, AugmentGrade.PRISMATIC, "3.84", "경제", "경험치 구매 시 추가 경험치 획득 + 즉시 경험치 제공", "패스트 8 / 패스트 9 밸류 덱(아리·오로라) 진입 시 최상급"),
    AugmentInfo("new_recruit", "신병", DeckTier.S, AugmentGrade.PRISMATIC, "3.87", "전투", "최대 팀 크기 +1 및 챔피언 복제기 획득", "어느 덱에서도 시너지 1단계 업 + 밸류 상승으로 무조건 1티어"),
    AugmentInfo("jeweled_lotus_3", "보석 연꽃 III", DeckTier.S, AugmentGrade.PRISMATIC, "3.90", "전투", "아군 스킬에 치명타 적용 + 높은 치명타 확률 부여", "보석 건틀릿/무한의 대검 자리를 딜템으로 대체 가능"),
    AugmentInfo("radiant_relics", "찬란한 유물", DeckTier.S, AugmentGrade.PRISMATIC, "3.92", "아이템", "찬란한 아이템 5종 중 1개 선택 + 자석 제거기 획득", "메인 캐리(키아나·애쉬·아리)에 찬란한 코어템 장착 시 폭발력 극대화"),
    AugmentInfo("hedge_fund", "헤지펀드", DeckTier.A, AugmentGrade.PRISMATIC, "4.06", "경제", "골드 대량 획득 및 최대 이자 한도 10골드로 증가", "2-1에 집고 5연패 또는 연승으로 100골드 이자 굴려 패스트 9"),
    AugmentInfo("pandoras_items_3", "판도라의 아이템 III", DeckTier.A, AugmentGrade.PRISMATIC, "4.12", "아이템", "찬란한 아이템 1개 획득 + 매 라운드 대기석 아이템 무작위 변환", "특정 3신기 의존도가 높은 캐리 덱에서 안정성 보장"),
    AugmentInfo("golden_egg", "황금 알", DeckTier.A, AugmentGrade.PRISMATIC, "4.14", "경제", "11턴 후 부화하는 황금 알 획득 (승리 시 턴 1 추가 감소)", "4-2 시점 체력 65+ 연승 중일 때 선택하면 1등 포텐셜 최상"),
    AugmentInfo("final_reserves", "최후의 저항", DeckTier.A, AugmentGrade.PRISMATIC, "4.18", "전투", "탈락 위기 1회 생존 + 체력/스탯 영구 대폭 상승", "체력 낮은 상태에서 순방 및 역전 우승 노릴 때 강력"),
    AugmentInfo("march_of_progress", "진보의 행진", DeckTier.B, AugmentGrade.PRISMATIC, "4.32", "리롤", "레벨업 구매 불가 대신 매 라운드 무료 경험치 지속 획득", "3코 3성 리롤 덱에서 골드를 전부 리롤에 투자할 때 유용"),

    // 골드 (Gold)
    AugmentInfo("starry_night", "별이 빛나는 밤", DeckTier.S, AugmentGrade.GOLD, "3.85", "리롤", "상점에 1·2코스트 기물이 2성으로 등장할 확률 대폭 증가", "무법자 키아나·비치팝 애쉬·베인 리롤 덱의 최고 효자 증강"),
    AugmentInfo("heroic_grab_bag", "영웅 꾸러미", DeckTier.S, AugmentGrade.GOLD, "3.89", "리롤", "하급 챔피언 복제기 2개 + 골드 획득", "2~3코 캐리 3성작 타이밍을 1스테이지 앞당겨 연승 굳히기"),
    AugmentInfo("vampiric_vitality", "흡혈의 활력", DeckTier.S, AugmentGrade.GOLD, "3.91", "전투", "적에게 입힌 피해의 일부만큼 전략가 체력 회복 + 아군 흡혈", "근접 캐리(키아나·이블린) 덱에서 생존력과 순방률 동시 상승"),
    AugmentInfo("celestial_blessing_2", "천상의 축복 II", DeckTier.S, AugmentGrade.GOLD, "3.94", "전투", "아군 모든 피해 흡혈 증가 + 초과 회복량 보호막 전환", "흡혈 템을 아끼고 딜템 3신기 올릴 수 있는 만능 전투 증강"),
    AugmentInfo("jeweled_lotus_2", "보석 연꽃 II", DeckTier.S, AugmentGrade.GOLD, "3.96", "전투", "아군 스킬 치명타 적용 + 치명타 확률 증가", "AP·AD 가리지 않고 팀 전체 화력 대폭 상승"),
    AugmentInfo("pumping_up_2", "펌핑 업 II", DeckTier.A, AugmentGrade.GOLD, "4.05", "전투", "즉시 공속 증가 + 매 라운드마다 추가 공속 영구 누적", "애쉬·베인·제리 같은 구인수 공속 캐리 덱에 찰떡궁합"),
    AugmentInfo("united_resistance", "단결된 의지", DeckTier.A, AugmentGrade.GOLD, "4.08", "전투", "활성화된 시너지 수마다 아군 공격력·주문력·방마저 증가", "재즈/밸류처럼 시너지를 많이 켜는 덱일수록 효율 극대화"),
    AugmentInfo("mana_flow", "마나 순환", DeckTier.A, AugmentGrade.GOLD, "4.10", "전투", "후열 배치 아군 매 초 추가 마나 회복", "아리·오로라·직스·룰루 주문술사 덱에서 스킬 회전 가속"),
    AugmentInfo("pandoras_items_2", "판도라의 아이템 II", DeckTier.A, AugmentGrade.GOLD, "4.13", "아이템", "완성 아이템 1개 + 매 라운드 대기석 아이템 변환", "재료 아이템이 심하게 꼬였을 때 완벽한 구제 수단"),
    AugmentInfo("rich_get_richer", "부익부", DeckTier.A, AugmentGrade.GOLD, "4.15", "경제", "즉시 골드 획득 + 최대 이자 한도 7골드로 증가", "2-1에 집어 70골드 이자로 패스트 8·9 안정 진입"),
    AugmentInfo("patient_study", "인내심 학습", DeckTier.A, AugmentGrade.GOLD, "4.16", "경제", "전투 승리 시 +2 XP, 패배 시 +3 XP 획득", "초반 연패 빌드업하면서 레벨업 골드 크게 절약"),
    AugmentInfo("big_grab_bag", "큰 손", DeckTier.A, AugmentGrade.GOLD, "4.19", "아이템", "무작위 조합 아이템 3개 + 골드 + 재조합기 획득", "아이템 개수가 부족한 라운드에 바로 파워 스파이크"),
    AugmentInfo("second_wind", "재생의 바람", DeckTier.B, AugmentGrade.GOLD, "4.29", "전투", "전투 시작 10초 후 아군 전체가 잃은 체력의 40% 회복", "탱커 비중이 높은 전쟁기계/선봉대 조합에서 효율적"),

    // 실버 (Silver)
    AugmentInfo("pandoras_bench", "판도라의 대기석", DeckTier.S, AugmentGrade.SILVER, "3.92", "리롤", "매 라운드 대기석 오른쪽 3칸 기물이 같은 코스트로 무작위 변환", "3코·4코 3성작 및 핵심 5코 찾기에 실버 최강 효율"),
    AugmentInfo("pandoras_items_1", "판도라의 아이템 I", DeckTier.S, AugmentGrade.SILVER, "3.95", "아이템", "조합 아이템 1개 + 매 라운드 대기석 아이템 변환", "실버 등급에서 3신기 완성 보장하는 S티어 픽"),
    AugmentInfo("item_grab_bag_1", "아이템 꾸러미 I", DeckTier.S, AugmentGrade.SILVER, "3.98", "아이템", "무작위 완성 아이템 1개 + 재조합기 획득", "초반 템포 연승 잡기에 가장 무난하고 강력한 실버 증강"),
    AugmentInfo("tiny_titans", "작은 거인", DeckTier.A, AugmentGrade.SILVER, "4.07", "경제", "전략가 체력 +30 회복 및 최대 체력 증가 + 이동 속도 증가", "연패 코인 타거나 후반 한 턴 더 버텨 순방 굳히기 최고"),
    AugmentInfo("featherweights", "깃털처럼 가볍게", DeckTier.A, AugmentGrade.SILVER, "4.11", "전투", "1·2코스트 아군 공격 속도 및 이동 속도 대폭 증가", "키아나·애쉬·직스·베인 등 1~2코 리롤 덱 전용 꿀증강"),
    AugmentInfo("silver_ticket", "은빛 티켓", DeckTier.A, AugmentGrade.SILVER, "4.14", "리롤", "상점 4회 새로고침마다 1회 무료 새로고침 획득", "리롤 덱에서 골드 절약 효과가 매우 큼"),
    AugmentInfo("ascension", "초월", DeckTier.B, AugmentGrade.SILVER, "4.28", "전투", "전투 시작 15초 후 아군 피해량 45% 증가", "전열이 단단한 전쟁기계·선봉대 조합에서 후반 역전용")
  )

  val levelOddsTable: List<LevelOdds> = listOf(
    LevelOdds(2, "2 XP", listOf(100, 0, 0, 0, 0), "초반 빌드업"),
    LevelOdds(3, "6 XP", listOf(75, 25, 0, 0, 0), "1코 리롤 구간"),
    LevelOdds(4, "10 XP", listOf(55, 30, 15, 0, 0), "2-1 4렙 (연승)"),
    LevelOdds(5, "20 XP", listOf(45, 33, 20, 2, 0), "2-5 5렙 / 1코 리롤"),
    LevelOdds(6, "36 XP", listOf(30, 40, 25, 5, 0), "3-2 6렙 / 2코 리롤"),
    LevelOdds(7, "48 XP", listOf(19, 30, 40, 10, 1), "3-5~4-1 / 3코 리롤"),
    LevelOdds(8, "76 XP", listOf(17, 24, 32, 24, 3), "4-2 8렙 (4코 핵심)"),
    LevelOdds(9, "84 XP", listOf(15, 18, 25, 30, 12), "5-1~5-2 9렙 (밸류)"),
    LevelOdds(10, "MAX", listOf(5, 10, 20, 40, 25), "5코 3성 / 최종 완성")
  )

  fun findComponent(id: String): ItemComponent? = componentMap[id]

  fun findCompletedItem(id: String): CompletedItem? = itemMap[id]

  fun findChampion(id: String): ChampionInfo? = champions[id]

  fun unlockableChampionsInDeck(deck: TftDeck): List<ChampionInfo> {
    val ids = (deck.finalUnits + deck.levelLineups.values.flatten())
      .map { it.championId }
      .distinct()
    return ids.mapNotNull { champions[it] }.filter { it.isUnlockable }
  }

  fun findCompletedItems(comp1Id: String?, comp2Id: String?): List<CompletedItem> {
    if (comp1Id == null && comp2Id == null) return completedItems
    if (comp1Id != null && comp2Id != null) {
      return completedItems.filter {
        (it.comp1Id == comp1Id && it.comp2Id == comp2Id) ||
          (it.comp1Id == comp2Id && it.comp2Id == comp1Id)
      }
    }
    val single = comp1Id ?: comp2Id
    return completedItems.filter { it.comp1Id == single || it.comp2Id == single }
  }

  @Volatile
  private var remoteChampionsOverride: Map<String, ChampionInfo> = emptyMap()

  val champions: Map<String, ChampionInfo>
    get() = if (remoteChampionsOverride.isEmpty()) builtInChampions else builtInChampions + remoteChampionsOverride

  @Volatile
  private var remoteDecksOverride: List<TftDeck> = emptyList()

  val decks: List<TftDeck>
    get() = if (remoteDecksOverride.isNotEmpty()) remoteDecksOverride else builtInDecks

  private const val REMOTE_META_CACHE_FILE = "meta_decks_cache.json"

  fun clearRemoteOverrides() {
    remoteDecksOverride = emptyList()
    remoteChampionsOverride = emptyMap()
  }

  /**
   * '아이디/저장소명' 단축 입력도 자동으로 GitHub Raw JSON URL로 변환.
   */
  fun normalizeRemoteMetaUrl(input: String): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return ""
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    val cleaned = trimmed.removePrefix("github.com/").trim('/')
    if (cleaned.count { it == '/' } == 1) {
      return "https://raw.githubusercontent.com/$cleaned/main/meta/meta_decks.json"
    }
    return trimmed
  }

  fun loadCachedRemoteMeta(context: Context) {
    try {
      val file = File(context.filesDir, REMOTE_META_CACHE_FILE)
      if (!file.exists()) return
      val raw = file.readText()
      applyRemoteMetaBundle(raw)
    } catch (_: Exception) {
    }
  }

  fun applyRemoteMetaBundle(rawJson: String): List<TftDeck> {
    val bundle = json.decodeFromString(RemoteMetaBundle.serializer(), rawJson)
    if (bundle.champions.isNotEmpty()) {
      val mappedChamps = bundle.champions.associate { dto ->
        val fallback = builtInChampions[dto.id]
        dto.id to ChampionInfo(
          id = dto.id,
          name = dto.name.ifBlank { fallback?.name ?: dto.id },
          cost = dto.cost.coerceIn(1, 7),
          portraitUrl = dto.portraitUrl.ifBlank { fallback?.portraitUrl ?: champImg(dto.id) },
          traits = dto.traits.ifEmpty { fallback?.traits ?: emptyList() },
          role = dto.role.ifBlank { fallback?.role ?: "핵심 기물" },
          recommendedItemIds = dto.recommendedItemIds.ifEmpty { fallback?.recommendedItemIds ?: emptyList() },
          itemSynergyTip = dto.itemSynergyTip.ifBlank { fallback?.itemSynergyTip ?: "상위 티어 통계 기반 추천 아이템입니다." },
          unlockCondition = dto.unlockCondition ?: fallback?.unlockCondition
        )
      }
      remoteChampionsOverride = mappedChamps
    }
    val parsedDecks = parseRemoteMetaDecks(rawJson)
    if (parsedDecks.isNotEmpty()) {
      remoteDecksOverride = parsedDecks
    }
    return parsedDecks
  }

  fun parseRemoteMetaDecks(rawJson: String): List<TftDeck> {
    val bundle = json.decodeFromString(RemoteMetaBundle.serializer(), rawJson)
    return bundle.decks.mapNotNull { dto ->
      if (dto.name.isBlank() || dto.finalUnits.isEmpty()) return@mapNotNull null
      val tier = when (dto.tier.uppercase()) {
        "S" -> DeckTier.S
        "A" -> DeckTier.A
        else -> DeckTier.B
      }
      val finalList = dto.finalUnits.map {
        DeckUnit(it.championId, it.row, it.col, it.isCarry, it.targetStars, it.itemIds)
      }
      val levelMap = dto.levelLineups.mapNotNull { (k, list) ->
        val lv = k.toIntOrNull() ?: return@mapNotNull null
        lv to list.map { DeckUnit(it.championId, it.row, it.col, it.isCarry, it.targetStars, it.itemIds) }
      }.toMap()
      TftDeck(
        id = dto.id,
        name = dto.name,
        tier = tier,
        playstyle = dto.playstyle,
        difficulty = dto.difficulty,
        avgPlace = dto.avgPlace,
        teamCode = dto.teamCode,
        traits = dto.traits,
        finalUnits = finalList,
        levelLineups = if (levelMap.isNotEmpty()) levelMap else mapOf(8 to finalList),
        recommendedAugments = dto.recommendedAugments,
        guideTips = dto.guideTips
      )
    }
  }

  /**
   * 매일 밤 12시 자동 동기화 및 수동 업데이트에서 호출:
   * 1) Riot Data Dragon 최신 패치 버전 확인
   * 2) Riot CommunityDragon 최신 한국어 TFT 메타 요약 동기화
   * 3) 사용자가 지정한 외부 메타 JSON URL이 있으면 덱 리스트 다운로드 + 로컬 캐시 반영
   */
  suspend fun performFullMetaSync(
    context: Context,
    currentConfig: AutoSyncConfig,
    isAutoTrigger: Boolean
  ): AutoSyncConfig = withContext(Dispatchers.IO) {
    val nowLabel = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM/dd HH:mm"))
    val triggerTag = if (isAutoTrigger) "자정 자동" else "수동"
    var latestVersion = currentConfig.ddragonVersion
    var remoteCount = currentConfig.remoteDeckCount
    val statusParts = mutableListOf<String>()

    // 1. Riot Data Dragon 최신 패치 버전 확인
    try {
      val vConn = (URL("https://ddragon.leagueoflegends.com/api/versions.json").openConnection() as HttpURLConnection).apply {
        connectTimeout = 6000
        readTimeout = 8000
      }
      if (vConn.responseCode == HttpURLConnection.HTTP_OK) {
        val text = vConn.inputStream.bufferedReader().use { it.readText() }
        val arr = json.parseToJsonElement(text).jsonArray
        val firstVer = arr.firstOrNull()?.jsonPrimitive?.content
        if (!firstVer.isNullOrBlank()) {
          latestVersion = firstVer
          statusParts.add("패치 $latestVersion")
        }
      }
    } catch (_: Exception) {
    }

    // 2. CommunityDragon TFT 최신 아이템/세트 데이터 체크
    val cdragon = syncWithCommunityDragon()
    if (cdragon.itemCount > 0) {
      statusParts.add("CDragon 아이템 ${cdragon.itemCount}종")
    }

    // 3. 사용자 지정 원격 메타 JSON URL 동기화 (선택)
    val customUrl = normalizeRemoteMetaUrl(currentConfig.remoteMetaUrl)
    if (customUrl.startsWith("http://") || customUrl.startsWith("https://")) {
      try {
        val rConn = (URL(customUrl).openConnection() as HttpURLConnection).apply {
          connectTimeout = 8000
          readTimeout = 12000
        }
        if (rConn.responseCode == HttpURLConnection.HTTP_OK) {
          val raw = rConn.inputStream.bufferedReader().use { it.readText() }
          val parsed = applyRemoteMetaBundle(raw)
          if (parsed.isNotEmpty()) {
            File(context.filesDir, REMOTE_META_CACHE_FILE).writeText(raw)
            remoteCount = parsed.size
            statusParts.add("원격 메타 ${parsed.size}덱 반영")
          } else {
            statusParts.add("원격 JSON 덱 0개")
          }
        } else {
          statusParts.add("원격 HTTP ${rConn.responseCode}")
        }
      } catch (e: Exception) {
        statusParts.add("원격 실패(${e.javaClass.simpleName})")
      }
    }

    // 4. 오프라인 인게임 데이터 0B를 위해 모든 챔피언·아이템 아이콘을 영구 디스크 캐시에 미리 저장
    val cachedIcons = prefetchAllIcons(context)
    if (cachedIcons > 0) {
      statusParts.add("아이콘 ${cachedIcons}종 로컬 저장")
    }

    val summary = if (statusParts.isNotEmpty()) {
      "$nowLabel ($triggerTag) 완료 · ${statusParts.joinToString(" · ")}"
    } else {
      "$nowLabel ($triggerTag) 오프라인 · 내장 시즌 19 데이터 유지"
    }

    val todayIso = java.time.LocalDate.now().toString()
    currentConfig.copy(
      lastSyncLabel = summary,
      lastSyncedDate = if (statusParts.isNotEmpty()) todayIso else currentConfig.lastSyncedDate,
      ddragonVersion = latestVersion,
      remoteDeckCount = remoteCount
    )
  }

  /**
   * 업데이트 시점(Wi-Fi/수동 동기화)에 모든 챔피언 초상화와 아이템 아이콘을 영구 디스크 캐시에 미리 받아둠.
   * 이후 오버레이 실행 중에는 네트워크 0B로 즉시 표시됩니다.
   */
  suspend fun prefetchAllIcons(context: Context): Int = withContext(Dispatchers.IO) {
    val urls = (
      champions.values.map { it.portraitUrl } +
        components.map { it.iconUrl } +
        completedItems.map { it.iconUrl }
      ).distinct().filter { it.startsWith("http") }

    val loader = context.applicationContext.imageLoader
    var okCount = 0
    urls.chunked(8).forEach { batch ->
      coroutineScope {
        batch.map { url ->
          async {
            try {
              val req = ImageRequest.Builder(context.applicationContext)
                .data(url)
                .diskCachePolicy(CachePolicy.ENABLED)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .build()
              val res = loader.execute(req)
              if (res.drawable != null) 1 else 0
            } catch (_: Exception) {
              0
            }
          }
        }.awaitAll().sum().let { okCount += it }
      }
    }
    okCount
  }

  suspend fun syncWithCommunityDragon(): CDragonSyncInfo = withContext(Dispatchers.IO) {
    try {
      val url = URL("https://raw.communitydragon.org/latest/cdragon/tft/ko_kr.json")
      val conn = (url.openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000
        readTimeout = 15000
        requestMethod = "GET"
      }
      if (conn.responseCode != HttpURLConnection.HTTP_OK) {
        return@withContext CDragonSyncInfo(
          isSyncing = false,
          lastSyncedLabel = "동기화 실패 (HTTP ${conn.responseCode}) - 기본 데이터 사용"
        )
      }
      val body = conn.inputStream.bufferedReader().use { it.readText() }
      val root = json.parseToJsonElement(body).jsonObject
      val itemsCount = root["items"]?.jsonArray?.size ?: 0
      val setsObj = root["sets"]?.jsonObject
      val latestSetKey = setsObj?.keys?.mapNotNull { it.toIntOrNull() }?.maxOrNull()?.toString()
      val champCount = if (latestSetKey != null) {
        setsObj[latestSetKey]?.jsonObject?.get("champions")?.jsonArray?.size ?: 0
      } else {
        0
      }
      CDragonSyncInfo(
        isSyncing = false,
        lastSyncedLabel = "CDragon 최신 데이터 동기화 완료 (아이템 ${itemsCount}종)",
        championCount = champCount,
        itemCount = itemsCount
      )
    } catch (e: Exception) {
      CDragonSyncInfo(
        isSyncing = false,
        lastSyncedLabel = "오프라인 모드 (${e.javaClass.simpleName}) - 시즌 19 내장 데이터 사용"
      )
    }
  }
}
