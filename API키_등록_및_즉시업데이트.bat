@echo off
chcp 65001 >nul
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0meta-pipeline\update-riot-key.ps1"
echo.
pause
