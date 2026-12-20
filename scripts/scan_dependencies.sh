#!/usr/bin/env bash
set -euo pipefail

# Run a CVE scanner over the backend and Android Gradle projects.
# Scanner command: KEEPSAKE_CVE_SCANNER (default: osv-scanner).
root="${1:-$(cd "$(dirname "$0")/.." && pwd)}"
scanner="${KEEPSAKE_CVE_SCANNER:-osv-scanner}"
if ! command -v "$scanner" >/dev/null 2>&1; then
    echo "FAIL: CVE scanner '$scanner' not found" >&2
    exit 2
fi
if ! "$scanner" scan source -r "$root/backend" -r "$root/android"; then
    echo "FAIL: dependency CVE scanner reported findings" >&2
    exit 1
fi
echo "Dependency CVE scan passed"
