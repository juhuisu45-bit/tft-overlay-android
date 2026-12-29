#!/usr/bin/env python3
"""
LoLCHESS.GG Live Meta + (선택) Riot Official TFT API -> Android Overlay meta_decks.json 자동 생성기.
외부 패키지 설치 없이 Python 3 표준 라이브러리만으로 동작합니다.

사용법:
  python meta-pipeline/generate_meta.py --source auto --existing meta/meta_decks.json --output meta/meta_decks.json
  RIOT_API_KEY="RGAPI-..." python meta-pipeline/generate_meta.py --source riot --output meta/meta_decks.json
  python meta-pipeline/generate_meta.py --sample --output meta/meta_decks.json
"""

import argparse
import collections
import datetime
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

DDRAGON_VERSIONS_URL = "https://ddragon.leagueoflegends.com/api/versions.json"
CDRAGON_TFT_KO_URL = "https://raw.communitydragon.org/latest/cdragon/tft/ko_kr.json"
LOLCHESS_META_URL = "https://lolchess.gg/meta"
LOLCHESS_DECKS_URL = "https://lolchess.gg/decks"

KST = datetime.timezone(datetime.timedelta(hours=9))

# Riot API TFT Item apiName -> Android 앱 내부 CompletedItem.id 매핑
RIOT_ITEM_TO_APP_ID = {
    "TFT_Item_Deathblade": "db",
    "TFT_Item_MadredsBloodrazor": "gs",
    "TFT_Item_HextechGunblade": "gb",
    "TFT_Item_SpearOfShojin": "shojin",
    "TFT_Item_GuardianAngel": "eon",
    "TFT_Item_Bloodthirster": "bt",
    "TFT_Item_SteraksGage": "sterak",
    "TFT_Item_InfinityEdge": "ie",
    "TFT_Item_RapidFireCannon": "rfc",
    "TFT_Item_GuinsoosRageblade": "guinsoo",
    "TFT_Item_StatikkShiv": "shiv",
    "TFT_Item_TitansResolve": "titan",
    "TFT_Item_RunaansHurricane": "kraken",
    "TFT_Item_Leviathan": "nashor",
    "TFT_Item_LastWhisper": "lw",
    "TFT_Item_RabadonsDeathcap": "rabadon",
    "TFT_Item_ArchangelsStaff": "archangel",
    "TFT_Item_Crownguard": "crownguard",
    "TFT_Item_IonicSpark": "spark",
    "TFT_Item_Morellonomicon": "morello",
    "TFT_Item_JeweledGauntlet": "jg",
    "TFT_Item_BlueBuff": "blue",
    "TFT_Item_FrozenHeart": "vow",
    "TFT_Item_AdaptiveHelm": "adaptive",
    "TFT_Item_Redemption": "redemption",
    "TFT_Item_UnstableConcoction": "hoj",
    "TFT_Item_BrambleVest": "bramble",
    "TFT_Item_GargoyleStoneplate": "gargoyle",
    "TFT_Item_RedBuff": "sunfire",
    "TFT_Item_NightHarvester": "steadfast",
    "TFT_Item_DragonsClaw": "dclaw",
    "TFT_Item_SpectralGauntlet": "evenshroud",
    "TFT_Item_Quicksilver": "qss",
    "TFT_Item_WarmogsArmor": "warmog",
    "TFT_Item_PowerGauntlet": "guardbreaker",
    "TFT_Item_ThiefsGloves": "tg",
}

# LoLCHESS itemRefs key / ingameKey -> Android 앱 내부 CompletedItem.id 매핑 (36종 전체)
LOLCHESS_ITEM_TO_APP_ID = {
    "LordsEdge": "db",
    "Deathblade": "db",
    "DA_Deathblade": "db",
    "MadredsBloodrazor": "gs",
    "GiantSlayer": "gs",
    "DA_MadredsBloodrazor": "gs",
    "HextechGunblade": "gb",
    "DA_HextechGunblade": "gb",
    "SpearofShojin": "shojin",
    "SpearOfShojin": "shojin",
    "DA_SpearOfShojin": "shojin",
    "GuardianAngel": "eon",
    "EdgeOfNight": "eon",
    "DA_EdgeOfNight": "eon",
    "Bloodthirster": "bt",
    "DA_Bloodthirster": "bt",
    "SteraksGage": "sterak",
    "DA_SteraksGage": "sterak",
    "InfinityEdge": "ie",
    "DA_InfinityEdge": "ie",
    "RedBuffItem": "rfc",
    "RapidFireCannon": "rfc",
    "DA_RedBuff": "rfc",
    "GuinsoosRageblade": "guinsoo",
    "DA_GuinsoosRageblade": "guinsoo",
    "VoidStaff": "shiv",
    "StatikkShiv": "shiv",
    "DA_VoidStaff": "shiv",
    "TitansResolve": "titan",
    "DA_TitansResolve": "titan",
    "RunaansHurricane": "kraken",
    "KrakensFury": "kraken",
    "DA_KrakensFury": "kraken",
    "NashorsTooth": "nashor",
    "Leviathan": "nashor",
    "DA_NashorsTooth": "nashor",
    "LastWhisper": "lw",
    "DA_LastWhisper": "lw",
    "RabadonsDeathcap": "rabadon",
    "DA_RabadonsDeathcap": "rabadon",
    "LudensEcho": "archangel",
    "ArchangelsStaff": "archangel",
    "DA_ArchangelsStaff": "archangel",
    "Crownguard": "crownguard",
    "DA_Crownguard": "crownguard",
    "IonicSpark": "spark",
    "DA_IonicSpark": "spark",
    "Morellonomicon": "morello",
    "DA_Morellonomicon": "morello",
    "ArcaneGauntlet": "jg",
    "JeweledGauntlet": "jg",
    "DA_JeweledGauntlet": "jg",
    "BlueSentinel": "blue",
    "BlueBuff": "blue",
    "DA_BlueBuff": "blue",
    "Fimbulwinter": "vow",
    "ProtectorsVow": "vow",
    "DA_ProtectorsVow": "vow",
    "AdaptiveHelm": "adaptive",
    "DA_AdaptiveHelm": "adaptive",
    "Redemption": "redemption",
    "SpiritVisage": "redemption",
    "DA_SpiritVisage": "redemption",
    "HandofJustice": "hoj",
    "HandOfJustice": "hoj",
    "UnstableConcoction": "hoj",
    "DA_HandOfJustice": "hoj",
    "BrambleVest": "bramble",
    "DA_BrambleVest": "bramble",
    "IronWill": "gargoyle",
    "GargoyleStoneplate": "gargoyle",
    "DA_GargoyleStoneplate": "gargoyle",
    "SunfireCape": "sunfire",
    "RedBuff": "sunfire",
    "DA_SunfireCape": "sunfire",
    "SteadfastHeart": "steadfast",
    "NightHarvester": "steadfast",
    "DA_SteadfastHeart": "steadfast",
    "DragonsClaw": "dclaw",
    "DA_DragonsClaw": "dclaw",
    "Evenshroud": "evenshroud",
    "SpectralGauntlet": "evenshroud",
    "DA_Evenshroud": "evenshroud",
    "Quicksilver": "qss",
    "DA_Quicksilver": "qss",
    "WarmogsArmor": "warmog",
    "DA_WarmogsArmor": "warmog",
    "Guardbreaker": "guardbreaker",
    "PowerGauntlet": "guardbreaker",
    "StrikersFlail": "guardbreaker",
    "DA_StrikersFlail": "guardbreaker",
    "ThiefsGloves": "tg",
    "DA_ThiefsGloves": "tg",
}

