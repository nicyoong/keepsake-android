#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
bash "$root/scripts/check_production_env_example.sh" >/dev/null
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
printf 'POSTGRES_DB=keepsake\nKEEPSAKE_JWT_SECRET=real-secret\n' > "$tmp/bad.env"
if bash "$root/scripts/check_production_env_example.sh" "$tmp/bad.env" >/dev/null 2>&1; then
    echo "FAIL: incomplete or secret filled template was accepted"
    exit 1
fi
echo "Production environment example tests passed"
