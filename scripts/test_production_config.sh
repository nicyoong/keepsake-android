#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
bash "$root/scripts/check_production_config.sh" >/dev/null
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
printf 'server:\n  port: 8080\n' > "$tmp/bad.yml"
if bash "$root/scripts/check_production_config.sh" "$tmp/bad.yml" >/dev/null 2>&1; then
    echo "FAIL: incomplete production config was accepted"
    exit 1
fi
echo "Production config tests passed"
