# Phone Critter: handoff

Written Dec 23, 2026, at version 0.27.5, for the move to a new conversation in Zac's other Claude account (the one connected to the right GitHub account). The new conversation can't see the old one or open its Claude artifacts, so this file, `README.md` and `docs/concept-doc.md` carry everything it needs.

## Opening message for the new conversation

Attach `Critter-0.27.5-handoff.zip` and paste:

> We're continuing Phone Critter, moved from another account. Read HANDOFF.md, then docs/concept-doc.md (its Handoff section especially) and the "New in" section at the top of README.md, all in the attached zip. First job: put the code on GitHub with a GitHub Actions build, as HANDOFF.md describes. Then we'll pick the next capability.

## What this is

Phone Critter is an Android home screen app (a launcher) in which a small creature lives on the phone. It roams the home screen in one of 31 drawn bodies, talks through a face, and does things when asked: timers, alarms, music, the flashlight, the ringer, Do Not Disturb, texts and calls (with a 5-second cancel), and "remember that...". It brings your notifications and warns about scams. A small AI model trained for the critter (brain v3, about 270M parameters, LiteRT-LM) runs on the phone and works out requests the rules don't understand. Everything stays on the phone; a separate optional app, the Fetcher, gets weather and news. The full idea, decisions and history are in `docs/concept-doc.md`.

## Working rules

- Zac makes the product decisions; Claude writes all the code. Claude leads, but asks before big changes of direction.
- Never use Zac's Note 10+: it holds his authenticator. Test on the Galaxy A15 or the emulator.
- The Galaxy A15 isn't Zac's: its owner uses it every day. Everyday screens are written for them; tools for testing a build go on Controls → For testing.
- Prefer free tools. Give exact steps. Don't say "companion" in marketing.

## GitHub (done Dec 23, 2026)

The code is at https://github.com/zacmods/phone-critter (public: the connected account's usage terms need that; Zac would rather it were private, and may move it to his zacsup account later with GitHub's Transfer ownership). `.github/workflows/build.yml` runs on each push: builds both debug APKs on JDK 17 and attaches them to the run (Actions → the run → Artifacts), and runs devcheck. The first run passed both on the first try (about 3 minutes).

