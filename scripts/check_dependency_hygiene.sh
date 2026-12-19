#!/usr/bin/env bash
set -euo pipefail

# Supply chain hygiene checks that run without network access.
root="$(cd "$(dirname "$0")/.." && pwd)"
failed=0

while IFS= read -r file; do
    if grep -nE '(-SNAPSHOT|"[0-9][^"]*\+"|version[[:space:]]*=[[:space:]]*"[^"]*\+")' "$file"; then
        echo "FAIL: snapshot or dynamic version in ${file#"$root"/}"
        failed=1
    fi
done < <(find "$root/android" "$root/backend" -maxdepth 3 \
    \( -name '*.gradle.kts' -o -name 'libs.versions.toml' \) -not -path '*/build/*')

if grep -rnE 'maven[[:space:]]*\{[^}]*url[[:space:]]*=?[[:space:]]*"http://|maven\("http://' \
    "$root/android/build.gradle.kts" "$root/android/settings.gradle.kts" \
    "$root/backend/build.gradle.kts" "$root/backend/settings.gradle.kts" 2>/dev/null; then
    echo "FAIL: insecure http Maven repository"
    failed=1
fi

if git -C "$root" grep -nIE '(AKIA[0-9A-Z]{16}|-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----|ghp_[A-Za-z0-9]{30,})' \
    -- . ':!docs' ':!*.md' ':!tools' 2>/dev/null; then
    echo "FAIL: possible committed secret"
    failed=1
fi

if [ "$failed" -ne 0 ]; then
    exit 1
fi
echo "Dependency hygiene checks passed"