LOLCHESS_CHAMP_TO_APP_ID = {
    "KaiSa": "Kaisa",
    "Wukong": "MonkeyKing",
    "RenataGlasc": "Renata",
    "NunuWillump": "Nunu",
    "Oceansong19Bongos": "Bongos",
    "Oceansong19Ukelele": "Ukulele",
}

SKIP_BOARD_UNITS = {
    "InfernalIdol",
    "Oceansong19Bongos",
    "Oceansong19Ukelele",
    "Oceansong19Maracas",
    "Oceansong19Panflute",
    "Oceansong19Rainstick",
    "Oceansong19Steeldrums",
    "RakanClone",
    "Bongos",
    "Ukulele",
}

EMBLEM_ITEM_TO_TRAIT_KEY = {
    "HeartsteelEmblem": "Heartsteel",
    "PentakillEmblem": "Pentakill",
    "BeachPopEmblem": "BeachPop",
    "IonicSparkEmblem": "IonicSpark",
}

TANK_ITEM_IDS = {
    "warmog", "gargoyle", "sunfire", "evenshroud", "vow",
    "bramble", "dclaw", "redemption", "steadfast", "spark", "crownguard"
}


def now_kst_iso() -> str:
    return datetime.datetime.now(KST).strftime("%Y-%m-%dT%H:%M:%S+09:00")


def http_get_text(url: str, headers: dict | None = None, retries: int = 3) -> str:
    req_headers = {
        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) TFTOverlayMetaPipeline/2.0",
        "Accept-Language": "ko-KR,ko;q=0.9,en;q=0.8",
    }
    if headers:
        req_headers.update(headers)
    for attempt in range(retries):
        req = urllib.request.Request(url, headers=req_headers)
        try:
            with urllib.request.urlopen(req, timeout=25) as resp:
                return resp.read().decode("utf-8")
        except urllib.error.HTTPError as e:
            if e.code == 429:
                retry_after = int(e.headers.get("Retry-After", "5"))
                print(f"[RateLimit] 429 on {url} -> waiting {retry_after}s...", flush=True)
                time.sleep(retry_after + 1)
                continue
            if e.code >= 500 and attempt < retries - 1:
                time.sleep(2)
                continue
            raise
        except Exception:
            if attempt < retries - 1:
                time.sleep(2)
                continue
            raise
    raise RuntimeError(f"Failed to fetch {url}")


def http_get_json(url: str, headers: dict | None = None, retries: int = 3) -> dict | list:
    return json.loads(http_get_text(url, headers=headers, retries=retries))


def extract_next_data(html: str) -> dict:
    match = re.search(
        r'<script\s+id="__NEXT_DATA__"\s+type="application/json">(.*?)</script>',
        html,
        flags=re.DOTALL,
    )
    if not match:
        raise RuntimeError("Could not find __NEXT_DATA__ script block")
    return json.loads(match.group(1))


def find_query_data(next_data: dict, query_name: str) -> dict | None:
    queries = (
        next_data.get("props", {})
        .get("pageProps", {})
        .get("dehydratedState", {})
        .get("queries", [])
    )
    for q in queries:
        qk = q.get("queryKey") or []
        if qk and qk[0] == query_name:
            return q.get("state", {}).get("data")
    return None


def norm_champ_id(key: str) -> str:
    return LOLCHESS_CHAMP_TO_APP_ID.get(key, key)


def map_item_ids(raw_items: list[str] | None) -> list[str]:
    out = []
    for it in raw_items or []:
        mapped = LOLCHESS_ITEM_TO_APP_ID.get(it)
        if mapped:
            out.append(mapped)
    return out


def compute_active_traits(
    unit_champ_ids: list[str],
    champ_by_id: dict[str, dict],
    trait_by_name: dict[str, dict],
    trait_by_key: dict[str, dict] | None = None,
    emblem_trait_keys: list[str] | None = None,
) -> list[str]:
    counts: collections.Counter[str] = collections.Counter()
    for cid in dict.fromkeys(unit_champ_ids):
        ch = champ_by_id.get(cid)
        if not ch:
            continue
        for tr_name in ch.get("traits", []):
            counts[tr_name] += 1
    if trait_by_key and emblem_trait_keys:
        for tk in emblem_trait_keys:
            if tk in trait_by_key:
                counts[trait_by_key[tk]["name"]] += 1

    style_rank = {"chromatic": 4, "gold": 3, "silver": 2, "bronze": 1}
    scored = []
    for tr_name, cnt in counts.items():
        tr_meta = trait_by_name.get(tr_name)
        best_rank = 0
        if tr_meta:
            for st in tr_meta.get("styles", []):
                if cnt >= int(st.get("min", 99)):
                    best_rank = max(best_rank, style_rank.get(st.get("style", ""), 1))
        else:
            best_rank = 1 if cnt >= 2 else 0
        if best_rank > 0:
            scored.append((best_rank, cnt, tr_name))

    scored.sort(key=lambda x: (-x[0], -x[1], x[2]))
    return [name for _, _, name in scored[:4]]


def normalize_deck_name_for_match(name: str) -> str:
    cleaned = re.sub(r"^\[영웅\]\s*", "", name.strip())
    cleaned = cleaned.replace("[", "").replace("]", "")
    return re.sub(r"\s+", " ", cleaned).strip()


