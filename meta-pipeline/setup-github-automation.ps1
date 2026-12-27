param(
  [string]$RepoName = "tft-overlay-android",
  [string]$RiotApiKey = ""
)

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

Write-Host "=============================================" -ForegroundColor Yellow
Write-Host "  TFT Overlay GitHub Actions 원클릭 자동화" -ForegroundColor Yellow
Write-Host "=============================================" -ForegroundColor Yellow

# 1. git & gh 설치 확인
if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
  Write-Host "`n[1/5] Git이 없어 자동 설치합니다 (설치 허용 창이 뜨면 '예'를 눌러주세요)..." -ForegroundColor Cyan
  winget install --id Git.Git -e --accept-source-agreements --accept-package-agreements
}
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
  Write-Host "`n[1/5] GitHub CLI(gh)가 없어 자동 설치합니다..." -ForegroundColor Cyan
  winget install --id GitHub.cli -e --accept-source-agreements --accept-package-agreements
}

# PATH 새로고침 + 표준 설치 경로 보강
$env:Path = [System.Environment]::GetEnvironmentVariable("Path","Machine") + ";" +
            [System.Environment]::GetEnvironmentVariable("Path","User") +
            ";C:\Program Files\Git\cmd;C:\Program Files\GitHub CLI"

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
  Write-Host "Git 설치를 찾을 수 없습니다. 설치 후 이 파일을 한 번 더 실행해 주세요." -ForegroundColor Red
  exit 1
}
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
  Write-Host "GitHub CLI(gh) 설치를 찾을 수 없습니다. 설치 후 이 파일을 한 번 더 실행해 주세요." -ForegroundColor Red
  exit 1
}

# 2. GitHub 로그인 확인
Write-Host "`n[2/5] GitHub 로그인 확인 중..." -ForegroundColor Cyan
$ErrorActionPreference = "Continue"
gh auth status 2>$null
$authOk = ($LASTEXITCODE -eq 0)
$ErrorActionPreference = "Stop"

if (-not $authOk) {
  Write-Host "브라우저에서 GitHub 로그인을 진행합니다. 화면에 뜨는 8자리 코드를 브라우저에 입력해 주세요!" -ForegroundColor Yellow
  gh auth login --web --git-protocol https
}

$ghUser = (gh api user --jq .login).Trim()
$fullRepo = "$ghUser/$RepoName"
Write-Host "로그인된 GitHub 아이디: $ghUser" -ForegroundColor Green

# 3. Git 사용자 이름/이메일 기본 설정 + 첫 커밋
Write-Host "`n[3/5] Git 저장소 초기화 및 커밋 준비..." -ForegroundColor Cyan
if (-not (Test-Path ".git")) {
  git init -b main
}
$ErrorActionPreference = "Continue"
$curName = (git config user.name)
$curEmail = (git config user.email)
$ErrorActionPreference = "Stop"
if ([string]::IsNullOrWhiteSpace($curName)) {
  git config user.name $ghUser
}
if ([string]::IsNullOrWhiteSpace($curEmail)) {
  git config user.email "$ghUser@users.noreply.github.com"
}

git add .
$status = git status --porcelain
if ($status) {
  git commit -m "feat: TFT Overlay Android app + daily Riot API meta pipeline"
}

# 4. GitHub 저장소 생성 및 푸시
Write-Host "`n[4/5] GitHub 저장소($fullRepo) 업로드 중..." -ForegroundColor Cyan
$ErrorActionPreference = "Continue"
gh repo view $fullRepo 2>$null | Out-Null
$repoExists = ($LASTEXITCODE -eq 0)
$ErrorActionPreference = "Stop"

if (-not $repoExists) {
  gh repo create $RepoName --public --source=. --remote=origin --push
} else {
  $remotes = git remote
  if ($remotes -notcontains "origin") {
    git remote add origin "https://github.com/$fullRepo.git"
  }
  git push -u origin main
}

# 5. RIOT_API_KEY 시크릿 등록 + 첫 실행
Write-Host "`n[5/5] Riot API 키 등록 및 첫 메타 생성" -ForegroundColor Cyan
if ([string]::IsNullOrWhiteSpace($RiotApiKey)) {
  $RiotApiKey = Read-Host "Riot Developer Portal에서 받은 API 키(RGAPI-...)를 붙여넣고 Enter (나중에 하려면 그냥 Enter)"
}
if (-not [string]::IsNullOrWhiteSpace($RiotApiKey)) {
  $RiotApiKey.Trim() | gh secret set RIOT_API_KEY --repo $fullRepo
  Write-Host "RIOT_API_KEY 시크릿 등록 완료!" -ForegroundColor Green

  Write-Host "첫 번째 KR 챌린저 메타 업데이트 워크플로우를 실행합니다..." -ForegroundColor Cyan
  gh workflow run update-tft-meta.yml --repo $fullRepo
}

Write-Host "`n=============================================" -ForegroundColor Green
Write-Host "  자동화 세팅 완료!" -ForegroundColor Green
Write-Host "  저장소: https://github.com/$fullRepo" -ForegroundColor White
Write-Host "  앱 '외부 메타 JSON' 칸에 아래 글자만 입력하고 저장하세요:" -ForegroundColor Cyan
Write-Host "    $fullRepo" -ForegroundColor Yellow
Write-Host "=============================================" -ForegroundColor Green