@echo off
setlocal
where bash >nul 2>&1
if not errorlevel 1 (
    bash "%~dp0release-version.sh" %*
    exit /b %errorlevel%
)
echo [!] Git Bash or WSL is required to run release-version.sh on Windows.
exit /b 1
