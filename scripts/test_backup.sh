#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/bin" "$tmp/storage" "$tmp/backups"
printf 'synthetic document data\n' > "$tmp/storage/object.bin"
cat > "$tmp/bin/pg_dump" <<'EOF'
#!/usr/bin/env bash
output=""
while [ "$#" -gt 0 ]; do
    case "$1" in
        --file) output="$2"; shift 2 ;;
        *) shift ;;
    esac
done
printf 'PGDMP synthetic dump\n' > "$output"
EOF
chmod +x "$tmp/bin/pg_dump"

export PATH="$tmp/bin:$PATH"
export DATABASE_URL="postgresql://localhost/keepsake"
export KEEPSAKE_STORAGE_ENCRYPTION_KEY="synthetic-key-value"
export KEEPSAKE_BACKUP_KEEP_COUNT=2
export KEEPSAKE_BACKUP_KEEP_DAYS=0

KEEPSAKE_BACKUP_STAMP=20260101T000000Z bash "$root/scripts/backup.sh" "$tmp/backups" "$tmp/storage" >/dev/null
first="$tmp/backups/20260101T000000Z"
test -f "$first/database.dump" && test -f "$first/objects.tar.gz" && test -f "$first/checksums.sha256"
(cd "$first" && sha256sum -c checksums.sha256 >/dev/null)
tar -tzf "$first/objects.tar.gz" | grep -q 'object.bin'
if grep -R "synthetic-key-value" "$first" >/dev/null; then
    echo "FAIL: secret copied into backup"
    exit 1
fi

KEEPSAKE_BACKUP_STAMP=20260102T000000Z bash "$root/scripts/backup.sh" "$tmp/backups" "$tmp/storage" >/dev/null
KEEPSAKE_BACKUP_STAMP=20260103T000000Z bash "$root/scripts/backup.sh" "$tmp/backups" "$tmp/storage" >/dev/null
test ! -e "$tmp/backups/20260101T000000Z"
test -d "$tmp/backups/20260102T000000Z"
test -d "$tmp/backups/20260103T000000Z"
echo "Backup script tests passed"
