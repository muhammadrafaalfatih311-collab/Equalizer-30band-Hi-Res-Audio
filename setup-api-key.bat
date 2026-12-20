@echo off
setlocal
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0setup-api-key.ps1"
if errorlevel 1 (
    echo [!] Setup GOOGLE_API_KEY gagal.
    exit /b 1
)
endlocal
