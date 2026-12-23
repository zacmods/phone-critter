# devcheck

Claude's checking tools. Not part of the app, and ignored by Gradle and Android Studio.

- `run.sh` downloads the Kotlin compiler and Android's API jar, runs the logic tests, then compiles every source file.
- `TestFetch.kt` holds the logic tests (about 285 checks): fetch requests, photo dates, scam rules, the notification pile, call verdicts, the app check-up, names, timed modes, the crash safety net, and the brain's tools, hand-over rule and answer handling.
- `stubs/` holds stand-in declarations for Jetpack Compose, AndroidX, lifecycle and the brain's engine (LiteRT-LM 0.18.1). They only describe what the app uses, so the code can be type-checked. When new library functions are used, add matching stand-ins here. The LiteRT-LM ones are copied from the real source at its v0.18.1 tag on GitHub; update them if the version changes.
- `faces.sh` draws every face style in every state as SVG pictures, using `FaceSheet.kt` and the app's own `FaceLook.kt`, so Claude can look at them, plus `cheer-<style>.svg`: every face style at each personality's smile. Run `run.sh` once first.
- `dogs.sh` draws the dog in every pose (`poses.svg`) and a storyboard of every kind of visit on a mock A15 home screen (`visit_<Kind>.svg`), using `DogSheet.kt`, the app's own `DogDrawing.kt`, `Visits.kt` and `VisitBody.kt`, and `svgdraw/`: stand-ins for Compose's drawing that really draw, as SVG. Optional arguments: output folder, random seed, frames per storyboard. Turn them into PNGs with `rsvg-convert`. Run `run.sh` once first.
- The Kotlin compiler version is set at the top of `run.sh` and must match the project's.

The real build only happens in Android Studio on Zac's PC.
