#!/usr/bin/env bash
set -euo pipefail

GITIGNORE=".gitignore"
LOCAL_PROPS="local.properties"

echo "=== PRO 30-BAND GLOBAL DSP - Setup Google API Key ==="

touch "$GITIGNORE"
ensure_ignore() {
  local pattern="$1"
  if ! grep -Fxq "$pattern" "$GITIGNORE"; then
    printf '%s\n' "$pattern" >> "$GITIGNORE"
    echo "[+] Menambahkan '$pattern' ke $GITIGNORE"
  fi
}
ensure_ignore "local.properties"
ensure_ignore "*.jks"
ensure_ignore "*.keystore"

read -rsp "Masukkan GOOGLE_API_KEY: " GOOGLE_API_KEY
echo
if [[ -z "$GOOGLE_API_KEY" ]]; then
  echo "[!] GOOGLE_API_KEY tidak boleh kosong."
  exit 1
fi

touch "$LOCAL_PROPS"
tmp_file="$(mktemp "${LOCAL_PROPS}.XXXXXX")"
awk '!/^GOOGLE_API_KEY[[:space:]]*=/' "$LOCAL_PROPS" > "$tmp_file"
printf 'GOOGLE_API_KEY=%s\n' "$GOOGLE_API_KEY" >> "$tmp_file"
mv "$tmp_file" "$LOCAL_PROPS"
echo "[✓] GOOGLE_API_KEY tersimpan di $LOCAL_PROPS (diabaikan oleh Git)."

if command -v gh >/dev/null 2>&1 && REMOTE_URL="$(git remote get-url origin 2>/dev/null)"; then
  REPO_SLUG="$(printf '%s' "$REMOTE_URL" | sed -E 's#^(git@github.com:|https://github.com/)##; s#\.git$##')"
  if [[ "$REPO_SLUG" =~ ^[^/]+/[^/]+$ ]]; then
    read -rp "Sinkronkan GOOGLE_API_KEY ke GitHub Secrets untuk ${REPO_SLUG}? [y/N] " SYNC_GITHUB
    if [[ "$SYNC_GITHUB" =~ ^[Yy]$ ]]; then
      if printf '%s' "$GOOGLE_API_KEY" | gh secret set GOOGLE_API_KEY --repo "$REPO_SLUG"; then
        echo "[✓] GOOGLE_API_KEY tersinkron ke GitHub Secrets."
      else
        echo "[!] Gagal menyimpan GitHub Secret. Periksa autentikasi dan izin gh."
      fi
    fi
  else
    echo "[i] Remote origin tidak tampak seperti repository GitHub; secret tidak disinkronkan."
  fi
else
  echo "[i] gh atau remote origin tidak tersedia; secret hanya disimpan secara lokal."
fi

unset GOOGLE_API_KEY
echo "Selesai."
