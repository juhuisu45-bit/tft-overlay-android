# Riot 공식 TFT API → 매일 자정 자동 메타 업데이트 설정 가이드

이 파이프라인은 **GitHub Actions(무료)**를 이용해 매일 밤 **23:30(한국시간)**에
1. **Riot 공식 TFT API**에서 한국 서버 챌린저/그마 최근 매치를 수집하고,
2. **CommunityDragon & Data Dragon**에서 최신 시즌 한글 챔피언명·초상화·아이템 정보를 가져와
3. `meta/meta_decks.json` 파일을 자동으로 커밋합니다.

그러면 안드로이드 **롤체 오버레이 앱**이 매일 **밤 12:00(자정)**에 Wi-Fi/인터넷으로 해당 JSON을 자동 다운로드해 **앱 재설치 없이 최신 메타 덱과 추천 아이템**을 바로 반영합니다!

---

## 3분 설정 방법

### 1단계. Riot Developer API 키 발급 (무료)
1. [Riot Developer Portal](https://developer.riotgames.com/)에 롤 계정으로 로그인
2. **Personal API Key** 또는 앱 등록(Product Registration) 후 발급된 `RGAPI-...` 키 복사
   > 참고: 개발용 임시 키(Development Key)는 24시간마다 만료됩니다. 매일 완전 무인 자동화를 원하시면 Riot 포털에서 **"Register Product" → Personal API Key**를 신청(개인용 오버레이/통계 목적, 무료)하면 만료 없는 영구 키를 받을 수 있습니다.

### 2단계. GitHub 저장소에 올리고 Secret 등록
1. 이 프로젝트 폴더(`tft-overlay-android`)를 본인 GitHub **Public 저장소**에 업로드(Push)
2. GitHub 저장소 상단 **Settings → Secrets and variables → Actions → New repository secret**
   * Name: `RIOT_API_KEY`
   * Secret: 발급받은 `RGAPI-...` 키 붙여넣기 후 저장
3. 상단 **Actions** 탭 → **Daily TFT Meta Update (KST 23:30)** → **Run workflow** 버튼을 눌러 첫 실행 테스트!
4. 실행이 끝나면 저장소에 `meta/meta_decks.json` 파일이 자동 생성됩니다.

### 3단계. 롤체 오버레이 앱에 내 GitHub 주소 1번만 입력
1. 갤럭시 S26 울트라에서 **롤체 오버레이** 앱 실행
2. `메타 자동 업데이트 (매일 밤 12시)` 카드에서 **`외부 메타 JSON`** 버튼 탭
3. GitHub **`아이디/저장소명`** (예: `myname/tft-overlay-android`) 또는 전체 Raw URL 입력 후 **저장**
4. **`지금 업데이트`**를 누르면 즉시 최신 KR 챌린저 메타가 앱에 반영되고, 이후부터는 매일 밤 12시에 자동 갱신됩니다!

---

## 해금 조건 업데이트
신규 시즌에서 해금 챔피언이 추가되면 [`meta-pipeline/unlock_conditions.json`](unlock_conditions.json)에 `"챔피언영문ID": "해금 조건 한글 설명"` 한 줄만 추가하면 다음 자정 업데이트부터 앱에 자동 반영됩니다.
