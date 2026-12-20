#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
bash "$root/scripts/check_android_release_config.sh" >/dev/null
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
printf 'buildTypes {\n  release { isMinifyEnabled = false }\n}\n' > "$tmp/bad.kts"
if bash "$root/scripts/check_android_release_config.sh" "$tmp/bad.kts" >/dev/null 2>&1; then
    echo "FAIL: incomplete release config was accepted"
    exit 1
fi
echo "Android release config tests passed"
