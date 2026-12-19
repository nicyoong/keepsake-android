#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/bin" "$tmp/backup" "$tmp/source" "$tmp/storage"
printf 'PGDMP synthetic dump\n' > "$tmp/backup/database.dump"
printf 'restored document bytes\n' > "$tmp/source/object.bin"
tar -C "$tmp/source" -czf "$tmp/backup/objects.tar.gz" .
printf 'format=backup-v1\n' > "$tmp/backup/manifest.txt"
(cd "$tmp/backup" && sha256sum database.dump objects.tar.gz manifest.txt > checksums.sha256)
cat > "$tmp/bin/pg_restore" <<'EOF'
#!/usr/bin/env bash
printf '%s\n' "$@" > "$(dirname "$0")/restore-args.txt"
EOF
chmod +x "$tmp/bin/pg_restore"

export PATH="$tmp/bin:$PATH"
export DATABASE_URL="postgresql://localhost/keepsake"
export KEEPSAKE_STORAGE_ENCRYPTION_KEY="synthetic-key-value"

bash "$root/scripts/restore.sh" "$tmp/backup" "$tmp/storage" >/dev/null
grep -q -- '--clean' "$tmp/bin/restore-args.txt"
grep -q -- '--if-exists' "$tmp/bin/restore-args.txt"
test "$(cat "$tmp/storage/object.bin")" = "restored document bytes"

printf 'tampered\n' >> "$tmp/backup/database.dump"
if bash "$root/scripts/restore.sh" "$tmp/backup" "$tmp/storage-2" >/dev/null 2>&1; then
    echo "FAIL: tampered dump was accepted"
    exit 1
fi
echo "Restore script tests passed"
