#!/usr/bin/env python3
"""Teaches FunctionGemma the critter's 14 actions, on this PC's graphics card.

Steps, all printed as they happen:
  1. Load Google's base FunctionGemma (downloaded once, using your Hugging Face token).
  2. Score it on the held-back requests and the app's 15 practice requests: the "before" score.
  3. Train it on data/train.jsonl.
  4. Score it again: the "after" score.
  5. Save it to output/critter-brain, ready for convert.py.

Run it through run.sh, which sets everything up. Takes about 10 to 20 minutes on an RTX 3090.
"""
import json
import os
import sys
import time

import torch
from datasets import Dataset
from transformers import AutoModelForCausalLM, AutoTokenizer
from trl import SFTConfig, SFTTrainer

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import brain_check  # noqa: E402

BASE_MODEL = "google/functiongemma-270m-it"
OUT_DIR = os.path.join(HERE, "output", "critter-brain")
REPORT = os.path.join(HERE, "output", "report.txt")


def load_rows(name):
    with open(os.path.join(HERE, "data", name), encoding="utf-8") as f:
        return [json.loads(line) for line in f]


def say(text=""):
    print(text, flush=True)
    with open(REPORT, "a", encoding="utf-8") as f:
        f.write(text + "\n")


def score(model, tokenizer, rows, label, show_all=False, show_misses=8):
    """Asks the model every request in rows and counts the right answers."""
    model.eval()
    stop_ids = [tokenizer.convert_tokens_to_ids(t) for t in ("<end_of_turn>", "<start_function_response>")]
    stop_ids = [i for i in stop_ids if i is not None and i != tokenizer.unk_token_id]
    tokenizer.padding_side = "left"
    right = 0
    misses = []
    lines = []
    start = time.time()
    batch_size = 16
    for b in range(0, len(rows), batch_size):
        batch = rows[b:b + batch_size]
        inputs = tokenizer([r["prompt"] for r in batch], return_tensors="pt", padding=True).to(model.device)
        with torch.no_grad():
            out = model.generate(
                **inputs,
                max_new_tokens=64,
                do_sample=False,
                eos_token_id=stop_ids,
                pad_token_id=tokenizer.pad_token_id,
            )
        for r, seq in zip(batch, out):
            text = tokenizer.decode(seq[inputs["input_ids"].shape[1]:], skip_special_tokens=False)
            got = brain_check.parse_answer(text)
            ok = brain_check.got_it_right(got, r["expected"])
            right += ok
            want = "no action" if r["expected"] is None else brain_check.describe((r["expected"]["name"], r["expected"]["args"]))
            line = f"  {'right' if ok else 'MISS '}  \"{r['ask']}\"  ->  {brain_check.describe(got)}" + ("" if ok else f"   (wanted {want})")
            lines.append(line)
            if not ok:
                misses.append(line)
    took = time.time() - start
    say(f"{label}: {right} of {len(rows)} right ({100 * right / len(rows):.0f}%)  [{took:.0f} s]")
    if show_all:
        for line in lines:
            say(line)
    else:
        for line in misses[:show_misses]:
            say(line)
        if len(misses) > show_misses:
            say(f"  ...and {len(misses) - show_misses} more misses")
    return right


def main():
    os.makedirs(os.path.dirname(REPORT), exist_ok=True)
    open(REPORT, "w").close()
    if not torch.cuda.is_available():
        say("STOP: PyTorch can't see the graphics card. Send Claude the output of: nvidia-smi")
        sys.exit(1)
    say(f"Graphics card: {torch.cuda.get_device_name(0)}")

    train_rows = load_rows("train.jsonl")
    eval_rows = load_rows("eval.jsonl")
    practice_rows = load_rows("practice.jsonl")
    say(f"Examples: {len(train_rows)} to learn from, {len(eval_rows)} held back, {len(practice_rows)} practice")

    say("\n== Loading Google's base FunctionGemma")
    tokenizer = AutoTokenizer.from_pretrained(BASE_MODEL)
    model = AutoModelForCausalLM.from_pretrained(
        BASE_MODEL, dtype=torch.float32, attn_implementation="eager"
    ).to("cuda")

    longest = max(len(tokenizer(r["prompt"] + r["completion"])["input_ids"]) for r in train_rows + eval_rows)
    say(f"Longest example: {longest} tokens")

    say("\n== Before training")
    score(model, tokenizer, practice_rows, "Practice requests", show_all=True)
    score(model, tokenizer, eval_rows, "Held-back requests")

    say("\n== Training")
    tokenizer.padding_side = "right"
    args = SFTConfig(
        output_dir=os.path.join(HERE, "output", "checkpoints"),
        num_train_epochs=3,
        # Small batches, added up 8 at a time: the same learning per step, but it stays inside the
        # card's own 24 GB. With 8 at once, the brain's 262,000-word vocabulary overflowed into
        # ordinary memory and 0.6.3's training took 4.4 hours instead of minutes.
        per_device_train_batch_size=2,
        gradient_accumulation_steps=8,
        per_device_eval_batch_size=2,
        learning_rate=2e-5,
        lr_scheduler_type="cosine",
        warmup_ratio=0.05,
        max_length=longest + 16,
        packing=False,
        completion_only_loss=True,
        bf16=True,
        logging_steps=20,
        eval_strategy="epoch",
        save_strategy="no",
        report_to="none",
        seed=2026,
    )
    trainer = SFTTrainer(
        model=model,
        args=args,
        train_dataset=Dataset.from_list([{"prompt": r["prompt"], "completion": r["completion"]} for r in train_rows]),
        eval_dataset=Dataset.from_list([{"prompt": r["prompt"], "completion": r["completion"]} for r in eval_rows]),
        processing_class=tokenizer,
    )
    start = time.time()
    trainer.train()
    say(f"Training took {(time.time() - start) / 60:.1f} minutes")
    peak_gb = torch.cuda.max_memory_allocated() / 1024**3
    say(f"Most graphics memory used: {peak_gb:.1f} GB of {torch.cuda.get_device_properties(0).total_memory / 1024**3:.0f} GB")

    say("\n== After training")
    model = trainer.model
    practice_right = score(model, tokenizer, practice_rows, "Practice requests", show_all=True)
    eval_right = score(model, tokenizer, eval_rows, "Held-back requests", show_misses=20)

    say("\n== Saving")
    trainer.save_model(OUT_DIR)
    tokenizer.save_pretrained(OUT_DIR)
    say(f"Saved to {OUT_DIR}")
    say(f"\nSUMMARY  practice {practice_right}/{len(practice_rows)}, held-back {eval_right}/{len(eval_rows)}")


if __name__ == "__main__":
    main()
