# Konteks & Panduan Proyek: PRO 30-BAND GLOBAL DSP

## 1. Gambaran Umum Proyek
- **Nama Aplikasi:** PRO 30-BAND GLOBAL DSP (`Equalizer-30band-Hi-Res-Audio`)
- **Platform:** Android (Kotlin, Jetpack Compose, Android Audio / DSP Engine)
- **Sistem Build:** Gradle Kotlin DSL (`build.gradle.kts`, `app/build.gradle.kts`), JDK 17
- **Otomatisasi CI/CD:** GitHub Actions (`.github/workflows/`)

## 2. Struktur File Utama
Gunakan daftar lokasi ini agar tidak perlu memindai seluruh direktori secara berulang:
- `app/build.gradle.kts` — Konfigurasi dependensi, SDK, `versionCode`, `versionName`, dan `signingConfigs`.
- `app/src/main/AndroidManifest.xml` — Izin audio, layanan latar belakang (*foreground service*), dan komponen utama.
- `app/src/main/java/` — Kode sumber utama aplikasi (UI Jetpack Compose, pemrosesan DSP 30-band, dan manajemen efek audio).
- `.github/workflows/build-release.yml` — Workflow otomatis build & sign APK/AAB serta rilis GitHub.
- `.github/workflows/gemini-agent.yml` — Workflow agen Gemini CLI.
- `release-version.sh` & `sync-readme.sh` — Skrip pembantu kenaikan versi dan sinkronisasi README.

## 3. Aturan Efisiensi & Penghematan Kuota API (WAJIB)
Lingkungan ini menggunakan batas kecepatan **15 permintaan per menit (15 RPM)**:
1. **Gabungkan Perintah Baca (Batching):** Jangan pernah memanggil tool baca file satu per satu. Gunakan satu perintah shell gabungan (misalnya `ls -R app/src/main/java` atau `cat file1 file2`) untuk memeriksa beberapa file sekaligus.
2. **Langsung ke Inti:** Baca konteks dari file `GEMINI.md` ini terlebih dahulu sebelum melakukan pencarian file.
3. **Verifikasi Ringkas:** Jika diminta mengecek kompilasi, jalankan `./gradlew compileDebugKotlin` atau `./gradlew assembleDebug` seperlunya.

## 4. Standar Modifikasi Kode & GitHub
- **Keamanan:** Jangan pernah mengekspos nilai `SIGNING_KEY`, `KEY_STORE_PASSWORD`, `KEY_PASSWORD`, `GEMINI_API_KEY`, atau `GOOGLE_API_KEY` ke dalam kode atau log.
- **Alur Perubahan Kode:**
  1. Buat *branch* baru dari `main` (contoh: `git checkout -b fix/perbaikan-dsp` atau `feat/nama-fitur`).
  2. Terapkan perubahan kode yang bersih dan teruji.
  3. Lakukan *commit* dengan pesan yang jelas dan buka Pull Request menggunakan `gh pr create`.
- **Bahasa Komunikasi:** Gunakan bahasa Indonesia yang jelas, ringkas, dan teknis saat memberikan laporan di Issue atau Pull Request.
