$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$env:Path = [System.Environment]::GetEnvironmentVariable("Path","Machine") + ";" +
            [System.Environment]::GetEnvironmentVariable("Path","User") +
            ";C:\Program Files\GitHub CLI;C:\Program Files\Git\cmd"

$repo = "juhuisu45-bit/tft-overlay-android"

Write-Host "======================================================" -ForegroundColor Yellow
Write-Host "  Riot API 키 등록 + GitHub Actions 즉시 메타 업데이트" -ForegroundColor Yellow
Write-Host "======================================================" -ForegroundColor Yellow
Write-Host ""

$key = Read-Host "Riot Developer Portal API 키(RGAPI-...)를 붙여넣고 Enter"
if ([string]::IsNullOrWhiteSpace($key)) {
  Write-Host "키가 입력되지 않아 취소했습니다." -ForegroundColor Yellow
  exit 1
}

$key.Trim() | gh secret set RIOT_API_KEY --repo $repo
if ($LASTEXITCODE -ne 0) {
  Write-Host "시크릿 등록에 실패했습니다. GitHub 로그인 상태를 확인해 주세요." -ForegroundColor Red
  exit 1
}

Write-Host ""
Write-Host "[완료] RIOT_API_KEY 시크릿 등록됨! 지금 KR 챌린저 메타 업데이트를 실행합니다..." -ForegroundColor Green
gh workflow run update-tft-meta.yml --repo $repo
if ($LASTEXITCODE -ne 0) {
  Write-Host "워크플로우 실행 요청에 실패했습니다." -ForegroundColor Red
  exit 1
}

Write-Host ""
Write-Host "성공! 약 1~2분 뒤 앱에서 '지금 업데이트'를 누르면 최신 KR 챌린저 메타가 반영됩니다." -ForegroundColor Cyan
Write-Host "진행 상황 보기: https://github.com/$repo/actions" -ForegroundColor White