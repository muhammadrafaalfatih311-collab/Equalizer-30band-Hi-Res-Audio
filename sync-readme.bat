@echo off
setlocal
where bash >nul 2>&1
if not errorlevel 1 (
    bash sync-readme.sh
    exit /b %errorlevel%
)
echo [!] Git Bash atau WSL diperlukan untuk menjalankan sync-readme.sh di Windows.
exit /b 1
