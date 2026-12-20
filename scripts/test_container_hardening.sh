#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
bash "$root/scripts/check_container_hardening.sh" >/dev/null
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
cat > "$tmp/root.Dockerfile" <<'EOF'
FROM eclipse-temurin:21-jre
RUN echo app
EOF
if bash "$root/scripts/check_container_hardening.sh" "$tmp/root.Dockerfile" >/dev/null 2>&1; then
    echo "FAIL: root user image was accepted"
    exit 1
fi
cat > "$tmp/latest.Dockerfile" <<'EOF'
FROM eclipse-temurin:latest
ADD app.jar /app/app.jar
USER keepsake
EOF
if bash "$root/scripts/check_container_hardening.sh" "$tmp/latest.Dockerfile" >/dev/null 2>&1; then
    echo "FAIL: latest tag or ADD was accepted"
    exit 1
fi
echo "Container hardening tests passed"
