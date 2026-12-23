#!/usr/bin/env bash
# Faster than run.sh while working: only the logic tests (step 1 of run.sh). Run run.sh once first so
# devcheck/.cache has the compiler. Ends with "ALL PASSED" or the failed checks.
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"; SRC=$HERE/../app/src/main/java/com/critter/prototype; CONTRACT=$HERE/../app/src/main/java/com/critter/contract; CACHE=$HERE/.cache
K=$CACHE/kotlinc-2.3.21/bin/kotlinc; LIB=$CACHE/kotlinc-2.3.21/lib; export JAVA_TOOL_OPTIONS=
rm -rf $CACHE/out_tests
FILES=$(sed -n '/== 1. Logic tests/,/TestFetchKt/p' $HERE/run.sh | grep -o '"\$SRC/[A-Za-z0-9]*\.kt"' | tr -d '"' | sed "s|\$SRC|$SRC|")
$K $FILES $HERE/svgdraw/*.kt $CONTRACT/*.kt $HERE/TestFetch.kt -d $CACHE/out_tests 2>&1 | grep -v "^Picked up\|warning:" | head -30
java -cp $CACHE/out_tests:$LIB/kotlin-stdlib.jar com.critter.prototype.TestFetchKt 2>&1 | grep -v "^Picked up"
