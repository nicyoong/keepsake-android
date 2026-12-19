#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
nginx="$root/deploy/nginx.conf"
waf="$root/deploy/waf/keepsake.conf"
pg="$root/deploy/postgresql.conf"

grep -q 'listen 443 ssl' "$nginx"
grep -q 'ssl_protocols TLSv1.2 TLSv1.3;' "$nginx"
grep -q 'return 301 https://' "$nginx"
grep -q 'Strict-Transport-Security' "$nginx"
grep -q 'modsecurity on;' "$nginx"
grep -q 'modsecurity_rules_file' "$nginx"
grep -q 'limit_req zone=' "$nginx"
if grep -qE 'ssl_protocols.*(SSLv3|TLSv1([^.]|$)|TLSv1\.1)' "$nginx"; then
    echo "FAIL: weak TLS protocol enabled"
    exit 1
fi
grep -q 'SecRuleEngine On' "$waf"
grep -q 'SecRequestBodyLimit' "$waf"
grep -q 'wal_level = replica' "$pg"
grep -q 'archive_mode = on' "$pg"
grep -q 'archive_command' "$pg"
grep -q 'restore_command' "$pg"
echo "Deploy config tests passed"
