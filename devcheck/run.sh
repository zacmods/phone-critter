#!/usr/bin/env bash
# Compile-checks the app and runs the logic tests without the Android SDK.
# Used by Claude in its own workspace, which cannot reach Google's Android servers.
# Gradle ignores this folder, so it never affects the real build in Android Studio.
#
#   bash devcheck/run.sh        (run from the project folder, the one holding app/)
#
# Needs Java 17+, curl and unzip. Downloads two things from GitHub into devcheck/.cache:
#   - the Kotlin compiler (same version as the project, set in KOTLIN below)
#   - android.jar for API 35 (from the Sable/android-platforms repo)
# The brain's engine (LiteRT-LM) comes from Google's servers, which this workspace can't reach,
# so it has a hand-written stand-in too: stubs/litertlm.kt, copied from the real 0.19.1 source.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
SRC="$HERE/../app/src/main/java/com/critter/prototype"
CONTRACT="$HERE/../app/src/main/java/com/critter/contract"
CACHE="$HERE/.cache"
KOTLIN=2.3.21
mkdir -p "$CACHE"
export JAVA_TOOL_OPTIONS=

if [ ! -x "$CACHE/kotlinc-$KOTLIN/bin/kotlinc" ]; then
  curl -sSL -o "$CACHE/kotlinc-$KOTLIN.zip" \
    "https://github.com/JetBrains/kotlin/releases/download/v$KOTLIN/kotlin-compiler-$KOTLIN.zip"
  rm -rf "$CACHE/unpack" && mkdir -p "$CACHE/unpack"
  unzip -q -o "$CACHE/kotlinc-$KOTLIN.zip" -d "$CACHE/unpack"
  mv "$CACHE/unpack/kotlinc" "$CACHE/kotlinc-$KOTLIN" && rm -rf "$CACHE/unpack"
fi
if [ ! -s "$CACHE/android-35.jar" ]; then
  curl -sSL -o "$CACHE/android-35.jar" https://raw.githubusercontent.com/Sable/android-platforms/master/android-35/android.jar
fi
K="$CACHE/kotlinc-$KOTLIN/bin/kotlinc"
LIB="$CACHE/kotlinc-$KOTLIN/lib"

echo "== 1. Logic tests (pure Kotlin files only)"
rm -rf "$CACHE/out_tests"
"$K" "$SRC/FetchParser.kt" "$SRC/PhotoDates.kt" "$SRC/Logic.kt" "$SRC/Brought.kt" "$SRC/Ears.kt" "$SRC/Dates.kt" "$SRC/Teach.kt" "$SRC/Character.kt" "$SRC/Guard.kt" \
  "$SRC/BrainTools.kt" "$SRC/Memory.kt" "$SRC/Routines.kt" "$SRC/News.kt" "$SRC/DogLook.kt" "$SRC/Warnings.kt" "$SRC/Talk.kt" "$SRC/FaceLook.kt" "$SRC/Visits.kt" "$SRC/MotionReading.kt" "$SRC/Remember.kt" "$SRC/Personality.kt" "$SRC/Hands.kt" "$SRC/VisitBody.kt" "$SRC/DogDrawing.kt" "$SRC/HomeLayout.kt" "$SRC/Suggest.kt" "$SRC/Pen.kt" "$SRC/Roam.kt" "$SRC/FormKit.kt" "$SRC/Forms.kt" "$SRC/FormsAbstract.kt" "$SRC/FormsAnimals1.kt" "$SRC/FormsAnimals2.kt" "$SRC/FormsAnimals3.kt" "$SRC/Readout.kt" "$HERE"/svgdraw/*.kt "$CONTRACT"/*.kt \
  "$HERE/TestFetch.kt" -d "$CACHE/out_tests"
java -cp "$CACHE/out_tests:$LIB/kotlin-stdlib.jar" com.critter.prototype.TestFetchKt

echo "== 2. Compile every source file"
echo "   Android classes come from the real android.jar. Compose, AndroidX and lifecycle"
echo "   come from hand-written stand-ins in stubs/, so UI code can still hide errors."
rm -rf "$CACHE/out_all"
"$K" -cp "$CACHE/android-35.jar:$LIB/kotlinx-coroutines-core-jvm.jar" "$HERE"/stubs/*.kt "$SRC"/*.kt "$CONTRACT"/*.kt -d "$CACHE/out_all"
echo "== Compiled cleanly"

echo "== 3. The Fetcher helper"
FETCHER="$HERE/../fetcher/src/main/java/com/critter"
# The link between the two apps must be the same file in both.
cmp "$CONTRACT/ReportContract.kt" "$FETCHER/contract/ReportContract.kt" || { echo "STOP: the two ReportContract.kt files differ"; exit 1; }
rm -rf "$CACHE/out_fetcher_tests" "$CACHE/out_fetcher"
"$K" "$FETCHER/fetcher/FetcherLogic.kt" "$FETCHER"/contract/*.kt "$HERE/TestFetcher.kt" -d "$CACHE/out_fetcher_tests"
java -cp "$CACHE/out_fetcher_tests:$LIB/kotlin-stdlib.jar" com.critter.fetcher.TestFetcherKt
"$K" -cp "$CACHE/android-35.jar:$LIB/kotlinx-coroutines-core-jvm.jar" "$HERE"/stubs/*.kt "$FETCHER"/fetcher/*.kt "$FETCHER"/contract/*.kt -d "$CACHE/out_fetcher"
echo "== Fetcher compiled cleanly"
