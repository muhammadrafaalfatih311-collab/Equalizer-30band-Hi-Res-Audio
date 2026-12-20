@echo off
setlocal enabledelayedexpansion

echo === PRO 30-BAND GLOBAL DSP - Setup Google API Key Aman ===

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

for /f "usebackq delims=" %%K in (`powershell -NoProfile -Command "$s = Read-Host 'Masukkan GOOGLE_API_KEY (input disembunyikan)' -AsSecureString; $b = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($s); [Runtime.InteropServices.Marshal]::PtrToStringAuto($b)"`) do set "API_KEY=%%K"

if "!API_KEY!"=="" (
    echo [!] GOOGLE_API_KEY tidak boleh kosong. Proses dibatalkan.
    exit /b 1
)

if not exist "%LOCAL_PROPS%" type nul > "%LOCAL_PROPS%"

set "TMP_PROPS=%TEMP%\local_props_%RANDOM%.tmp"
type nul > "%TMP_PROPS%"
for /f "usebackq delims=" %%L in ("%LOCAL_PROPS%") do (
    echo %%L | findstr /B /C:"GOOGLE_API_KEY=" >nul
    if errorlevel 1 echo %%L>>"%TMP_PROPS%"
)
echo GOOGLE_API_KEY=!API_KEY!>>"%TMP_PROPS%"
move /Y "%TMP_PROPS%" "%LOCAL_PROPS%" >nul
echo [OK] GOOGLE_API_KEY tersimpan aman di %LOCAL_PROPS% (diabaikan oleh Git).

where gh >nul 2>&1
if not errorlevel 1 (
    git remote get-url origin >nul 2>&1
    if not errorlevel 1 (
        echo.
        set /p "SAVE_GH=GitHub CLI dan remote origin terdeteksi. Simpan juga ke GitHub Secrets? (y/N): "
        if /I "!SAVE_GH!"=="y" (
            gh secret set GOOGLE_API_KEY --body "!API_KEY!"
            echo [OK] Secret GOOGLE_API_KEY berhasil diperbarui di GitHub.
        )
    )
)

set "API_KEY="
echo Selesai.
endlocal
