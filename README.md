# PRO 30-BAND GLOBAL DSP

<!-- AUTO-SYNC:BADGES:START -->
![Version](https://img.shields.io/badge/version-1.0.0-00F3FF?style=flat-square)
![Min SDK](https://img.shields.io/badge/minSdk-28-B537F2?style=flat-square)
![Target SDK](https://img.shields.io/badge/targetSdk-35-39FF14?style=flat-square)
![Build](https://github.com/muhammadrafaalfatih311-collab/Equalizer-30band-Hi-Res-Audio/actions/workflows/auto-build-release.yml/badge.svg)
<!-- AUTO-SYNC:BADGES:END -->

Aplikasi Android pemrosesan audio global (**Global Output Mix — Audio Session ID `0`**) berbasis **Kotlin** dan **Jetpack Compose** dengan tema futuristik Neon Glow, Equalizer 30-Band ISO 1/3 oktaf, Limiter anti-pecah, monitoring Hi-Res 24-bit/192kHz, Visualizer bar Post-DSP real-time, serta **AI Smart EQ Preset Generator**.

## Spesifikasi Proyek

<!-- AUTO-SYNC:SPECS:START -->
| Properti | Nilai |
| --- | --- |
| Application ID | `com.rafa.pro30banddsp` |
| Versi | `1.0.0` (versionCode `1`) |
| compileSdk / targetSdk | `35` / `35` |
| minSdk | `28` (Wajib untuk `DynamicsProcessing`) |
| Repository | `muhammadrafaalfatih311-collab/Equalizer-30band-Hi-Res-Audio` |
| Pembuat | **RAFA** |
<!-- AUTO-SYNC:SPECS:END -->

## Fitur Utama

- **Equalizer 30-Band Global (`GlobalDsp30Engine.kt`)**: Standar ISO 1/3 oktaf (25 Hz – 20 kHz, `-15.0 dB` hingga `+15.0 dB`) berbasis `android.media.audiofx.DynamicsProcessing` pada Session ID `0` dengan fallback aman.
- **Limiter Anti-Pecah & Pre-Amp**: Attack `1 ms`, Release `50 ms`, Ratio `10:1` hingga `Limit`, Threshold `-12.0 dB` s/d `0.0 dB` (default `-0.5 dB`), serta Pre-Amp `-12 dB` s/d `+12 dB`.
- **Deteksi Output Hi-Res (`HiResAudioMonitor.kt`)**: Memantau perangkat output (USB DAC, Wired Headset, Bluetooth LDAC/aptX, Speaker) dan dukungan `192 kHz` / `24-bit`.
- **Visualizer Bar Post-DSP (`PostDspVisualizerEngine.kt`)**: 30 batang FFT logaritmik real-time dengan *smooth decay* dan *peak-hold*, lengkap dengan penanganan izin `RECORD_AUDIO` yang halus.
- **AI Smart EQ (`AiEqPresetGenerator.kt`)**: Menggunakan `HttpURLConnection` & `org.json` ke Gemini 2.5 Flash tanpa SDK berat. Seluruh fitur DSP utama tetap berjalan **100% offline** jika API Key belum diatur.
- **Mode Fader Sliders & Touch Draw Curve**: Interpolasi sentuhan halus, tombol *Smooth Curve*, *Reset Flat*, dan tata letak responsif otomatis anti-bertumpuk (Portrait 1 kolom & Landscape/Tablet 2 kolom sejajar).

## Setup Google API Key Aman

Jangan pernah menuliskan API key secara langsung (*hardcode*) di kode sumber. Jalankan skrip interaktif berikut:

**Linux / macOS:**
```bash
chmod +x setup-api-key.sh
./setup-api-key.sh
```

**Windows:**
```bat
setup-api-key.bat
```

Skrip akan memastikan `local.properties` dan `*.jks` berada di `.gitignore`, memperbarui `GOOGLE_API_KEY` di `local.properties` tanpa menghapus `sdk.dir`, serta menawarkan penyimpanan otomatis ke GitHub Secrets (`gh secret set GOOGLE_API_KEY`) apabila GitHub CLI terpasang.

## Struktur Kode Kotlin

<!-- AUTO-SYNC:TREE:START -->
```text
app/src/main/java/
  - app/src/main/java/com/rafa/pro30banddsp/MainActivity.kt
  - app/src/main/java/com/rafa/pro30banddsp/data/DspPreferences.kt
  - app/src/main/java/com/rafa/pro30banddsp/dsp/AiEqPresetGenerator.kt
  - app/src/main/java/com/rafa/pro30banddsp/dsp/GlobalDsp30Engine.kt
  - app/src/main/java/com/rafa/pro30banddsp/dsp/HiResAudioMonitor.kt
  - app/src/main/java/com/rafa/pro30banddsp/dsp/PostDspVisualizerEngine.kt
  - app/src/main/java/com/rafa/pro30banddsp/model/DspModels.kt
  - app/src/main/java/com/rafa/pro30banddsp/service/DspForegroundService.kt
  - app/src/main/java/com/rafa/pro30banddsp/ui/MainScreen.kt
  - app/src/main/java/com/rafa/pro30banddsp/ui/components/AboutDialog.kt
  - app/src/main/java/com/rafa/pro30banddsp/ui/components/AiEqDialog.kt
  - app/src/main/java/com/rafa/pro30banddsp/ui/components/EqFaderSliders.kt
  - app/src/main/java/com/rafa/pro30banddsp/ui/components/EqTouchDrawCanvas.kt
  - app/src/main/java/com/rafa/pro30banddsp/ui/components/PostDspVisualizerBar.kt
  - app/src/main/java/com/rafa/pro30banddsp/ui/layout/ResponsiveLayout.kt
  - app/src/main/java/com/rafa/pro30banddsp/ui/theme/NeonGlowTheme.kt
```
<!-- AUTO-SYNC:TREE:END -->

## GitHub Actions Auto-Build & Dual Signing

Workflow `.github/workflows/auto-build-release.yml` berjalan otomatis pada setiap `push` ke branch `main`/`master` atau via `workflow_dispatch`:
- Menyinkronkan `README.md` otomatis via `bash sync-readme.sh` (commit `[skip ci]` bila berubah).
- Menginjeksi `GOOGLE_API_KEY` dari GitHub Secrets ke `BuildConfig.GOOGLE_API_KEY`.
- **Dual-Signing**: Jika secret `SIGNING_KEY` (base64 `.jks`), `KEY_STORE_PASSWORD`, `ALIAS`, dan `KEY_PASSWORD` tersedia, build menandatangani `.aab` dan `.apk` permanen untuk Google Play. Jika belum diatur, workflow otomatis membuat keystore sementara (`temp-release.jks`).

---

**Created & Engineered by RAFA**
