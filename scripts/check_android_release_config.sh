#!/usr/bin/env bash
set -euo pipefail

# Static checks for external Android signing and version inputs.
file="${1:-$(cd "$(dirname "$0")/.." && pwd)/android/app/build.gradle.kts}"
failed=0
for key in KEEPSAKE_RELEASE_STORE_FILE KEEPSAKE_RELEASE_STORE_PASSWORD \
    KEEPSAKE_RELEASE_KEY_ALIAS KEEPSAKE_RELEASE_KEY_PASSWORD \
    KEEPSAKE_VERSION_CODE KEEPSAKE_VERSION_NAME; do
    if ! grep -q "$key" "$file"; then
        echo "FAIL: missing release input: $key"
        failed=1
    fi
done
if ! grep -q 'isNullOrBlank' "$file"; then
    echo "FAIL: missing blank signing guard"
    failed=1
fi
if ! grep -q 'isMinifyEnabled = true' "$file"; then
    echo "FAIL: release minification is disabled"
    failed=1
fi
if grep -qE 'storePassword = "[^"]+"|keyPassword = "[^"]+"' "$file"; then
    echo "FAIL: hard coded signing password"
    failed=1
fi
root="$(cd "$(dirname "$0")/.." && pwd)"
if ! grep -q 'com.gemalto.jp2' "$root/android/app/proguard-rules.pro"; then
    echo "FAIL: missing PDFBox optional class rule"
    failed=1
fi
if ! grep -q 'tools:ignore="Instantiatable"' "$root/android/app/src/main/AndroidManifest.xml"; then
    echo "FAIL: missing documented lint suppression"
    failed=1
fi
if ! grep -q 'android:icon=' "$root/android/app/src/main/AndroidManifest.xml"; then
    echo "FAIL: missing launcher icon"
    failed=1
fi
if ! grep -q 'cleartextTrafficPermitted="false"' "$root/android/app/src/main/res/xml/network_security_config.xml"; then
    echo "FAIL: release network config allows cleartext"
    failed=1
fi
if [ "$failed" -ne 0 ]; then
    exit 1
fi
echo "Android release config checks passed"
