@echo off
setlocal enabledelayedexpansion

echo === PRO 30-BAND GLOBAL DSP - Setup AI Proxy ===

set "GITIGNORE=.gitignore"
set "LOCAL_PROPS=local.properties"

if not exist "%GITIGNORE%" type nul > "%GITIGNORE%"

findstr /X /C:"local.properties" "%GITIGNORE%" >nul 2>&1
if errorlevel 1 (
    echo local.properties>>"%GITIGNORE%"
    echo [+] Menambahkan local.properties ke %GITIGNORE%
)

findstr /X /C:"*.jks" "%GITIGNORE%" >nul 2>&1
if errorlevel 1 (
    echo *.jks>>"%GITIGNORE%"
    echo [+] Menambahkan *.jks ke %GITIGNORE%
)

findstr /X /C:"*.keystore" "%GITIGNORE%" >nul 2>&1
if errorlevel 1 (
    echo *.keystore>>"%GITIGNORE%"
    echo [+] Menambahkan *.keystore ke %GITIGNORE%
)

set /p "AI_PROXY_URL=Masukkan URL AI proxy (contoh: https://domain.example): "

if "!AI_PROXY_URL!"=="" (
    echo [!] AI_PROXY_URL tidak boleh kosong. Proses dibatalkan.
    exit /b 1
)

if not exist "%LOCAL_PROPS%" type nul > "%LOCAL_PROPS%"

set "TMP_PROPS=%TEMP%\local_props_%RANDOM%.tmp"
type nul > "%TMP_PROPS%"
for /f "usebackq delims=" %%L in ("%LOCAL_PROPS%") do (
    echo %%L | findstr /B /C:"AI_PROXY_URL=" >nul
    if errorlevel 1 echo %%L>>"%TMP_PROPS%"
)
echo AI_PROXY_URL=!AI_PROXY_URL!>>"%TMP_PROPS%"
move /Y "%TMP_PROPS%" "%LOCAL_PROPS%" >nul
echo [OK] AI_PROXY_URL tersimpan di %LOCAL_PROPS% (diabaikan oleh Git).
echo [i] GEMINI_API_KEY harus hanya disimpan di server.
echo Selesai.
endlocal
