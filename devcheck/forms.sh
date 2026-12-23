#!/usr/bin/env bash
# Draws every form (Forms*.kt) moving, looking and asleep, as SVG sheets (FormSheet.kt), for checking by
# eye. Used by Claude in its own workspace; run devcheck/run.sh once first so the compiler is there.
#
#   bash devcheck/forms.sh [output folder] [seed]      (from the project folder)
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
SRC="$HERE/../app/src/main/java/com/critter/prototype"
CACHE="$HERE/.cache"
K="$CACHE/kotlinc-2.3.21/bin/kotlinc"
LIB="$CACHE/kotlinc-2.3.21/lib"
OUT="${1:-$CACHE/forms}"
export JAVA_TOOL_OPTIONS=
rm -rf "$CACHE/out_forms"
# The same pure files the logic tests compile (run.sh step 1), plus the sheet.
FILES=$(sed -n '/== 1. Logic tests/,/TestFetchKt/p' "$HERE/run.sh" | grep -o '"\$SRC/[A-Za-z0-9]*\.kt"' | tr -d '"' | sed "s|\$SRC|$SRC|")
"$K" $FILES "$HERE"/svgdraw/*.kt "$HERE/../app/src/main/java/com/critter/contract"/*.kt "$HERE/FormSheet.kt" \
  -d "$CACHE/out_forms" 2>&1 | grep -v "^warning" || true
java -cp "$CACHE/out_forms:$LIB/kotlin-stdlib.jar" com.critter.formsheet.FormSheetKt "$OUT" "${2:-5}"
