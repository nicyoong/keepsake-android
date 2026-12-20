#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
cat > "$tmp/fake-scanner" <<'EOF'
#!/usr/bin/env bash
printf '%s\n' "$@" > "$FAKE_SCANNER_LOG"
if [ "${FAKE_SCANNER_MODE:-pass}" = "fail" ]; then
    exit 1
fi
EOF
chmod +x "$tmp/fake-scanner"
export FAKE_SCANNER_LOG="$tmp/args.txt"
KEEPSAKE_CONTAINER_SCANNER="$tmp/fake-scanner" \
    bash "$root/scripts/scan_container.sh" "keepsake-server:test" >/dev/null
grep -q '^image$' "$FAKE_SCANNER_LOG"
grep -q '^HIGH,CRITICAL$' "$FAKE_SCANNER_LOG"
grep -q '^keepsake-server:test$' "$FAKE_SCANNER_LOG"
if FAKE_SCANNER_MODE=fail KEEPSAKE_CONTAINER_SCANNER="$tmp/fake-scanner" \
    bash "$root/scripts/scan_container.sh" "keepsake-server:test" >/dev/null 2>&1; then
    echo "FAIL: scanner failure was not returned"
    exit 1
fi
if KEEPSAKE_CONTAINER_SCANNER="$tmp/missing" bash "$root/scripts/scan_container.sh" >/dev/null 2>&1; then
    echo "FAIL: missing scanner was not reported"
    exit 1
fi
echo "Container CVE scan tests passed"
