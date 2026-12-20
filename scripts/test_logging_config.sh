#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
bash "$root/scripts/check_logging_config.sh" >/dev/null
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
printf '<configuration></configuration>\n' > "$tmp/bad.xml"
if bash "$root/scripts/check_logging_config.sh" "$tmp/bad.xml" >/dev/null 2>&1; then
    echo "FAIL: incomplete logging config was accepted"
    exit 1
fi
echo "Logging config tests passed"
