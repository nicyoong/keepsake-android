#!/usr/bin/env bash
set -euo pipefail

# Check required operational log fields and log rotation in the backend config.
file="${1:-$(cd "$(dirname "$0")/.." && pwd)/backend/server/app/src/main/resources/logback-spring.xml}"
failed=0
for field in service correlationId traceId operation outcome; do
    if ! grep -q "$field" "$file"; then
        echo "FAIL: missing log field: $field"
        failed=1
    fi
done
for setting in RollingFileAppender SizeAndTimeBasedRollingPolicy maxFileSize maxHistory totalSizeCap; do
    if ! grep -q "$setting" "$file"; then
        echo "FAIL: missing log rotation setting: $setting"
        failed=1
    fi
done
if [ "$failed" -ne 0 ]; then
    exit 1
fi
echo "Logging config checks passed"
