#!/usr/bin/env bash
set -euo pipefail

GRADLE_FILE="app/build.gradle.kts"
README_FILE="README.md"

if [[ ! -f "$GRADLE_FILE" ]]; then
  echo "[!] File $GRADLE_FILE tidak ditemukan."
  exit 1
fi

extract_gradle_value() {
  local key="$1"
  grep -E "${key}[[:space:]]*=" "$GRADLE_FILE" | head -n1 | sed -E 's/.*=[[:space:]]*"?([^"]+)"?.*/\1/' | tr -d '[:space:]'
}

APP_ID="$(extract_gradle_value "applicationId")"
VERSION_NAME="$(extract_gradle_value "versionName")"
VERSION_CODE="$(extract_gradle_value "versionCode")"
MIN_SDK="$(extract_gradle_value "minSdk")"
TARGET_SDK="$(extract_gradle_value "targetSdk")"
COMPILE_SDK="$(extract_gradle_value "compileSdk")"

REPO_SLUG="username/pro-30-band-global-dsp"
if REMOTE_URL="$(git remote get-url origin 2>/dev/null)"; then
  CLEANED="$(echo "$REMOTE_URL" | sed -E 's#^(git@github.com:|https://github.com/)##; s#\.git$##')"
  if [[ -n "$CLEANED" ]]; then
    REPO_SLUG="$CLEANED"
  fi
fi

KOTLIN_TREE="$(find app/src/main/java -type f -name '*.kt' | sort | sed 's/^/  - /')"

BADGES_BLOCK="![Version](https://img.shields.io/badge/version-${VERSION_NAME}-00F3FF?style=flat-square)
![Min SDK](https://img.shields.io/badge/minSdk-${MIN_SDK}-B537F2?style=flat-square)
![Target SDK](https://img.shields.io/badge/targetSdk-${TARGET_SDK}-39FF14?style=flat-square)
![Build](https://github.com/${REPO_SLUG}/actions/workflows/auto-build-release.yml/badge.svg)"

SPECS_BLOCK="| Properti | Nilai |
| --- | --- |
| Application ID | \`${APP_ID}\` |
| Versi | \`${VERSION_NAME}\` (versionCode \`${VERSION_CODE}\`) |
| compileSdk / targetSdk | \`${COMPILE_SDK}\` / \`${TARGET_SDK}\` |
| minSdk | \`${MIN_SDK}\` (Wajib untuk \`DynamicsProcessing\`) |
| Repository | \`${REPO_SLUG}\` |
| Pembuat | **RAFA** |"

TREE_BLOCK="\`\`\`text
app/src/main/java/
${KOTLIN_TREE}
\`\`\`"

export BADGES_BLOCK SPECS_BLOCK TREE_BLOCK README_FILE

node -e '
const fs = require("fs");
const readmePath = process.env.README_FILE;
let content = fs.readFileSync(readmePath, "utf8");

function replaceSection(name, body) {
  const startTag = `<!-- AUTO-SYNC:${name}:START -->`;
  const endTag = `<!-- AUTO-SYNC:${name}:END -->`;
  const startIdx = content.indexOf(startTag);
  const endIdx = content.indexOf(endTag);
  if (startIdx === -1 || endIdx === -1 || endIdx < startIdx) return;
  const before = content.slice(0, startIdx + startTag.length);
  const after = content.slice(endIdx);
  content = `${before}\n${body}\n${after}`;
}

replaceSection("BADGES", process.env.BADGES_BLOCK);
replaceSection("SPECS", process.env.SPECS_BLOCK);
replaceSection("TREE", process.env.TREE_BLOCK);

fs.writeFileSync(readmePath, content, "utf8");
'

echo "[✓] README.md tersinkronisasi (${APP_ID} v${VERSION_NAME}, code ${VERSION_CODE})."
