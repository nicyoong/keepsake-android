#!/usr/bin/env bash
set -euo pipefail

# Scan tracked files for common secret formats. Usage: check_secrets.sh [repo-root]
root="${1:-$(cd "$(dirname "$0")/.." && pwd)}"
pattern='(AKIA[0-9A-Z]{16}|-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----|ghp_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{20,}|sk_live_[A-Za-z0-9]{16,}|xox[baprs]-[A-Za-z0-9-]{10,}|AIza[0-9A-Za-z_-]{30,})'
if git -C "$root" grep -nIE "$pattern" -- . ':!docs' ':!*.md' ':!scripts/test_*' 2>/dev/null; then
    echo "FAIL: possible committed secret"
    exit 1
fi
echo "Secret scan passed"