def format_lolchess_deck_name(raw_name: str, raw_tier: str) -> tuple[str, str]:
    name = raw_name.strip()
    tier = (raw_tier or "").strip().upper()
    if not tier:
        # LoLCHESS 영웅 증강 덱은 tier가 비어 있음 -> B티어 + [영웅] 접두 정규화
        tier = "B"
        if name.startswith("[") and not name.startswith("[영웅]") and not name.startswith("[상징]"):
            name = "[영웅] " + name.replace("[", "").replace("]", "")
        elif not name.startswith("[영웅]"):
            name = "[영웅] " + name
    if tier not in {"S", "A", "B", "C"}:
        tier = "B"
    return name, tier


def _dedup_and_spread_coords(units: list[dict]) -> list[dict]:
    """동일 (championId, row, col) 중복을 제거하고, 서로 다른 기물이 같은 칸에 겹치면 가장 가까운 빈 인접 칸으로 이동."""
    seen_exact: set[tuple[str, int, int]] = set()
    occupied: set[tuple[int, int]] = set()
    result: list[dict] = []
    for raw in units:
        u = dict(raw)
        r = max(0, min(3, int(u.get("row", 0))))
        c = max(0, min(6, int(u.get("col", 0))))
        cid = str(u.get("championId", ""))
        if (cid, r, c) in seen_exact:
            continue
        seen_exact.add((cid, r, c))
        if (r, c) not in occupied:
            u["row"], u["col"] = r, c
            occupied.add((r, c))
            result.append(u)
            continue
        placed = False
        for tr in sorted(range(4), key=lambda x: abs(x - r)):
            for tc in sorted(range(7), key=lambda x: abs(x - c)):
                if (tr, tc) not in occupied:
                    u["row"], u["col"] = tr, tc
                    occupied.add((tr, tc))
                    result.append(u)
                    placed = True
                    break
            if placed:
                break
        if not placed:
            u["row"], u["col"] = r, c
            result.append(u)
    return result


def sync_existing_level_lineups(
    existing_lineups: dict[str, list[dict]],
    final_units: list[dict],
    champ_by_id: dict[str, dict],
) -> dict[str, list[dict]]:
    """기존 Lv.5~10 빌드업 구조를 유지하면서 Lv.8+ 및 신규 아이템/좌표를 최신 finalUnits에 맞춤."""
    final_by_champ = {u["championId"]: u for u in final_units}
    out: dict[str, list[dict]] = {}
    for lv_str in ("5", "6", "7", "8", "9", "10"):
        units = existing_lineups.get(lv_str)
        if not units:
            continue
        lv = int(lv_str)
        if lv == 8 and {u["championId"] for u in units} == set(final_by_champ.keys()):
            out[lv_str] = _dedup_and_spread_coords([dict(u) for u in final_units])
            continue
        synced = []
        for u in units:
            cid = u["championId"]
            fu = final_by_champ.get(cid)
            if fu:
                new_u = dict(u)
                if lv >= 8:
                    new_u["row"] = fu["row"]
                    new_u["col"] = fu["col"]
                    new_u["isCarry"] = fu["isCarry"]
                    new_u["targetStars"] = fu["targetStars"]
                    new_u["itemIds"] = list(fu["itemIds"])
                elif lv >= 7 and u.get("itemIds") and fu["itemIds"] and len(u.get("itemIds", [])) < len(fu["itemIds"]):
                    # Lv.7 이상에서 기존 아이템이 최종템의 부분집합일 때만 누락된 3번째 코어 아이템 보완 (Lv.5~6 빈 슬롯 중복 복사 방지)
                    if set(u.get("itemIds", [])).issubset(set(fu["itemIds"])):
                        new_u["itemIds"] = list(fu["itemIds"][:3])
                synced.append(new_u)
            else:
                synced.append(dict(u))
        out[lv_str] = _dedup_and_spread_coords(synced)

    if len(out) == 6:
        return out
    return build_level_lineups_from_final(final_units, champ_by_id)


def build_level_lineups_from_final(
    final_units: list[dict],
    champ_by_id: dict[str, dict],
) -> dict[str, list[dict]]:
    """최종 조합에서 코스트·캐리 우선순위로 Lv.5 ~ Lv.10 단계별 배치 자동 생성."""
    ordered = sorted(
        final_units,
        key=lambda u: (
            0 if champ_by_id.get(u["championId"], {}).get("cost", 3) <= 2 else (
                1 if champ_by_id.get(u["championId"], {}).get("cost", 3) == 3 else (
                    2 if champ_by_id.get(u["championId"], {}).get("cost", 3) == 4 else 3
                )
            ),
            0 if u["isCarry"] else 1,
            champ_by_id.get(u["championId"], {}).get("cost", 3),
        ),
    )
    lineups: dict[str, list[dict]] = {}
    for lv in (5, 6, 7, 8, 9, 10):
        subset = ordered[: min(lv, len(ordered))]
        adjusted = []
        for u in subset:
            cost = champ_by_id.get(u["championId"], {}).get("cost", 3)
            stars = u["targetStars"]
            if lv <= 5 and cost >= 4:
                stars = 1
            elif lv <= 5 and stars >= 3:
                stars = 2
            adjusted.append({
                "championId": u["championId"],
                "row": u["row"],
                "col": u["col"],
                "isCarry": u["isCarry"],
                "targetStars": stars,
                "itemIds": u["itemIds"][:2] if lv <= 5 else u["itemIds"],
            })
        lineups[str(lv)] = adjusted
    return lineups


def match_live_stats(
    deck_name: str,
    final_units: list[dict],
    meta_decks_stats: list[dict],
    ingame_to_app_id: dict[str, str],
) -> dict | None:
    if not meta_decks_stats:
        return None
    is_hero = deck_name.startswith("[영웅]")
    is_emblem = deck_name.startswith("[상징]")
    deck_champs = {u["championId"] for u in final_units}
    carries = {u["championId"] for u in final_units if u.get("isCarry")}
    best = None
    best_score = (0.0, 0)
    for d in meta_decks_stats:
        stat_name = d.get("deckNameKo", "")
        stat_is_hero = stat_name.startswith("[영증]") or stat_name.startswith("[영웅]")
        stat_is_emblem = stat_name.startswith("[상징]")
        if is_hero != stat_is_hero or is_emblem != stat_is_emblem:
            continue
        raw_champs = d.get("deck", {}).get("champions", [])
        stat_champs = {
            ingame_to_app_id.get(c.get("key", ""), normalize_champ_key(c.get("key", "")))
            for c in raw_champs
            if c.get("key")
        }
        if not stat_champs:
            continue
        overlap = len(deck_champs & stat_champs)
        ratio = overlap / max(len(deck_champs), len(stat_champs))
        main_carry = ingame_to_app_id.get(
            d.get("deckChampionKey", ""),
            normalize_champ_key(d.get("deckChampionKey", "")),
        )
        if main_carry not in carries:
            continue
        if ratio >= 0.78 or (is_hero and ratio >= 0.65):
            score = (ratio, int(d.get("plays", 0)))
            if score > best_score:
                best_score = score
                best = d
    return best


