#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

echo "== Maven package (QuestRooms-fat.jar) =="
mvn -q clean package -DskipTests

DIST="$ROOT/dist"
mkdir -p "$DIST/javafx-lib"

cp "$ROOT/target/QuestRooms-fat.jar" "$DIST/QuestRooms.jar"
cp "$ROOT/target/javafx-lib/"*.jar "$DIST/javafx-lib/"

chmod +x "$DIST/start.sh" 2>/dev/null || true

echo "== Готово: $DIST =="
ls -la "$DIST"
