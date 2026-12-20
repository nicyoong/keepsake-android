#!/usr/bin/env bash
set -euo pipefail

# Scan a built container image for high and critical CVEs.
# Scanner command: KEEPSAKE_CONTAINER_SCANNER (default: trivy).
image="${1:-keepsake-server:local}"
scanner="${KEEPSAKE_CONTAINER_SCANNER:-trivy}"
if ! command -v "$scanner" >/dev/null 2>&1; then
    echo "FAIL: container scanner '$scanner' not found" >&2
    exit 2
fi
if ! "$scanner" image --exit-code 1 --severity HIGH,CRITICAL "$image"; then
    echo "FAIL: container scanner reported high or critical findings" >&2
    exit 1
fi
echo "Container CVE scan passed"
