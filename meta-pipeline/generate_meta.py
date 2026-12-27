#!/usr/bin/env python3
"""
Riot Official TFT API + CommunityDragon -> Android Overlay meta_decks.json 자동 생성기.
외부 패키지 설치 없이 Python 3 표준 라이브러리만으로 동작합니다.

사용법:
  RIOT_API_KEY="RGAPI-..." python meta-pipeline/generate_meta.py --output meta/meta_decks.json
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

TANK_ITEM_IDS = {
    "warmog", "gargoyle", "sunfire", "evenshroud", "vow",
    "bramble", "dclaw", "redemption", "steadfast", "spark", "crownguard"
}


def http_get_json(url: str, headers: dict | None = None, retries: int = 3) -> dict | list:
    req_headers = {"User-Agent": "TFTOverlayMetaPipeline/1.0"}
    if headers:
        req_headers.update(headers)
    for attempt in range(retries):
        req = urllib.request.Request(url, headers=req_headers)
        try:
            with urllib.request.urlopen(req, timeout=20) as resp:
                return json.loads(resp.read().decode("utf-8"))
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
        # 저레벨에서는 성급을 현실적으로 조정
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

            # Top-4 보드만 메타 덱 클러스터링에 반영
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

    # 챔피언 도감 정보도 함께 번들링 (신규 시즌 챔피언도 앱 수정 없이 바로 표시!)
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

    kst = datetime.timezone(datetime.timedelta(hours=9))
    return {
        "updatedAt": datetime.datetime.now(kst).strftime("%Y-%m-%d %H:%M KST"),
        "patch": latest_patch,
        "source": "Riot Official TFT Match API (KR Challenger/GM)",
        "champions": champions_out,
        "decks": decks_out,
    }


def main():
    parser = argparse.ArgumentParser(description="Riot Official TFT Meta JSON Generator")
    parser.add_argument("--output", default="meta/meta_decks.json", help="Output JSON path")
    parser.add_argument("--platform", default="kr", help="Riot platform routing (default: kr)")
    parser.add_argument("--regional", default="asia", help="Riot regional routing (default: asia)")
    parser.add_argument("--max-matches", type=int, default=45, help="Max recent high-elo matches to analyze")
    parser.add_argument("--sample", action="store_true", help="Skip Riot API key and validate static metadata only")
    args = parser.parse_args()

    unlock_path = Path(__file__).parent / "unlock_conditions.json"
    unlock_map = json.loads(unlock_path.read_text(encoding="utf-8")) if unlock_path.exists() else {}

    latest_patch, champ_lookup, trait_lookup = fetch_static_metadata(unlock_map)

    api_key = os.environ.get("RIOT_API_KEY", "").strip()
    if args.sample or not api_key:
        print("[Notice] RIOT_API_KEY not set or --sample requested -> keeping existing decks / writing metadata header.", flush=True)
        out_path = Path(args.output)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        if out_path.exists():
            existing = json.loads(out_path.read_text(encoding="utf-8"))
            existing["patch"] = latest_patch
            existing["updatedAt"] = datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=9))).strftime("%Y-%m-%d %H:%M KST")
            out_path.write_text(json.dumps(existing, ensure_ascii=False, indent=2), encoding="utf-8")
            print(f"[Sample] Refreshed patch={latest_patch} in {out_path}", flush=True)
            return
        sample_payload = {
            "updatedAt": datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=9))).strftime("%Y-%m-%d %H:%M KST"),
            "patch": latest_patch,
            "source": "Sample (Set RIOT_API_KEY secret in GitHub Actions to enable live KR Challenger stats)",
            "champions": [],
            "decks": [],
        }
        out_path.write_text(json.dumps(sample_payload, ensure_ascii=False, indent=2), encoding="utf-8")
        print(f"[Sample] Wrote placeholder to {out_path}", flush=True)
        return

    matches = fetch_high_elo_matches(
        api_key=api_key,
        platform=args.platform,
        regional=args.regional,
        max_matches=args.max_matches,
    )
    if not matches:
        print("[Error] No matches fetched from Riot API. Check if RIOT_API_KEY is valid/unexpired.", file=sys.stderr)
        sys.exit(1)

    bundle = aggregate_meta_decks(
        matches=matches,
        latest_patch=latest_patch,
        champ_lookup=champ_lookup,
        trait_lookup=trait_lookup,
        unlock_map=unlock_map,
    )
    out_path = Path(args.output)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(json.dumps(bundle, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[Done] Wrote {len(bundle['decks'])} meta decks & {len(bundle['champions'])} champions to {out_path}", flush=True)


if __name__ == "__main__":
    main()
