@echo off
chcp 65001 >nul
set "PATH=%PATH%;C:\Program Files\GitHub CLI;C:\Program Files\Git\cmd"
echo ======================================================
echo   Riot API 키 등록 + GitHub Actions 즉시 메타 업데이트
echo ======================================================
echo.
set /p RIOT_KEY="Riot Developer Portal API 키(RGAPI-...)를 붙여넣고 Enter: "
if "%RIOT_KEY%"=="" (
  echo 키가 입력되지 않아 취소했습니다.
  pause
  exit /b 1
)
echo %RIOT_KEY%| gh secret set RIOT_API_KEY --repo juhuisu45-bit/tft-overlay-android
if errorlevel 1 (
  echo 시크릿 등록에 실패했습니다. GitHub 로그인 상태를 확인해 주세요.
  pause
  exit /b 1
)
echo.
echo [완료] RIOT_API_KEY 등록됨! 지금 KR 챌린저 메타 업데이트를 실행합니다...
gh workflow run update-tft-meta.yml --repo juhuisu45-bit/tft-overlay-android
echo.
echo 약 1~2분 뒤 앱에서 '지금 업데이트'를 누르면 최신 챌린저 메타가 바로 반영됩니다!
echo 진행 상황 보기: https://github.com/juhuisu45-bit/tft-overlay-android/actions
echo.
pause
