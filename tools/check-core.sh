#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
kotlinc app/src/main/java/com/rebelmusic/app/Core.kt app/src/main/java/com/rebelmusic/app/AudioCore.kt app/src/main/java/com/rebelmusic/app/RadioCore.kt app/src/main/java/com/rebelmusic/app/ThemeCore.kt app/src/main/java/com/rebelmusic/app/PlayerLayoutCore.kt app/src/main/java/com/rebelmusic/app/PolishCore.kt app/src/main/java/com/rebelmusic/app/SmartCore.kt app/src/main/java/com/rebelmusic/app/PremiumCore.kt tools/CoreChecks.kt -include-runtime -d "$tmp/check.jar"
java -jar "$tmp/check.jar"
