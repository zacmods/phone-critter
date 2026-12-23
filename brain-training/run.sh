#!/usr/bin/env bash
# Trains the critter's brain on this PC and makes the file for the phone.
#
#   bash run.sh            everything: set up, make examples, train, convert
#   bash run.sh train      just the training (after a first full run)
#   bash run.sh convert    just the conversion
#
# The first run downloads about 6 GB of tools into this folder (.venv-train, .venv-convert)
# and Google's base brain (about 550 MB) into ~/.cache/huggingface. Later runs reuse them.
set -euo pipefail
cd "$(dirname "$0")"
STEP="${1:-all}"
mkdir -p output
exec > >(tee -a output/run.log) 2>&1

echo "== Setting up (only slow the first time)"
export PATH="$HOME/.local/bin:$PATH"
if ! command -v uv >/dev/null 2>&1; then
  # uv installs Python and its libraries without needing admin rights.
  curl -LsSf https://astral.sh/uv/install.sh | sh
  export PATH="$HOME/.local/bin:$PATH"
fi

# Two separate tool sets, because training and converting want different library versions.
if [ ! -x .venv-train/bin/python ]; then
  uv venv --python 3.12 .venv-train
  # The CUDA 12.6 build works with a wider range of graphics drivers than the default one.
  uv pip install --python .venv-train/bin/python --index-url https://download.pytorch.org/whl/cu126 "torch==2.9.1"
  uv pip install --python .venv-train/bin/python \
    "transformers==4.57.1" "trl==0.25.1" "datasets==4.4.1" "accelerate>=1.10"
fi
# The converter's tool set is rebuilt whenever its versions below change.
CONVERT_VERSIONS="litert-torch 0.10.0, torch 2.14.1, torchao 0.18.0, litert-lm-builder 0.18.1, tensorflow-cpu 2.21.0"
if [ ! -x .venv-convert/bin/python ] || [ "$(cat .venv-convert/critter-versions 2>/dev/null)" != "$CONVERT_VERSIONS" ]; then
  rm -rf .venv-convert
  uv venv --python 3.12 .venv-convert
  # The converter only needs the processor, so it gets the smaller processor-only PyTorch.
  # torch 2.14.1 is the newest the converter accepts, and its helper torchao 0.18 needs 2.11 or newer.
  # The converter also needs TensorFlow just to load, though it doesn't list it, so it's added here.
  uv pip install --python .venv-convert/bin/python --index-url https://download.pytorch.org/whl/cpu "torch==2.14.1"
  uv pip install --python .venv-convert/bin/python \
    "litert-torch==0.10.0" "torchao==0.18.0" "litert-lm-builder==0.18.1" "tensorflow-cpu==2.21.0"
  echo "$CONVERT_VERSIONS" > .venv-convert/critter-versions
fi

if [ "$STEP" = "all" ]; then
  echo "== Making the training examples"
  .venv-train/bin/python make_data.py
fi

if [ "$STEP" = "all" ] || [ "$STEP" = "train" ]; then
  if [ -z "${HF_TOKEN:-}" ]; then
    echo
    echo "Paste your Hugging Face token and press Enter."
    echo "(Nothing will show while you paste. That's normal. In this window, paste is right-click or Ctrl+Shift+V.)"
    read -rs HF_TOKEN
    export HF_TOKEN
    echo "Got it."
  fi
  echo "== Training (about 2 to 3 hours on the RTX 3090; the v2 brain took about 2)"
  .venv-train/bin/python train.py
fi

if [ "$STEP" = "all" ] || [ "$STEP" = "convert" ]; then
  echo "== Converting for the phone (a few minutes)"
  .venv-convert/bin/python convert.py
fi

echo
echo "== Done. The full log is in output/run.log and the scores in output/report.txt"
