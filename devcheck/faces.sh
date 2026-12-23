#!/usr/bin/env bash
# Draws every face style in every state as SVG pictures (FaceSheet.kt), for checking by eye.
# Used by Claude in its own workspace; run devcheck/run.sh once first so the compiler is there.
#
#   bash devcheck/faces.sh [output folder]      (from the project folder)
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
SRC="$HERE/../app/src/main/java/com/critter/prototype"
CACHE="$HERE/.cache"
K="$CACHE/kotlinc-2.3.21/bin/kotlinc"
LIB="$CACHE/kotlinc-2.3.21/lib"
OUT="${1:-$CACHE/faces}"
export JAVA_TOOL_OPTIONS=
rm -rf "$CACHE/out_faces"
"$K" "$SRC/FaceLook.kt" "$SRC/Personality.kt" "$SRC/Visits.kt" "$SRC/DogLook.kt" "$HERE/FaceSheet.kt" -d "$CACHE/out_faces" 2>&1 | grep -v "^warning" || true
java -cp "$CACHE/out_faces:$LIB/kotlin-stdlib.jar" com.critter.facesheet.FaceSheetKt "$OUT"
