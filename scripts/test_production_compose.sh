#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
bash "$root/scripts/check_production_compose.sh" >/dev/null
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
cat > "$tmp/bad.yml" <<'EOF'
services:
  postgres:
    ports:
      - "5432:5432"
  backend:
    environment:
      SPRING_PROFILES_ACTIVE: local
      DATABASE_PASSWORD: ${DATABASE_PASSWORD:-keepsake}
EOF
if bash "$root/scripts/check_production_compose.sh" "$tmp/bad.yml" >/dev/null 2>&1; then
    echo "FAIL: unsafe production compose was accepted"
    exit 1
fi
echo "Production compose tests passed"
