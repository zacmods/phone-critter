#!/usr/bin/env python3
"""Turns the trained brain (output/critter-brain) into a file the phone can run.

Uses Google's converter (litert-torch). The brain is squeezed to 8-bit numbers, the way
Google's own phone brains are, which makes the file about a quarter of the size.
The result is output/critter-brain-v3.litertlm, and a copy goes to your Windows Downloads folder.
The "-v3" tells the app this brain learned the action list from 0.23 (with music, the flashlight, the
ringer and Do Not Disturb). Don't rename it.

Run it through run.sh. Takes a few minutes and uses only the processor, not the graphics card.
"""
import glob
import json
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
MODEL_DIR = os.path.join(HERE, "output", "critter-brain")
CONVERT_DIR = os.path.join(HERE, "output", "converted")
RESULT = os.path.join(HERE, "output", "critter-brain-v3.litertlm")

# The labels the phone's engine reads. The same ones Google's Mobile Actions notebook uses:
# start with token 2, stop at the end of a turn or right after an action, and treat it as
# FunctionGemma so it gets FunctionGemma's prompt layout and action reader.
METADATA = """start_token: {
  token_ids: {
    ids: [ 2 ]
  }
}
stop_tokens: {
  token_str: "<end_of_turn>"
}
stop_tokens: {
  token_str: "<start_function_response>"
}
llm_model_type: {
  function_gemma: {}
}
max_num_tokens: %d
"""


def longest_example_tokens():
    from transformers import AutoTokenizer

    tokenizer = AutoTokenizer.from_pretrained(MODEL_DIR)
    longest = 0
    for name in ("train.jsonl", "eval.jsonl"):
        with open(os.path.join(HERE, "data", name), encoding="utf-8") as f:
            for line in f:
                r = json.loads(line)
                longest = max(longest, len(tokenizer(r["prompt"] + r["completion"])["input_ids"]))
    return longest


def windows_downloads():
    """The Windows Downloads folder, seen from Linux, if it can be found."""
    user = os.environ.get("CRITTER_WINDOWS_USER", "phonebook")
    candidates = [f"/mnt/c/Users/{user}/Downloads"] + glob.glob("/mnt/c/Users/*/Downloads")
    for path in candidates:
        if os.path.isdir(path) and os.access(path, os.W_OK):
            return path
    return None


def main():
    if not os.path.isdir(MODEL_DIR):
        print("STOP: there's no trained brain yet. Run the training step first.")
        sys.exit(1)

    longest = longest_example_tokens()
    # Room for the longest request plus its answer, in steps the engine likes.
    cache_length = 1024 if longest <= 960 else 1536
    print(f"Longest example: {longest} tokens, so the brain gets room for {cache_length}", flush=True)

    os.makedirs(CONVERT_DIR, exist_ok=True)
    metadata_path = os.path.join(CONVERT_DIR, "function_gemma_metadata.textproto")
    with open(metadata_path, "w") as f:
        f.write(METADATA % cache_length)

    from litert_torch.generative.export_hf import export as hf_export

    hf_export.export(
        model=MODEL_DIR,
        output_dir=CONVERT_DIR,
        # The brain reads text in blocks of a fixed size. 256 is for the instructions and actions,
        # read once when it wakes. 32 is for a request itself (usually 15 to 30 tokens); with only
        # 256, a short request would cost as much as 256 tokens of reading.
        prefill_lengths=[32, 256],
        cache_length=cache_length,
        quantization_recipe="dynamic_wi8_afp32",
        bundle_litert_lm=True,
        litert_lm_llm_metadata_override=metadata_path,
    )

    made = os.path.join(CONVERT_DIR, "model.litertlm")
    if not os.path.exists(made):
        found = glob.glob(os.path.join(CONVERT_DIR, "**", "*.litertlm"), recursive=True)
        if not found:
            print("STOP: the converter finished but no .litertlm file appeared. Send Claude the messages above.")
            sys.exit(1)
        made = found[0]
    shutil.copyfile(made, RESULT)
    with open(RESULT, "rb") as f:
        if f.read(8) != b"LITERTLM":
            print("STOP: the file doesn't look like a brain file. Send Claude the messages above.")
            sys.exit(1)
    size_mb = os.path.getsize(RESULT) / (1024 * 1024)
    print(f"\nMade {RESULT} ({size_mb:.0f} MB)")

    downloads = windows_downloads()
    if downloads:
        target = os.path.join(downloads, os.path.basename(RESULT))
        shutil.copyfile(RESULT, target)
        print(f"Copied to Windows: {target}")
    else:
        print("Couldn't find your Windows Downloads folder. In File Explorer, open \\\\wsl$ and find the file above.")


if __name__ == "__main__":
    main()
