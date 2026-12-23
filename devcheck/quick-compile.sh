#!/usr/bin/env bash
# Faster than run.sh while working: compiles every app source against the stand-ins and prints only errors.
# Run run.sh once first so devcheck/.cache has the compiler. Ends with DONE.
HERE="$(cd "$(dirname "$0")" && pwd)"; SRC=$HERE/../app/src/main/java/com/critter/prototype; CONTRACT=$HERE/../app/src/main/java/com/critter/contract; CACHE=$HERE/.cache
K=$CACHE/kotlinc-2.3.21/bin/kotlinc; LIB=$CACHE/kotlinc-2.3.21/lib; export JAVA_TOOL_OPTIONS=
rm -rf $CACHE/out_all
$K -cp "$CACHE/android-35.jar:$LIB/kotlinx-coroutines-core-jvm.jar" $HERE/stubs/*.kt $SRC/*.kt $CONTRACT/*.kt -d $CACHE/out_all 2>&1 | grep -v "^Picked up" | grep -v "^warning" | grep -B1 -A3 "error:" | head -80
echo DONE
