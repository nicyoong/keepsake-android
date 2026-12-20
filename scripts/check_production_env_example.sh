#!/usr/bin/env bash
set -euo pipefail

# Ensure the production environment template lists secrets without values.
file="${1:-$(cd "$(dirname "$0")/.." && pwd)/deploy/keepsake.env.example}"
failed=0
for key in \
    POSTGRES_DB POSTGRES_USER POSTGRES_PASSWORD DATABASE_USER DATABASE_PASSWORD \
    KEEPSAKE_JWT_SECRET KEEPSAKE_SYNC_CURSOR_SECRET KEEPSAKE_STORAGE_ENCRYPTION_KEY \
    KEEPSAKE_SCANNER_HOST KEEPSAKE_ALLOWED_ORIGINS; do
    if ! grep -q "^${key}=" "$file"; then
        echo "FAIL: missing environment key: $key"
        failed=1
    fi
done
for key in POSTGRES_PASSWORD DATABASE_PASSWORD KEEPSAKE_JWT_SECRET \
    KEEPSAKE_SYNC_CURSOR_SECRET KEEPSAKE_STORAGE_ENCRYPTION_KEY; do
    if grep -qE "^${key}=.+" "$file"; then
        echo "FAIL: secret value is present for ${key}"
        failed=1
    fi
done
if [ "$failed" -ne 0 ]; then
    exit 1
fi
echo "Production environment example checks passed"
