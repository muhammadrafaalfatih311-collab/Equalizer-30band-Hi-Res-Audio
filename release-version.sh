#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

LEVEL="patch"
DRY_RUN=false
for arg in "$@"; do
  case "$arg" in
    patch|minor|major) LEVEL="$arg" ;;
    --dry-run) DRY_RUN=true ;;
    *)
      echo "Usage: $0 [patch|minor|major] [--dry-run]" >&2
      exit 2
      ;;
  esac
done

command -v python3 >/dev/null 2>&1 || {
  echo "[!] Python 3 is required to update the release version." >&2
  exit 1
}
if [[ "$DRY_RUN" == false ]] && ! command -v node >/dev/null 2>&1; then
  echo "[!] Node.js is required to synchronize README.md." >&2
  exit 1
fi

python3 - "$LEVEL" "$DRY_RUN" <<'PY'
import os
import re
import stat
import sys
import tempfile
from pathlib import Path

gradle_file = Path("app/build.gradle.kts")
level = sys.argv[1]
dry_run = sys.argv[2] == "true"
content = gradle_file.read_text(encoding="utf-8")

code_pattern = re.compile(r"(?m)^(?P<prefix>[ \t]*versionCode[ \t]*=[ \t]*)(?P<value>\d+)[ \t]*$")
name_pattern = re.compile(
    r'(?m)^(?P<prefix>[ \t]*versionName[ \t]*=[ \t]*")'
    r'(?P<value>\d+\.\d+\.\d+)'
    r'"[ \t]*$'
)
code_matches = list(code_pattern.finditer(content))
name_matches = list(name_pattern.finditer(content))
if len(code_matches) != 1 or len(name_matches) != 1:
    raise SystemExit("[!] Expected exactly one numeric versionCode and semantic versionName.")

old_code = int(code_matches[0].group("value"))
old_version = name_matches[0].group("value")
major, minor, patch = map(int, old_version.split("."))
if level == "major":
    major, minor, patch = major + 1, 0, 0
elif level == "minor":
    major, minor, patch = major, minor + 1, 0
else:
    major, minor, patch = major, minor, patch + 1

new_code = old_code + 1
new_version = f"{major}.{minor}.{patch}"
updated = code_pattern.sub(
    lambda match: match.group("prefix") + str(new_code), content, count=1
)
updated = name_pattern.sub(
    lambda match: match.group("prefix") + new_version + '"',
    updated,
    count=1,
)

print(f"Release version: {old_version} (code {old_code}) -> {new_version} (code {new_code})")
if dry_run:
    print("[i] Dry run; no files changed.")
    raise SystemExit(0)

mode = stat.S_IMODE(gradle_file.stat().st_mode)
fd, temp_name = tempfile.mkstemp(prefix=".build.gradle.", dir=str(gradle_file.parent))
try:
    with os.fdopen(fd, "w", encoding="utf-8", newline="") as output:
        output.write(updated)
    os.chmod(temp_name, mode)
    os.replace(temp_name, gradle_file)
except BaseException:
    if os.path.exists(temp_name):
        os.unlink(temp_name)
    raise
PY

if [[ "$DRY_RUN" == false ]]; then
  bash sync-readme.sh
fi
