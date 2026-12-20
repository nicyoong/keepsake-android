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
service="$root/deploy/keepsake-backup.service"
timer="$root/deploy/keepsake-backup.timer"
grep -q 'ExecStart=/opt/keepsake/scripts/backup.sh' "$service"
grep -q 'EnvironmentFile=/etc/keepsake/backup.env' "$service"
grep -q 'OnCalendar=' "$timer"
grep -q 'Unit=keepsake-backup.service' "$timer"
sql="$root/deploy/postgres/least_privilege.sql"
grep -q 'CREATE ROLE keepsake_app NOLOGIN' "$sql"
grep -q 'REVOKE UPDATE, DELETE, TRUNCATE ON security_audit_events' "$sql"
grep -q 'GRANT EXECUTE ON FUNCTION purge_security_audit_events' "$sql"
echo "Deploy config tests passed"
