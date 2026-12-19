#!/usr/bin/env bash
set -euo pipefail

# Usage: restore.sh <backup-dir> <empty-storage-root>
# Required env: DATABASE_URL, KEEPSAKE_STORAGE_ENCRYPTION_KEY.
# The key ring stays in the secret store; restore uses the matching keys from env.
backup="${1:?backup directory is required}"
storage="${2:?storage root is required}"
: "${DATABASE_URL:?DATABASE_URL is required}"
: "${KEEPSAKE_STORAGE_ENCRYPTION_KEY:?storage encryption key is required}"
test -f "$backup/database.dump"
test -f "$backup/objects.tar.gz"
test -f "$backup/checksums.sha256"
if ! command -v pg_restore >/dev/null 2>&1; then
    echo "FAIL: pg_restore is required" >&2
    exit 1
fi
(cd "$backup" && sha256sum -c checksums.sha256 >/dev/null)
if [ -d "$storage" ] && [ -n "$(ls -A "$storage")" ]; then
    echo "FAIL: restore storage root must be empty" >&2
    exit 1
fi
mkdir -p "$storage"
pg_restore --no-owner --clean --if-exists --dbname "$DATABASE_URL" "$backup/database.dump"
tar -C "$storage" -xzf "$backup/objects.tar.gz"
echo "Restore completed from $backup"