- **Signing.** With a repository secret `DEBUG_KEYSTORE_BASE64` (Zac's Android Studio `debug.keystore`, base64), the APKs are signed with his key and install over Android Studio builds. Without it, each run uses a new random key.
  - Until 0.30.1 the key was put in `~/.android`, which GitHub's build ignored: v0.28 and v0.30 carry throwaway keys and gave "App not installed" on the A15 (Dec 24, 2026). Don't install them. Since 0.30.1 the build is pointed at the key (`CRITTER_DEBUG_KEYSTORE`), the workflow refuses to release unless both APKs carry it, and the Release notes give its fingerprint: SHA-256 A9213EF4…8CB3, made Nov 9, 2026. Check a Release's APK yourself before telling Zac it's ready.
- **Tags and Releases.** Claude's session can push branches but not tags (403). So the build makes them: the first successful build of a new versionName on main, signed with the shared key, makes tag `v<version>` and a Release with both APKs.
- **Each version** is now one commit pushed to main; Zac downloads the APKs from its Release. Keep sending a zip too until he says otherwise.
- **0.28 (Ears)** was the first version made this way (Dec 23, 2026). Zac chose Ears as the next capability, then said "continue as you see fit".
- **The `next` branch** holds versions Zac hasn't asked for yet (from Dec 24, 2026). Claude's session can push only to main (other branches and tags get 403), and main makes a Release, so `next` stays in Claude's workspace until Zac asks; then it's merged into main and pushed, and GitHub builds it for the first time. On Dec 24 the A15 had 0.27.5 installed, and Zac asked for the next update "tomorrow, or whenever the earliest is", with work prepared ahead and kept until then. 0.29 and 0.30 were kept there, then released together as v0.30 on Dec 24, 2026, when Zac was ready to update. After 0.30.2 (Dec 24) the owner is using it; `next` has 0.31 (character) waiting.

What follows is the plan this section replaced, kept for the record.

1. Zac creates an empty private repository on the connected GitHub account. The name is his choice, `phone-critter` say.
2. Commit this folder as it is. `.gitignore` already leaves out `devcheck/.cache` (a large download cache), `brain-training/data` and `brain-training/output` (training data and models), build output, APKs and brain files (`*.litertlm`). Brain files never go in the repo: they're copied onto the phone by hand (see the concept doc).
3. Add a GitHub Actions workflow that runs on each push: set up JDK 17, run `./gradlew assembleDebug` for the app and the Fetcher (`:app` and `:fetcher`), and upload both APKs as build artifacts. Debug signing is fine for now. This is the first time the real Gradle build runs outside Zac's PC, so expect to fix a thing or two.
4. Optionally, run `bash devcheck/run.sh` in the workflow as well (it needs network access to fill its cache on the first run).
5. From then on, each version is a commit (and a tag, `v0.27.6` say), and Zac can download the APK from the Actions run instead of building in Android Studio. Keep sending a zip too until he says otherwise.

## How each version is made

1. Write the code, then run `bash devcheck/run.sh` from the project folder. It must end with "ALL PASSED", "Compiled cleanly", "FETCHER: ALL PASSED" and "Fetcher compiled cleanly". While working, `devcheck/quick-logic.sh` and `devcheck/quick-compile.sh` are faster (run run.sh once first, to fill the cache). devcheck compiles the app against stand-ins for Compose (`devcheck/stubs`), so a new Compose call may need a stand-in added there. `bash devcheck/forms.sh <folder> <seed>` draws every body as SVG pictures to check by eye; glows are drawn as Android draws them.
2. README.md: a "New in x" section on top with why, what changed, test steps, "What I'm unsure of", "What to send Claude" and "How it works"; the previous "New in" becomes "From x".
3. Bump `PROTOTYPE_VERSION` in MainActivity.kt and versionCode/versionName in app/build.gradle.kts (0.27.5 is versionCode 42).
4. Zip the Critter folder, leaving out devcheck/.cache, brain-training/data and brain-training/output, as Critter-<version>.zip, and send it.
5. In `docs/concept-doc.md`: a row in the Build status table and a line in the status paragraph above it.

## Where things are

- `app/src/main/java/com/critter/prototype/`:
  - `Roam.kt` (the behaviour engine) and `RoamView.kt` (runs it on the home screen).
  - `Pen.kt` (a canvas-like drawing layer), `FormKit.kt`, `Forms.kt` and `FormsAbstract.kt`, `FormsAnimals1-3.kt` (the 31 bodies).
  - `MainActivity.kt` (home screen), `ControlsPanel.kt` (Controls and its screens), `FetchPanel.kt` (the ask panel), `BrainModel.kt` and `BrainTools.kt` (the brain), `CritterBrain.kt` (settings and state).
  - The testing readout: `Readout.kt`, `ReadoutKeeper.kt`, `ReadoutPanel.kt`, `SmoothnessTour.kt`, `StopRecords.kt`.
- `fetcher/`: the Fetcher helper app.
- `brain-training/`: the training kit for the small brain, run by Zac on his RTX 3090 in WSL (see its README).
- `devcheck/`: the checks above.
- `design/canvas-gen/`: the generator of the "Looks and Behavior Hunt" design canvas. The canvas itself, and the face concepts canvas, were Claude artifacts in the first account; the generator can rebuild the first.
- `docs/concept-doc.md` (the concept doc) and `docs/Critter_Visual_Direction.md` (the visual direction).

## Where things stand (Dec 23, 2026)

- **0.27.5** is the latest. It's waiting for the A15: "Why it stopped" (Android's records of the app stopping) and a smoothness tour, both on Controls → For testing, then Copy the numbers. Look at Jellyfish and Kitsune too: they glow by fainter strokes now instead of blurs.
- **Battery is settled:** about 2 to 5% an hour on the critter's screen, against 7 to 10% for other apps with the screen on.
- **Android stops the app often:** it started 101 times in five and a half days, even with its battery set to Unrestricted. 0.27.5's "Why it stopped" should say why.
- **Smoothness:** at the A15's 90 Hz, Abyss and Will-o'-the-wisp keep 97 to 99% of the screen's pace. Before 0.27.5, Dragon kept 84%, Kitsune 71% and Jellyfish 68%. What makes a body slow is how much of the screen its glows cover, not how many glows it has; devcheck now fails a body whose glows cover over 8% of a screen.
- **The brain:** brain v3, 15 of 15 practice requests on the A15 at 0.7 to 0.8 s each, on the processor (the graphics chip gives garbled answers there). The brain's safety net hasn't fired since 0.27.4 (no "Last stop" line).

## What's next

Proposed Dec 23, 2026; Zac hasn't chosen yet:

1. **GitHub** (above).
2. **0.27.5's results:** make the least smooth bodies cheaper to draw, and deal with whatever stops the app.
3. **Capabilities:**
   - Ears: follow-ups and people ("Dad just texted" → "What did he say?" → "Tell him sounds good"; "let me know when Mom texts").
   - New hands for reminders, lists and the calendar, with a brain v4 training round.
   - Teaching ("when I say goodnight, turn on Do Not Disturb and set an alarm for 7").
   - Memory that knows when and matches by meaning.
   - It's worth asking the A15's owner what they wish it did.
4. **Look and feel, later:** the critter becomes the face; 6 to 10 favourite bodies polished; it reacts to the phone; the drag-anywhere ask bar.
5. **Further off:** the talking brain (Gemma 4 E2B) on a phone with about 6 GB of memory, and a Play Store test release.
