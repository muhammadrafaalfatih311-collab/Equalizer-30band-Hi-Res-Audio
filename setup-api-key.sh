#!/usr/bin/env bash
set -euo pipefail

GITIGNORE=".gitignore"
LOCAL_PROPS="local.properties"

echo "=== PRO 30-BAND GLOBAL DSP - Setup AI Proxy ==="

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

read -rp "Masukkan URL AI proxy (contoh: https://domain.example): " AI_PROXY_URL
echo ""

AI_PROXY_URL="$(echo "$AI_PROXY_URL" | sed 's/^[[:space:]]*//;s/[[:space:]]*$//;s#/$##')"
if [[ -z "$AI_PROXY_URL" ]]; then
  echo "[!] AI_PROXY_URL tidak boleh kosong. Proses dibatalkan."
  exit 1
fi

# 3. Tulis atau perbarui AI_PROXY_URL di local.properties tanpa menghapus sdk.dir
touch "$LOCAL_PROPS"
if grep -q '^AI_PROXY_URL=' "$LOCAL_PROPS"; then
  tmp_file="$(mktemp)"
  grep -v '^AI_PROXY_URL=' "$LOCAL_PROPS" > "$tmp_file" || true
  mv "$tmp_file" "$LOCAL_PROPS"
fi
echo "AI_PROXY_URL=$AI_PROXY_URL" >> "$LOCAL_PROPS"
echo "[✓] AI_PROXY_URL tersimpan di $LOCAL_PROPS (terabaikan oleh Git)."
echo "[i] GEMINI_API_KEY harus hanya disimpan di server, bukan aplikasi."
echo "Selesai."
