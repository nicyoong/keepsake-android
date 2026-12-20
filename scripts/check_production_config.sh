#!/usr/bin/env bash
set -euo pipefail

# Static production settings checks for the backend application config.
file="${1:-$(cd "$(dirname "$0")/.." && pwd)/backend/server/app/src/main/resources/application.yml}"
failed=0
for pattern in \
    'shutdown: graceful' \
    'timeout-per-shutdown-phase: 20s' \
    'show-details: never' \
    'show-components: never' \
    'connection-timeout: 5000' \
    'validation-timeout: 3000' \
    'max-lifetime: 1800000' \
    'leak-detection-threshold: 20000'; do
    if ! grep -qF "$pattern" "$file"; then
        echo "FAIL: missing production setting: $pattern"
        failed=1
    fi
done
if [ "$failed" -ne 0 ]; then
    exit 1
fi
echo "Production config checks passed"
