<#
.SYNOPSIS
  갤럭시 S26 울트라(USB 디버깅 연결)에 롤체 오버레이 APK 자동 설치 + 권한 자동 허용 + 실행 스크립트.
#>
$ErrorActionPreference = "Stop"

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$apk = Join-Path $PSScriptRoot "app\build\outputs\apk\debug\app-debug.apk"

if (-not (Test-Path $adb)) {
  Write-Error "adb.exe를 찾을 수 없습니다: $adb"
}
if (-not (Test-Path $apk)) {
  Write-Error "APK 파일이 없습니다. 먼저 빌드를 실행해 주세요: $apk"
}

Write-Host "[1/4] 연결된 안드로이드 기기 확인 중..." -ForegroundColor Cyan
$lines = & $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\tdevice$' }
if (-not $lines) {
  Write-Host "연결된 폰이 없습니다! 갤럭시 S26 울트라에서 '개발자 옵션 -> USB 디버깅'을 켜고 USB로 연결한 뒤 다시 실행해 주세요." -ForegroundColor Yellow
  exit 1
}

# 실기기(emulator-*가 아닌 기기) 우선 선택
$serials = $lines | ForEach-Object { ($_ -split '\t')[0].Trim() }
$target = ($serials | Where-Object { $_ -notlike "emulator-*" } | Select-Object -First 1)
if (-not $target) {
  $target = $serials | Select-Object -First 1
}

Write-Host "대상 기기: $target" -ForegroundColor Green

Write-Host "[2/4] APK 설치 중..." -ForegroundColor Cyan
& $adb -s $target install -r $apk

Write-Host "[3/4] 필수 권한 자동 허용 (다른 앱 위에 표시 + 알림)..." -ForegroundColor Cyan
& $adb -s $target shell appops set com.tftoverlay.app SYSTEM_ALERT_WINDOW allow
& $adb -s $target shell pm grant com.tftoverlay.app android.permission.POST_NOTIFICATIONS

Write-Host "[4/4] 롤체 오버레이 실행 중..." -ForegroundColor Cyan
& $adb -s $target shell am start -n com.tftoverlay.app/.MainActivity

Write-Host "`n완료! 갤럭시 화면에서 바로 '오버레이 켜고 롤체 모바일 바로 실행'을 눌러 보세요!" -ForegroundColor Green
