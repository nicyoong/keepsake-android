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
KEEPSAKE_CVE_SCANNER="$tmp/fake-scanner" bash "$root/scripts/scan_dependencies.sh" >/dev/null
grep -q '^scan$' "$FAKE_SCANNER_LOG"
grep -q "^$root/backend$" "$FAKE_SCANNER_LOG"
grep -q "^$root/android$" "$FAKE_SCANNER_LOG"
if FAKE_SCANNER_MODE=fail KEEPSAKE_CVE_SCANNER="$tmp/fake-scanner" \
    bash "$root/scripts/scan_dependencies.sh" >/dev/null 2>&1; then
    echo "FAIL: scanner failure was not returned"
    exit 1
fi
if KEEPSAKE_CVE_SCANNER="$tmp/missing" bash "$root/scripts/scan_dependencies.sh" >/dev/null 2>&1; then
    echo "FAIL: missing scanner was not reported"
    exit 1
fi
echo "Dependency CVE scan tests passed"
