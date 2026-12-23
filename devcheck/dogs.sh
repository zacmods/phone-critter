#!/usr/bin/env bash
# Draws the dog in every pose, and a storyboard of every kind of visit on a mock home screen, as SVG
# pictures (DogSheet.kt), for checking by eye. Used by Claude in its own workspace; run
# devcheck/run.sh once first so the compiler is there.
#
#   bash devcheck/dogs.sh [output folder] [seed] [frames] [dog|cat|fox]      (from the project folder)
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
SRC="$HERE/../app/src/main/java/com/critter/prototype"
CACHE="$HERE/.cache"
K="$CACHE/kotlinc-2.3.21/bin/kotlinc"
LIB="$CACHE/kotlinc-2.3.21/lib"
OUT="${1:-$CACHE/dogs}"
export JAVA_TOOL_OPTIONS=
rm -rf "$CACHE/out_dogs"
"$K" "$HERE"/svgdraw/*.kt "$SRC/DogLook.kt" "$SRC/Visits.kt" "$SRC/VisitBody.kt" "$SRC/DogDrawing.kt" "$HERE/DogSheet.kt" \
  -d "$CACHE/out_dogs" 2>&1 | grep -v "^warning" || true
java -cp "$CACHE/out_dogs:$LIB/kotlin-stdlib.jar" com.critter.dogsheet.DogSheetKt "$OUT" "${2:-3}" "${3:-8}" "${4:-dog}"
