#!/usr/bin/env bash
# 从本仓库对应的完整备份归档恢复内置离线题库
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
URL="${BACKUP_ARCHIVE_URL:-https://aka.doubaocdn.com/s/Gug96oQAyi}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
curl -fsSL "$URL" -o "$TMP/backup.tar.gz"
tar -xzf "$TMP/backup.tar.gz" -C "$TMP" ./app/src/main/assets/questions.json
mkdir -p "$ROOT/app/src/main/assets"
cp "$TMP/app/src/main/assets/questions.json" "$ROOT/app/src/main/assets/questions.json"
echo "已恢复 questions.json（$(wc -c < "$ROOT/app/src/main/assets/questions.json") bytes）"
