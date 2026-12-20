#!/usr/bin/env bash
set -euo pipefail

# Static checks for the production compose file. No containers are started here.
file="${1:-$(cd "$(dirname "$0")/.." && pwd)/deploy/docker-compose.prod.yml}"
failed=0
check() {
    if ! grep -qF "$1" "$file"; then
        echo "FAIL: missing production compose setting: $1"
        failed=1
    fi
}
check "SPRING_PROFILES_ACTIVE: prod"
check "127.0.0.1:"
check "keepsake_objects:/var/lib/keepsake/objects"
check "/api/v1/health/ready"
check "env_file:"
check "limits:"
check "postgres_data:/var/lib/postgresql/data"
if grep -qE '^[[:space:]]*-[[:space:]]*"[0-9.]*5432:5432"' "$file"; then
    echo "FAIL: PostgreSQL port is published"
    failed=1
fi
if grep -q 'PASSWORD:-' "$file" || grep -q 'SECRET:-' "$file"; then
    echo "FAIL: development default secret in production compose"
    failed=1
fi
if [ "$failed" -ne 0 ]; then
    exit 1
fi
echo "Production compose checks passed"
