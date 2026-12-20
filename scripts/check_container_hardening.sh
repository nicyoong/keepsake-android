#!/usr/bin/env bash
set -euo pipefail

# Static checks for the backend container build file.
root="$(cd "$(dirname "$0")/.." && pwd)"
file="${1:-$root/backend/Dockerfile}"
failed=0
if grep -qE '^FROM[[:space:]].*:latest([[:space:]]|$)' "$file"; then
    echo "FAIL: base image uses the latest tag"
    failed=1
fi
if grep -qE '^[[:space:]]*ADD[[:space:]]' "$file"; then
    echo "FAIL: ADD instruction is not allowed"
    failed=1
fi
if ! grep -qE '^USER[[:space:]]+(keepsake|10001)(:|$)' "$file"; then
    echo "FAIL: image does not run as the non root keepsake user"
    failed=1
fi
if ! grep -q '^HEALTHCHECK' "$file"; then
    echo "FAIL: image has no HEALTHCHECK"
    failed=1
fi
if grep -q 'apt-get install' "$file" && ! grep -q 'rm -rf /var/lib/apt/lists' "$file"; then
    echo "FAIL: apt package lists were not removed"
    failed=1
fi
if [ "$failed" -ne 0 ]; then
    exit 1
fi
echo "Container hardening checks passed"
