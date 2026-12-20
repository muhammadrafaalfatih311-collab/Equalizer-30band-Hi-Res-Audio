#!/usr/bin/env bash
set -euo pipefail

GITIGNORE=".gitignore"
LOCAL_PROPS="local.properties"

echo "=== PRO 30-BAND GLOBAL DSP - Setup Google API Key Aman ==="

# 1. Pastikan local.properties & *.jks terdaftar di .gitignore
touch "$GITIGNORE"
ensure_ignore() {
  local pattern="$1"
  if ! grep -Fxq "$pattern" "$GITIGNORE"; then
    echo "$pattern" >> "$GITIGNORE"
    echo "[+] Menambahkan '$pattern' ke $GITIGNORE"
  fi
}
ensure_ignore "local.properties"
ensure_ignore "*.jks"
ensure_ignore "*.keystore"

# 2. Minta input GOOGLE_API_KEY secara tersembunyi
read -rsp "Masukkan GOOGLE_API_KEY (input disembunyikan): " API_KEY
echo ""

API_KEY="$(echo "$API_KEY" | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')"
if [[ -z "$API_KEY" ]]; then
  echo "[!] GOOGLE_API_KEY tidak boleh kosong. Proses dibatalkan."
  exit 1
fi

# 3. Tulis atau perbarui GOOGLE_API_KEY di local.properties tanpa menghapus sdk.dir
touch "$LOCAL_PROPS"
if grep -q '^GOOGLE_API_KEY=' "$LOCAL_PROPS"; then
  tmp_file="$(mktemp)"
  grep -v '^GOOGLE_API_KEY=' "$LOCAL_PROPS" > "$tmp_file" || true
  mv "$tmp_file" "$LOCAL_PROPS"
fi
echo "GOOGLE_API_KEY=$API_KEY" >> "$LOCAL_PROPS"
echo "[✓] GOOGLE_API_KEY tersimpan aman di $LOCAL_PROPS (terabaikan oleh Git)."

# 4. Deteksi GitHub CLI (gh) dan tawarkan simpan ke GitHub Secrets
if command -v gh >/dev/null 2>&1 && git remote get-url origin >/dev/null 2>&1; then
  echo ""
  read -rp "GitHub CLI & remote origin terdeteksi. Simpan juga ke GitHub Secrets? (y/N): " SAVE_GH
  if [[ "$SAVE_GH" =~ ^[Yy]$ ]]; then
    gh secret set GOOGLE_API_KEY --body "$API_KEY"
    echo "[✓] Secret GOOGLE_API_KEY berhasil diperbarui di repositori GitHub."
  else
    echo "[i] Melewati penyimpanan ke GitHub Secrets."
  fi
else
  echo "[i] Tip: Install GitHub CLI (gh) dan hubungkan remote origin untuk sinkronisasi otomatis ke GitHub Secrets."
fi

unset API_KEY
echo "Selesai."