def fetch_lolchess_bundle(
    unlock_map: dict[str, str],
    existing_bundle: dict | None = None,
) -> dict:
    print(f"[LoLCHESS] Fetching {LOLCHESS_META_URL} ...", flush=True)
    meta_next = extract_next_data(http_get_text(LOLCHESS_META_URL))
    print(f"[LoLCHESS] Fetching {LOLCHESS_DECKS_URL} ...", flush=True)
    decks_next = extract_next_data(http_get_text(LOLCHESS_DECKS_URL))

    guide_data = find_query_data(meta_next, "getGuideDecks") or {}
    guide_decks = guide_data.get("guideDecks") or []
    guides_list = guide_data.get("guides") or []
    if not guide_decks:
        raise RuntimeError("LoLCHESS getGuideDecks returned empty list")

    champ_refs = (find_query_data(meta_next, "championRefs") or {}).get("champions") or []
    trait_refs = (find_query_data(meta_next, "traitsRefs") or {}).get("traits") or []
    deck_list_data = find_query_data(decks_next, "deck-list") or {}
    meta_decks_stats = (deck_list_data.get("metaDeckList") or {}).get("metaDecks") or []
    augment_refs = (find_query_data(decks_next, "augmentRefs") or {}).get("augments") or []

    patch_revs = deck_list_data.get("patchRevisions") or (
        (find_query_data(meta_next, "getMetaDeckExalted") or {}).get("patchRevisions") or []
    )
    patch_ver = None
    if guides_list and guides_list[0].get("name"):
        m_patch = re.search(r"v?\d+\.\d+[a-zA-Z]?", guides_list[0]["name"])
        if m_patch:
            patch_ver = m_patch.group(0)
            if not patch_ver.startswith("v"):
                patch_ver = "v" + patch_ver
    if not patch_ver and patch_revs:
        pv = patch_revs[0].get("patchVersion", "19.2b")
        patch_ver = pv if str(pv).startswith("v") else f"v{pv}"
    patch_ver = patch_ver or "v19.2b"

    season_raw = guide_decks[0].get("season", "set19")
    season_num = re.sub(r"\D", "", season_raw) or "19"

    trait_by_key = {t["key"]: t for t in trait_refs if t.get("key")}
    trait_by_name = {t["name"]: t for t in trait_refs if t.get("name")}
    aug_by_key = {a["key"]: a["name"] for a in augment_refs if a.get("key") and a.get("name")}

    existing_champs_by_id = {
        c["id"]: c for c in (existing_bundle or {}).get("champions", [])
    }
    existing_decks_by_norm_name = {
        normalize_deck_name_for_match(d["name"]): d
        for d in (existing_bundle or {}).get("decks", [])
    }

    # 챔피언 도감 생성 (LoLCHESS championRefs + 기존 큐레이션 role/tip + unlock_conditions.json)
    champions_out: list[dict] = []
    champ_by_id: dict[str, dict] = {}
    ingame_to_app_id: dict[str, str] = {}

    include_extra_props = {"InfernalIdol", "Oceansong19Bongos", "Oceansong19Ukelele"}
    skip_champ_keys = {
        "Oceansong19Maracas",
        "Oceansong19Panflute",
        "Oceansong19Rainstick",
        "Oceansong19Steeldrums",
        "RakanClone",
        "SeraphineRisingStar",
        "SeraphineSuperstar",
    }

    for c in champ_refs:
        raw_key = c.get("key", "")
        if not raw_key or raw_key in skip_champ_keys:
            continue
        cost_val = c.get("cost")
        cost = int(cost_val[0] if isinstance(cost_val, list) and cost_val else (cost_val or 1))
        if cost <= 0 and raw_key not in include_extra_props:
            continue
        cost = max(1, min(7, cost))
        app_id = norm_champ_id(raw_key)
        if c.get("ingameKey"):
            ingame_to_app_id[c["ingameKey"]] = app_id

        prev_c = existing_champs_by_id.get(app_id, {})
        traits_ko = [
            trait_by_key[tk]["name"] if tk in trait_by_key else tk
            for tk in (c.get("traits") or [])
        ]
        rec_items = map_item_ids(c.get("recommendItems"))[:6] or prev_c.get("recommendedItemIds", [])
        role = prev_c.get("role")
        if not role:
            lc_role = c.get("role", "")
            if "Tank" in lc_role:
                role = f"{cost}코 메인 탱커"
            elif "AP" in lc_role:
                role = f"{cost}코 AP 캐리"
            elif "AD" in lc_role:
                role = f"{cost}코 AD 캐리"
            else:
                role = f"{cost}코 핵심 기물"

        unlock = unlock_map.get(app_id) or unlock_map.get(raw_key) or prev_c.get("unlockCondition")
        entry = {
            "id": app_id,
            "name": c.get("name") or prev_c.get("name") or app_id,
            "cost": cost,
            "portraitUrl": c.get("imageUrl") or prev_c.get("portraitUrl") or "",
            "traits": traits_ko or prev_c.get("traits", []),
            "role": role,
            "recommendedItemIds": rec_items,
            "itemSynergyTip": prev_c.get("itemSynergyTip")
            or f"{c.get('name') or app_id} ({cost}코스트) 핵심 추천 아이템 구성입니다. 상위 3개 아이템을 우선 제작하세요.",
            "unlockCondition": unlock,
        }
        champions_out.append(entry)
        champ_by_id[app_id] = entry

    # 덱 리스트 변환 (LoLCHESS guideDecks 실시간 순위·티어·배치·아이템 반영)
    # 1) 기존에 매칭된 덱 ID를 먼저 예약해, 새로 등장한 덱이 기존 덱 ID(예: s19-09)를 훔치지 못하도록 방지
    reserved_ids: set[str] = set()
    for g in guide_decks:
        n_tmp, _ = format_lolchess_deck_name(g.get("name", ""), g.get("tier", ""))
        pd_tmp = existing_decks_by_norm_name.get(normalize_deck_name_for_match(n_tmp), {})
        if pd_tmp.get("id"):
            reserved_ids.add(pd_tmp["id"])

    decks_out: list[dict] = []
    used_ids: set[str] = set()
    next_seq = 1
    for idx, g in enumerate(guide_decks, start=1):
        name, tier = format_lolchess_deck_name(g.get("name", ""), g.get("tier", ""))
        norm_name = normalize_deck_name_for_match(name)
        prev_d = existing_decks_by_norm_name.get(norm_name, {})

        deck_id = prev_d.get("id")
        if not deck_id or deck_id in used_ids:
            while True:
                cand = f"s{season_num}-{next_seq:02d}"
                next_seq += 1
                if cand not in used_ids and cand not in reserved_ids:
                    deck_id = cand
                    break
        used_ids.add(deck_id)

        final_units: list[dict] = []
        emblem_trait_keys: list[str] = []
        seen_coords: set[tuple[int, int]] = set()
        for slot in (g.get("data") or {}).get("slots") or []:
            raw_champ = slot.get("champion", "")
            if not raw_champ or raw_champ in SKIP_BOARD_UNITS:
                continue
            cid = norm_champ_id(raw_champ)
            if cid not in champ_by_id:
                continue
            slot_idx = int(slot.get("index", 0))
            row = max(0, min(3, slot_idx // 7))
            col = max(0, min(6, slot_idx % 7))
            if (row, col) in seen_coords:
                continue
            seen_coords.add((row, col))
            stars = int(slot.get("star") or 2)
            raw_items = slot.get("items") or []
            for it in raw_items:
                if it in EMBLEM_ITEM_TO_TRAIT_KEY:
                    emblem_trait_keys.append(EMBLEM_ITEM_TO_TRAIT_KEY[it])
            item_ids = map_item_ids(raw_items)[:3]
            is_carry = len(item_ids) >= 2 or stars >= 3
            final_units.append({
                "championId": cid,
                "row": row,
                "col": col,
                "isCarry": is_carry,
                "targetStars": stars,
                "itemIds": item_ids,
            })

        if not final_units:
            continue

        # 기존 덱의 isCarry 힌트 유지 (아이템 0~1개 탱커가 carry로 마킹된 경우 등)
        prev_carry_ids = {u["championId"] for u in prev_d.get("finalUnits", []) if u.get("isCarry")}
        for u in final_units:
            if u["championId"] in prev_carry_ids:
                u["isCarry"] = True
        if not any(u["isCarry"] for u in final_units):
            best_u = max(
                final_units,
                key=lambda u: (len(u["itemIds"]), u["targetStars"], champ_by_id.get(u["championId"], {}).get("cost", 1)),
            )
            best_u["isCarry"] = True

        traits = compute_active_traits(
            [u["championId"] for u in final_units],
            champ_by_id,
            trait_by_name,
            trait_by_key=trait_by_key,
            emblem_trait_keys=emblem_trait_keys,
        ) or prev_d.get("traits", [])

        raw_augs = (g.get("data") or {}).get("augments") or []
        rec_augs = [aug_by_key.get(ak, ak) for ak in raw_augs if ak]
        # 영웅 증강 덱이면 영웅 증강 이름을 맨 앞에 유지
        if name.startswith("[영웅] "):
            hero_aug_name = name.replace("[영웅] ", "", 1).strip()
            # 괄호/챔피언명 분리 없이 기존 첫 증강 또는 영웅명 유지
            if prev_d.get("recommendedAugments"):
                first_prev = prev_d["recommendedAugments"][0]
                if first_prev not in rec_augs:
                    rec_augs = [first_prev] + rec_augs[:3]
            elif hero_aug_name not in rec_augs:
                rec_augs = [hero_aug_name] + rec_augs[:3]
        if not rec_augs:
            rec_augs = prev_d.get("recommendedAugments", ["전투 증강", "아이템 증강", "골드/리롤 증강"])

        stat_match = match_live_stats(name, final_units, meta_decks_stats, ingame_to_app_id)
        if stat_match and stat_match.get("avgPlacement"):
            avg_place = f"{float(stat_match['avgPlacement']):.2f}"
        elif prev_d.get("avgPlace"):
            avg_place = prev_d["avgPlace"]
        else:
            avg_place = {"S": "3.85", "A": "4.05", "B": "4.25", "C": "4.45"}.get(tier, "4.20")

        playstyle = prev_d.get("playstyle")
        if not playstyle:
            reroll_lv = stat_match.get("rerollPeakLevel") if stat_match else None
            pace = stat_match.get("levelingPace") if stat_match else None
            has_1cost_3 = any(
                u["targetStars"] >= 3 and champ_by_id.get(u["championId"], {}).get("cost", 3) <= 1
                for u in final_units
            )
            has_2cost_3 = any(
                u["targetStars"] >= 3 and champ_by_id.get(u["championId"], {}).get("cost", 3) == 2
                for u in final_units
            )
            has_3cost_3 = any(
                u["targetStars"] >= 3 and champ_by_id.get(u["championId"], {}).get("cost", 3) == 3
                for u in final_units
            )
            if has_1cost_3 or reroll_lv == 5:
                playstyle = "5~6렙 리롤"
            elif has_2cost_3 or reroll_lv == 6:
                playstyle = "6렙 리롤"
            elif has_3cost_3 or reroll_lv == 7:
                playstyle = "7렙 리롤"
            elif pace == "fast9":
                playstyle = "패스트 9"
            else:
                playstyle = "패스트 8"

        if prev_d.get("levelLineups"):
            level_lineups = sync_existing_level_lineups(prev_d["levelLineups"], final_units, champ_by_id)
        else:
            level_lineups = build_level_lineups_from_final(final_units, champ_by_id)

        guide_tips = prev_d.get("guideTips")
        if not guide_tips:
            carries_ko = [
                champ_by_id[u["championId"]]["name"]
                for u in final_units
                if u["isCarry"] and u["championId"] in champ_by_id
            ][:2]
            carry_label = "·".join(carries_ko) if carries_ko else "메인 캐리"
            if stat_match:
                guide_tips = (
                    f"{playstyle} 운영 · 최근 {int(stat_match.get('plays', 0)):,}판 기준 "
                    f"Top4 {stat_match.get('topRate', 50):.1f}% · {carry_label} 핵심 아이템을 우선 제작하세요."
                )
            else:
                guide_tips = f"{playstyle} 운영 · {carry_label} 핵심 3신기를 우선 맞추고 시너지 배치를 유지하세요."

        decks_out.append({
            "id": deck_id,
            "name": name,
            "tier": tier,
            "playstyle": playstyle,
            "difficulty": prev_d.get("difficulty", "보통"),
            "avgPlace": avg_place,
            "teamCode": prev_d.get("teamCode") or f"01{deck_id.replace('-', '')}TFTSet{season_num}",
            "traits": traits,
            "finalUnits": final_units,
            "levelLineups": level_lineups,
            "recommendedAugments": rec_augs[:4],
            "guideTips": guide_tips,
        })

    print(
        f"[LoLCHESS] Loaded Set {season_num} ({patch_ver}): "
        f"{len(decks_out)} decks, {len(champions_out)} champions, live_stats={len(meta_decks_stats)}",
        flush=True,
    )
    return {
        "updatedAt": now_kst_iso(),
        "patch": patch_ver,
        "source": f"LoLCHESS.GG TFT Season {season_num} ({patch_ver}) Auto-Updated Meta",
        "champions": champions_out,
        "decks": decks_out,
    }


def normalize_champ_key(api_name: str) -> str:
    """TFT18_Ahri, DA_18_Xayah, TFT19_KSante 등 -> Ahri, Xayah, KSante"""
    cleaned = re.sub(r"^(TFT\d+_|DA_\d+_|DA_)", "", api_name, flags=re.IGNORECASE)
    cleaned = re.sub(r"\d+_(AP|AD)$", "", cleaned, flags=re.IGNORECASE)
    cleaned = re.sub(r"\d+$", "", cleaned)
    return cleaned or api_name


def cdragon_icon_to_url(icon_path: str | None) -> str | None:
    if not icon_path:
        return None
    low = icon_path.lower()
    if low.endswith(".tex") or low.endswith(".dds"):
        low = low.rsplit(".", 1)[0] + ".png"
    low = low.lstrip("/")
    return f"https://raw.communitydragon.org/latest/game/{low}"


def fetch_static_metadata(unlock_map: dict[str, str]) -> tuple[str, dict[str, dict], dict[str, str]]:
    versions = http_get_json(DDRAGON_VERSIONS_URL)
    latest_patch = versions[0] if isinstance(versions, list) and versions else "16.24.1"
    print(f"[Static] Data Dragon latest patch: {latest_patch}", flush=True)

    cdragon = http_get_json(CDRAGON_TFT_KO_URL)
    sets_obj = cdragon.get("sets", {})
    numeric_sets = [int(k) for k in sets_obj.keys() if str(k).isdigit()]
    latest_set = str(max(numeric_sets)) if numeric_sets else None

    champ_lookup: dict[str, dict] = {}
    trait_lookup: dict[str, str] = {}

    if latest_set and latest_set in sets_obj:
        s_data = sets_obj[latest_set]
        for tr in s_data.get("traits", []):
            if tr.get("apiName") and tr.get("name"):
                trait_lookup[tr["apiName"]] = tr["name"]
        for ch in s_data.get("champions", []):
            api_name = ch.get("apiName")
            if not api_name or not ch.get("traits"):
                continue
            key = normalize_champ_key(api_name)
            portrait = (
                cdragon_icon_to_url(ch.get("tileIcon"))
                or cdragon_icon_to_url(ch.get("squareIcon"))
                or f"https://ddragon.leagueoflegends.com/cdn/{latest_patch}/img/champion/{key}.png"
            )
            entry = {
                "id": key,
                "apiName": api_name,
                "name": ch.get("name") or key,
                "cost": int(ch.get("cost") or 1),
                "traits": list(ch.get("traits") or []),
                "portraitUrl": portrait,
                "unlockCondition": unlock_map.get(key) or unlock_map.get(ch.get("name", "")),
            }
            champ_lookup[api_name.lower()] = entry
            champ_lookup[key.lower()] = entry

    print(f"[Static] Loaded Set {latest_set}: {len(champ_lookup)//2} champions, {len(trait_lookup)} traits", flush=True)
    return latest_patch, champ_lookup, trait_lookup


def fetch_high_elo_matches(
    api_key: str,
    platform: str = "kr",
    regional: str = "asia",
    max_players: int = 18,
    matches_per_player: int = 5,
    max_matches: int = 45,
) -> list[dict]:
    headers = {"X-Riot-Token": api_key}
    entries = []

    for tier in ("challenger", "grandmaster", "master"):
        try:
            league = http_get_json(
                f"https://{platform}.api.riotgames.com/tft/league/v1/{tier}",
                headers=headers,
            )
            tier_entries = league.get("entries", [])
            if tier_entries:
                entries.extend(tier_entries)
                print(f"[RiotAPI] {tier}: {len(tier_entries)} players", flush=True)
            if len(entries) >= max_players:
                break
        except Exception as e:
            print(f"[RiotAPI] Skip {tier}: {e}", flush=True)
        time.sleep(0.15)

    entries.sort(key=lambda x: x.get("leaguePoints", 0), reverse=True)
    selected = entries[:max_players]

    puuids = []
    for p in selected:
        puuid = p.get("puuid")
        if not puuid and p.get("summonerId"):
            try:
                summ = http_get_json(
                    f"https://{platform}.api.riotgames.com/tft/summoner/v1/summoners/{p['summonerId']}",
                    headers=headers,
                )
                puuid = summ.get("puuid")
                time.sleep(0.12)
            except Exception:
                continue
        if puuid:
            puuids.append(puuid)

    match_ids: list[str] = []
    seen = set()
    for puuid in puuids:
        try:
            ids = http_get_json(
                f"https://{regional}.api.riotgames.com/tft/match/v1/matches/by-puuid/{puuid}/ids?count={matches_per_player}",
                headers=headers,
            )
            for mid in ids:
                if mid not in seen:
                    seen.add(mid)
                    match_ids.append(mid)
            time.sleep(0.12)
        except Exception as e:
            print(f"[RiotAPI] Match list error: {e}", flush=True)
        if len(match_ids) >= max_matches:
            break

    match_ids = match_ids[:max_matches]
    print(f"[RiotAPI] Fetching {len(match_ids)} recent high-elo matches...", flush=True)

    matches = []
    for idx, mid in enumerate(match_ids, start=1):
        try:
            m = http_get_json(
                f"https://{regional}.api.riotgames.com/tft/match/v1/matches/{mid}",
                headers=headers,
            )
            matches.append(m)
            if idx % 10 == 0:
                print(f"[RiotAPI] Downloaded {idx}/{len(match_ids)} matches", flush=True)
            time.sleep(0.15)
        except Exception as e:
            print(f"[RiotAPI] Failed match {mid}: {e}", flush=True)
    return matches


def build_hex_positions(units_meta: list[dict]) -> list[dict]:
    """전열(탱커/근딜)은 0행, 후열(원딜/AP)은 3행으로 충돌 없이 자동 배치."""
    frontline = []
    backline = []
    for u in units_meta:
        items = set(u["itemIds"])
        is_tank = bool(items & TANK_ITEM_IDS) or u["cost"] <= 2 and not u["isCarry"]
        if is_tank:
            frontline.append(u)
        else:
            backline.append(u)

    placed = []
    front_cols = [3, 2, 4, 1, 5, 0, 6]
    back_cols = [6, 0, 5, 1, 4, 2, 3]

    for idx, u in enumerate(frontline):
        row = 0 if idx < 7 else 1
        col = front_cols[idx % 7]
        placed.append({**u, "row": row, "col": col})

    for idx, u in enumerate(backline):
        row = 3 if idx < 7 else 2
        col = back_cols[idx % 7]
        placed.append({**u, "row": row, "col": col})

    return placed


def build_level_lineups(final_units: list[dict]) -> dict[str, list[dict]]:
    """최종 조합(8~10명)에서 코스트·캐리 우선순위로 Lv.5 ~ Lv.10 단계별 배치 자동 생성."""
    ordered = sorted(
        final_units,
        key=lambda u: (
            0 if u["cost"] <= 2 else (1 if u["cost"] == 3 else (2 if u["cost"] == 4 else 3)),
            0 if u["isCarry"] else 1,
        ),
    )
    lineups: dict[str, list[dict]] = {}
    for lv in (5, 6, 7, 8, 9, 10):
        subset = ordered[: min(lv, len(ordered))]
        adjusted = []
        for u in subset:
            stars = u["targetStars"]
            if lv <= 5 and u["cost"] >= 3:
                stars = 1
            elif lv <= 5 and stars >= 3:
                stars = 2
            adjusted.append({
                "championId": u["championId"],
                "row": u["row"],
                "col": u["col"],
                "isCarry": u["isCarry"],
                "targetStars": stars,
                "itemIds": u["itemIds"][:2] if lv <= 5 else u["itemIds"],
            })
        lineups[str(lv)] = adjusted
    return lineups


def aggregate_meta_decks(
    matches: list[dict],
    latest_patch: str,
    champ_lookup: dict[str, dict],
    trait_lookup: dict[str, str],
    unlock_map: dict[str, str],
    max_decks: int = 12,
) -> dict:
    clusters: dict[str, list[dict]] = collections.defaultdict(list)
    global_champ_items: dict[str, collections.Counter] = collections.defaultdict(collections.Counter)
    seen_champions: dict[str, dict] = {}

    for m in matches:
        info = m.get("info", {})
        for p in info.get("participants", []):
            placement = int(p.get("placement", 8))
            raw_units = p.get("units", [])
            if not raw_units:
                continue

            parsed_units = []
            for u in raw_units:
                char_id = u.get("character_id", "")
                key = normalize_champ_key(char_id)
                meta = champ_lookup.get(char_id.lower()) or champ_lookup.get(key.lower())
                champ_id = meta["id"] if meta else key
                cost = meta["cost"] if meta else max(1, min(5, int(u.get("rarity", 0)) + 1))
                name = meta["name"] if meta else key
                traits = meta["traits"] if meta else []
                portrait = (
                    meta["portraitUrl"]
                    if meta
                    else f"https://ddragon.leagueoflegends.com/cdn/{latest_patch}/img/champion/{champ_id}.png"
                )
                seen_champions[champ_id] = {
                    "id": champ_id,
                    "name": name,
                    "cost": cost,
                    "portraitUrl": portrait,
                    "traits": traits,
                    "unlockCondition": unlock_map.get(champ_id) or unlock_map.get(name),
                }

                item_ids = []
                for it_name in u.get("itemNames", []):
                    mapped = RIOT_ITEM_TO_APP_ID.get(it_name)
                    if mapped:
                        item_ids.append(mapped)
                        global_champ_items[champ_id][mapped] += 1

                parsed_units.append({
                    "championId": champ_id,
                    "cost": cost,
                    "stars": int(u.get("tier", 1)),
                    "itemIds": item_ids[:3],
                })

            if placement > 4:
                continue

            active_traits = [
                t for t in p.get("traits", []) if int(t.get("style", 0)) > 0
            ]
            active_traits.sort(key=lambda t: (t.get("style", 0), t.get("num_units", 0)), reverse=True)
            top_traits = [
                (trait_lookup.get(t["name"], t["name"].split("_")[-1]), int(t.get("num_units", 0)))
                for t in active_traits[:4]
            ]

            carry = max(
                parsed_units,
                key=lambda x: (len(x["itemIds"]), x["stars"], x["cost"]),
            )
            primary_trait = top_traits[0][0] if top_traits else "밸류"
            cluster_key = f"{primary_trait}::{carry['championId']}"
            clusters[cluster_key].append({
                "placement": placement,
                "units": parsed_units,
                "traits": top_traits,
                "level": int(p.get("level", 8)),
            })

    ranked = sorted(
        clusters.items(),
        key=lambda kv: (len(kv[1]), -sum(b["placement"] for b in kv[1]) / len(kv[1])),
        reverse=True,
    )

    decks_out = []
    for idx, (ckey, boards) in enumerate(ranked[:max_decks]):
        if len(boards) < 2 and len(ranked) > 5:
            continue
        primary_trait, carry_id = ckey.split("::", 1)
        avg_place = sum(b["placement"] for b in boards) / len(boards)
        avg_level = sum(b["level"] for b in boards) / len(boards)

        unit_freq = collections.Counter()
        unit_stars: dict[str, list[int]] = collections.defaultdict(list)
        unit_items: dict[str, collections.Counter] = collections.defaultdict(collections.Counter)
        trait_counts: dict[str, list[int]] = collections.defaultdict(list)

        for b in boards:
            for tr_name, tr_num in b["traits"]:
                trait_counts[tr_name].append(tr_num)
            for u in b["units"]:
                cid = u["championId"]
                unit_freq[cid] += 1
                unit_stars[cid].append(u["stars"])
                for it in u["itemIds"]:
                    unit_items[cid][it] += 1

        top_unit_ids = [cid for cid, _ in unit_freq.most_common(8)]
        if carry_id not in top_unit_ids:
            top_unit_ids = [carry_id] + top_unit_ids[:7]

        units_for_deck = []
        has_low_cost_3star = False
        for cid in top_unit_ids:
            ch = seen_champions[cid]
            avg_star = sum(unit_stars[cid]) / len(unit_stars[cid])
            target_stars = 3 if avg_star >= 2.55 else 2
            if ch["cost"] <= 3 and target_stars == 3:
                has_low_cost_3star = True
            top_items = [it for it, _ in unit_items[cid].most_common(3)]
            is_carry = cid == carry_id or len(top_items) >= 3
            units_for_deck.append({
                "championId": cid,
                "cost": ch["cost"],
                "isCarry": is_carry,
                "targetStars": target_stars,
                "itemIds": top_items if is_carry or len(top_items) >= 1 else [],
            })

        placed_final = build_hex_positions(units_for_deck)
        level_lineups = build_level_lineups(placed_final)

        carry_name = seen_champions[carry_id]["name"]
        playstyle = "6~7렙 리롤" if has_low_cost_3star else ("패스트 9" if avg_level >= 8.7 else "패스트 8")
        tier = "S" if avg_place <= 2.35 else ("A" if avg_place <= 3.10 else "B")

        deck_traits = [
            f"{tname} {round(sum(vals)/len(vals))}"
            for tname, vals in sorted(trait_counts.items(), key=lambda kv: len(kv[1]), reverse=True)[:4]
        ]

        decks_out.append({
            "id": f"auto-{idx+1}-{carry_id.lower()}",
            "name": f"{primary_trait} {carry_name} {'리롤' if has_low_cost_3star else '밸류'}",
            "tier": tier,
            "playstyle": playstyle,
            "difficulty": "보통",
            "avgPlace": f"{avg_place:.2f}",
            "teamCode": "",
            "traits": deck_traits,
            "finalUnits": [
                {
                    "championId": u["championId"],
                    "row": u["row"],
                    "col": u["col"],
                    "isCarry": u["isCarry"],
                    "targetStars": u["targetStars"],
                    "itemIds": u["itemIds"],
                }
                for u in placed_final
            ],
            "levelLineups": level_lineups,
            "recommendedAugments": ["전투 증강", "아이템 증강", "골드/리롤 증강"],
            "guideTips": f"KR 상위 티어 최근 {len(boards)}판 Top-4 집계 · 평균 {avg_place:.2f}위 · {carry_name} 핵심 아이템을 우선 제작하세요.",
        })

    champions_out = []
    for cid, ch in seen_champions.items():
        rec_items = [it for it, _ in global_champ_items[cid].most_common(6)]
        role = "메인 탱커" if rec_items and rec_items[0] in TANK_ITEM_IDS else "핵심 딜러/캐리"
        champions_out.append({
            "id": cid,
            "name": ch["name"],
            "cost": ch["cost"],
            "portraitUrl": ch["portraitUrl"],
            "traits": ch["traits"],
            "role": role,
            "recommendedItemIds": rec_items,
            "itemSynergyTip": f"KR 상위 티어 매치 통계 기반 {ch['name']} 최고 승률 아이템 조합입니다.",
            "unlockCondition": ch.get("unlockCondition"),
        })

    return {
        "updatedAt": now_kst_iso(),
        "patch": latest_patch,
        "source": "Riot Official TFT Match API (KR Challenger/GM)",
        "champions": champions_out,
        "decks": decks_out,
    }


def main():
    parser = argparse.ArgumentParser(description="TFT Overlay Meta JSON Auto-Updater")
    parser.add_argument("--source", choices=["auto", "lolchess", "riot"], default="auto", help="Meta data source")
    parser.add_argument("--output", default="meta/meta_decks.json", help="Output JSON path")
    parser.add_argument("--existing", default="", help="Existing meta JSON path to preserve curated tips/lineups")
    parser.add_argument("--platform", default="kr", help="Riot platform routing (default: kr)")
    parser.add_argument("--regional", default="asia", help="Riot regional routing (default: asia)")
    parser.add_argument("--max-matches", type=int, default=45, help="Max recent high-elo matches (Riot API mode)")
    parser.add_argument("--sample", action="store_true", help="Skip network fetch and refresh timestamp only")
    args = parser.parse_args()

    unlock_path = Path(__file__).parent / "unlock_conditions.json"
    unlock_map = json.loads(unlock_path.read_text(encoding="utf-8")) if unlock_path.exists() else {}

    out_path = Path(args.output)
    existing_path = Path(args.existing) if args.existing else out_path
    existing_bundle = None
    if existing_path.exists():
        existing_bundle = json.loads(existing_path.read_text(encoding="utf-8"))

    if args.sample:
        out_path.parent.mkdir(parents=True, exist_ok=True)
        if existing_bundle:
            existing_bundle["updatedAt"] = now_kst_iso()
            out_path.write_text(json.dumps(existing_bundle, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
            print(f"[Sample] Refreshed updatedAt in {out_path}", flush=True)
            return
        sample_payload = {
            "updatedAt": now_kst_iso(),
            "patch": "v19.2b",
            "source": "Sample",
            "champions": [],
            "decks": [],
        }
        out_path.write_text(json.dumps(sample_payload, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        print(f"[Sample] Wrote placeholder to {out_path}", flush=True)
        return

    bundle = None
    if args.source in ("auto", "lolchess"):
        try:
            bundle = fetch_lolchess_bundle(unlock_map=unlock_map, existing_bundle=existing_bundle)
        except Exception as e:
            print(f"[LoLCHESS] Fetch failed: {e}", flush=True)
            if args.source == "lolchess":
                sys.exit(1)

    if bundle is None:
        api_key = os.environ.get("RIOT_API_KEY", "").strip()
        if not api_key:
            print("[Error] Both LoLCHESS fetch failed and RIOT_API_KEY is not set.", file=sys.stderr)
            sys.exit(1)
        latest_patch, champ_lookup, trait_lookup = fetch_static_metadata(unlock_map)
        matches = fetch_high_elo_matches(
            api_key=api_key,
            platform=args.platform,
            regional=args.regional,
            max_matches=args.max_matches,
        )
        if not matches:
            print("[Error] No matches fetched from Riot API.", file=sys.stderr)
            sys.exit(1)
        bundle = aggregate_meta_decks(
            matches=matches,
            latest_patch=latest_patch,
            champ_lookup=champ_lookup,
            trait_lookup=trait_lookup,
            unlock_map=unlock_map,
        )

    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(bundle, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"[Done] Wrote {len(bundle['decks'])} meta decks & {len(bundle['champions'])} champions to {out_path}", flush=True)


if __name__ == "__main__":
    main()
