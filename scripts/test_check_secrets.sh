#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/repo"
git -C "$tmp/repo" init -q
git -C "$tmp/repo" config user.email test@example.com
git -C "$tmp/repo" config user.name Test
printf 'fun main() = println("ok")\n' > "$tmp/repo/source.kt"
git -C "$tmp/repo" add source.kt
git -C "$tmp/repo" commit -q -m "clean"
bash "$root/scripts/check_secrets.sh" "$tmp/repo" >/dev/null

printf 'export AWS_ACCESS_KEY_ID=AKIA%s\n' 'ABCDEFGHIJKLMNOP' > "$tmp/repo/leak.env"
git -C "$tmp/repo" add leak.env
git -C "$tmp/repo" commit -q -m "leak"
if bash "$root/scripts/check_secrets.sh" "$tmp/repo" >/dev/null 2>&1; then
    echo "FAIL: secret pattern was not detected"
    exit 1
fi
printf '%s%s\n' '-----BEGIN ' 'PRIVATE KEY-----' > "$tmp/repo/key.txt"
git -C "$tmp/repo" add key.txt
git -C "$tmp/repo" commit -q -m "key"
if bash "$root/scripts/check_secrets.sh" "$tmp/repo" >/dev/null 2>&1; then
    echo "FAIL: private key was not detected"
    exit 1
fi
echo "Secret scan tests passed"
