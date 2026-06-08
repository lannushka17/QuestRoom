#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

if ! command -v java >/dev/null 2>&1; then
  echo "Java не знайдено. Встановіть Java 21+: https://adoptium.net/"
  exit 1
fi

exec java \
  --module-path "$ROOT/javafx-lib" \
  --add-modules javafx.controls,javafx.fxml \
  -jar "$ROOT/QuestRooms.jar" "$@"
