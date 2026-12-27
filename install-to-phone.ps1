$ErrorActionPreference = "Continue"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$apk = Join-Path $PSScriptRoot "app\build\outputs\apk\debug\app-debug.apk"

if (-not (Test-Path $adb)) {
  Write-Host "adb.exe를 찾을 수 없습니다: $adb" -ForegroundColor Red
  exit 1
}
if (-not (Test-Path $apk)) {
  Write-Host "APK 파일이 없습니다: $apk" -ForegroundColor Red
  exit 1
}

Write-Host "======================================================" -ForegroundColor Yellow
Write-Host "  갤럭시 S26 울트라 - 롤체 오버레이 자동 설치" -ForegroundColor Yellow
Write-Host "======================================================" -ForegroundColor Yellow

Write-Host "`n[1/4] USB로 연결된 실제 갤럭시 폰 찾는 중..." -ForegroundColor Cyan
$rawLines = & $adb devices | Select-Object -Skip 1 | Where-Object { $_.Trim() -ne "" }

$unauthorized = $rawLines | Where-Object { $_ -match '\tunauthorized$' -and $_ -notlike 'emulator-*' }
if ($unauthorized) {
  Write-Host "`n[확인 필요] 갤럭시 폰 화면에 뜬 'USB 디버깅을 허용하시겠습니까?' 팝업에서 [허용]을 눌러주세요!" -ForegroundColor Yellow
  Write-Host "허용 후 이 파일을 다시 더블클릭하면 바로 설치됩니다." -ForegroundColor Cyan
  exit 1
}

$physical = $rawLines | Where-Object { $_ -match '\tdevice$' -and $_ -notlike 'emulator-*' } | ForEach-Object { ($_ -split '\t')[0].Trim() } | Select-Object -First 1

if (-not $physical) {
  Write-Host "`n[실제 갤럭시 폰이 인식되지 않았습니다!]" -ForegroundColor Red
  Write-Host "아래 3가지를 확인해 주세요:" -ForegroundColor Yellow
  Write-Host "  1. 폰 [설정 -> 휴대전화 정보 -> 소프트웨어 정보 -> 빌드번호 7번 터치]" -ForegroundColor White
  Write-Host "  2. 폰 [설정 -> 개발자 옵션 -> USB 디버깅 ON]" -ForegroundColor White
  Write-Host "  3. 데이터 전송 가능한 USB 케이블로 연결 (충전 전용 케이블 불가)" -ForegroundColor White
  Write-Host "     + 폰 상단바 USB 연결 모드를 '파일 전송'으로 선택" -ForegroundColor White
  Write-Host "`n[가장 쉬운 대안] USB 디버깅 없이 바로 설치하기:" -ForegroundColor Cyan
  Write-Host "  방금 열어드린 폴더의 'app-debug.apk' 파일을 카카오톡/USB로 폰에 옮겨서 터치 설치하세요!" -ForegroundColor Green
  explorer.exe "/select,$apk"
  exit 1
}

Write-Host "연결된 갤럭시 기기: $physical" -ForegroundColor Green

Write-Host "`n[2/4] APK 설치 중..." -ForegroundColor Cyan
& $adb -s $physical install -r $apk
if ($LASTEXITCODE -ne 0) {
  Write-Host "APK 설치에 실패했습니다. 폰에서 'USB를 통한 앱 설치' 옵션을 확인해 주세요." -ForegroundColor Red
  exit 1
}

Write-Host "`n[3/4] 필수 권한 자동 허용 시도 (다른 앱 위에 표시 + 알림)..." -ForegroundColor Cyan
& $adb -s $physical shell appops set com.tftoverlay.app SYSTEM_ALERT_WINDOW allow 2>$null
& $adb -s $physical shell pm grant com.tftoverlay.app android.permission.POST_NOTIFICATIONS 2>$null

Write-Host "`n[4/4] 롤체 오버레이 앱 실행 중..." -ForegroundColor Cyan
& $adb -s $physical shell am start -n com.tftoverlay.app/.MainActivity

Write-Host "`n완료! 갤럭시 화면에서 '지금 업데이트'를 한 번 눌러 아이콘 캐시를 저장한 뒤 바로 사용하세요!" -ForegroundColor Green