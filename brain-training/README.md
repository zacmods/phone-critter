# Brain training kit

Teaches the critter's fetch brain (FunctionGemma 270M) the critter's own 14 actions on your PC's
graphics card, then turns it into `critter-brain-v3.litertlm` for the phone. Runs in Linux on Windows (WSL).
The step-by-step guide for Zac is in the main README.md, under "Training the brain (0.6.3)".

| File | Job |
| --- | --- |
| `run.sh` | Sets everything up and runs the steps below. `bash run.sh`, or `bash run.sh train` / `bash run.sh convert` to redo one part |
| `make_data.py` | Writes the training examples into `data/`, in exactly the layout the phone shows the brain. Also trains the wordings in `critter-my-examples.txt` in the Windows Downloads folder (it makes a starter copy with instructions if there isn't one) |
| `tools.json` | The 14 actions, copied from the app's own tests so the wording matches character for character |
| `brain_check.py` | Reads the brain's answers and scores them the way the app's practice test does |
| `train.py` | Scores Google's base brain, trains it, scores it again, saves it to `output/critter-brain` |
| `convert.py` | Makes `output/critter-brain-v3.litertlm` and copies it to the Windows Downloads folder. Two reading blocks: 256 tokens for the instructions, 32 for requests |

Results go in `output/report.txt` (scores) and `output/run.log` (everything).

**If the app's actions or their wording change** (`brainTools` or `BRAIN_INSTRUCTION` in `BrainTools.kt`),
copy the new tool list into `tools.json` (the app's test run writes it to `critter_tools_v3.json` in the temp
folder), update `make_data.py`, and train again. A brain trained on old wording does worse on new wording.

**The "-v3" in the file name** tells the app the brain was trained on the action list from 0.23: the 9 from
0.8 plus play_music, media_control, flashlight, ringer and do_not_disturb, with the settings page names left
out of open_settings. "-v2" files are the 0.8 list, files with neither the original list. Change the number
when the wording changes again. The app writes the v3 list to `critter_tools_v3.json` in the temp folder.

**Versions.** The app runs LiteRT-LM 0.19.1; the converter here still builds with litert-lm-builder 0.18.1
and litert-torch 0.10.0, which worked first time in 0.6.4. Both write file format version 1, which 0.19.1 reads.
Upgrade the converter only if a later engine needs it.

**Privacy:** the training examples are made up. Nothing from the phone is used, and nothing is uploaded.
The only downloads are the tools and Google's base brain.
