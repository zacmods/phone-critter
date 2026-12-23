# Canvas generator

Makes the "Looks and Behavior Hunt" design canvas (artifact slug 73c3909d-087e-4d07-a8df-1bac946ced37,
https://claude.ai/artifact/FJ7TXyjovZPHbMJJjiqrht). Gradle ignores this folder.

- engine.js: the shared behaviour engine and drawing helpers each board runs (the JS original of Roam.kt).
- skins.py, skins2.py, skins3.py, skins4.py: the 31 looks as JS drawing code (each skin's "talk" branch is
  the talking face ported into Forms*.kt as face()).
- build.py, build2-4.py: write the boards. They write to ROOT (top of build.py), which was
  /home/claude/canvas/root/project. Download the artifact's files there first (list_files/read_file), or point ROOT elsewhere.
- test.js: runs every skin against a fake canvas to catch errors.

The app's versions of these looks are in app/src/main/java/com/critter/prototype/Forms*.kt; those are the ones that ship.
