#!/usr/bin/env bash
set -euo pipefail

# Usage: backup.sh <backup-root> <storage-root>
# Required env: DATABASE_URL, KEEPSAKE_STORAGE_ENCRYPTION_KEY.
# Secrets stay in the secret store and are never copied next to the data dump.
root="${1:?backup root is required}"
storage="${2:?storage root is required}"
: "${DATABASE_URL:?DATABASE_URL is required}"
: "${KEEPSAKE_STORAGE_ENCRYPTION_KEY:?storage encryption key is required}"
keep_days="${KEEPSAKE_BACKUP_KEEP_DAYS:-7}"
keep_count="${KEEPSAKE_BACKUP_KEEP_COUNT:-7}"
stamp="${KEEPSAKE_BACKUP_STAMP:-$(date -u +%Y%m%dT%H%M%SZ)}"
dest="$root/$stamp"
mkdir -p "$dest"

if ! command -v pg_dump >/dev/null 2>&1; then
    echo "FAIL: pg_dump is required" >&2
    exit 1
fi

pg_dump --format=custom --no-owner --file "$dest/database.dump" "$DATABASE_URL"
tar -C "$storage" -czf "$dest/objects.tar.gz" .
{
    printf 'format=backup-v1\n'
    printf 'createdAt=%s\n' "$stamp"
    printf 'databaseDump=database.dump\n'
    printf 'objectArchive=objects.tar.gz\n'
} > "$dest/manifest.txt"
(
    cd "$dest"
    sha256sum database.dump objects.tar.gz manifest.txt > checksums.sha256
)

mapfile -t backups < <(find "$root" -mindepth 1 -maxdepth 1 -type d -name '20*' | sort)
count="${#backups[@]}"
if (( count > keep_count )); then
    for old in "${backups[@]:0:count-keep_count}"; do
        rm -rf "$old"
    done
fi
if (( keep_days > 0 )); then
    find "$root" -mindepth 1 -maxdepth 1 -type d -name '20*' -mtime "+$keep_days" -exec rm -rf {} +
fi
echo "Backup created at $dest"
