# LoLCHESS.GG 실시간 메타 → 매일 자동 메타 업데이트 파이프라인

이 파이프라인은 **GitHub Actions(무료)**를 이용해 매일 **06:30 / 23:30(한국시간)**에
1. **LoLCHESS.GG 실시간 메타(`lolchess.gg/meta`, `lolchess.gg/decks`)**에서 시즌 19 티어 리스트, 덱 순위·배치·아이템·증강·실시간 평균 등수를 자동 수집하고 (별도 API 키 불필요!),
2. 필요 시 `RIOT_API_KEY`가 등록되어 있으면 Riot 공식 TFT API 폴백도 지원하며,
3. `meta/meta_decks.json` 및 `app/src/main/assets/season19_meta.json` 파일을 자동으로 커밋·푸시합니다.

그러면 안드로이드 **롤체 오버레이 앱**이 매일 **아침 07:00** 자동 동기화 및 앱 실행 시 ETag 확인으로 **앱 재설치 없이 최신 메타 덱과 추천 아이템**을 바로 반영합니다!

---

## 설정 방법

### 1단계. GitHub Actions 자동화 (API 키 없이 바로 동작)
1. 이 프로젝트 폴더(`tft-overlay-android`)를 GitHub **Public 저장소**에 업로드(Push)
2. 상단 **Actions** 탭 → **Daily TFT Meta Update (KST 06:30 & 23:30)** → **Run workflow** 버튼을 누르면 즉시 최신 메타가 반영됩니다.
   > 참고: Riot 공식 API 매치 집계 모드를 직접 쓰고 싶은 경우에만 GitHub Repository Secret `RIOT_API_KEY`를 등록해 `--source riot`으로 실행할 수 있습니다. 기본값(`auto`)은 LoLCHESS 실시간 메타를 사용하므로 만료되는 개발자 키가 필요 없습니다.

### 2단계. 롤체 오버레이 앱에서 확인
1. 갤럭시에서 **롤체 오버레이** 앱 실행 (실행 시 ETag로 최신 메타 자동 감지)
2. 또는 `메타 자동 업데이트 (매일 아침 7시)` 카드에서 **`지금 업데이트 (앱+메타)`** 버튼을 탭하면 즉시 최신 메타가 반영됩니다!

---

## 해금 조건 업데이트
신규 시즌에서 해금 챔피언이 추가되면 [`meta-pipeline/unlock_conditions.json`](unlock_conditions.json)에 `"챔피언영문ID": "해금 조건 한글 설명"` 한 줄만 추가하면 다음 자정 업데이트부터 앱에 자동 반영됩니다.
