"""
CARTAVIA R3.1 Pilot Pre-Flight Validator.
Ensures NO restricted dataset, NO sealed test set, and NO unsafe config values can enter R3.1 training.
"""
import json
import sys
from pathlib import Path

CFG_PATH = Path("research/cartavia-slm/configs/r3_1_pilot.yaml")


def main():
    errors = []
    warnings = []
    if not CFG_PATH.exists():
        print(f"ERROR: Missing {CFG_PATH}")
        sys.exit(1)

    text = CFG_PATH.read_text(encoding="utf-8")
    # Basic structural assertions without requiring PyYAML
    for must_have in [
        "assistant_only_loss: true",
        "dtype: float16",
        "gradient_checkpointing: true",
        "fp16: true",
        "bf16: false",
        "require_training_eligibility: PERMITTED",
    ]:
        if must_have not in text:
            errors.append(f"Missing required config safeguard: {must_have}")

    for forbidden_train in [
        "train_path: research/cartavia-slm/datasets/v1.0.0",
        "train_path: research/cartavia-slm/datasets/v1.1.0",
        "train_path: research/cartavia-slm/datasets/v1.2.0",
        "train_path: research/cartavia-slm/datasets/evaluation",
    ]:
        if forbidden_train in text:
            errors.append(f"Forbidden restricted/eval path in train_path: {forbidden_train}")

    clean_train = Path("research/cartavia-slm/datasets/clean_room/train.jsonl")
    clean_val = Path("research/cartavia-slm/datasets/clean_room/validation.jsonl")
    if not clean_train.exists():
        warnings.append(f"Clean-room train file not yet created: {clean_train} (expected before R3.1 launch)")
    else:
        for i, line in enumerate(clean_train.read_text(encoding="utf-8").splitlines(), 1):
            if not line.strip():
                continue
            r = json.loads(line)
            if r.get("training_eligibility") != "PERMITTED":
                errors.append(f"Line {i} in {clean_train} has training_eligibility={r.get('training_eligibility')}")
    if not clean_val.exists():
        warnings.append(f"Clean-room val file not yet created: {clean_val} (expected before R3.1 launch)")

    print("R3.1 Pilot Validator Result:")
    print(f"  Errors:   {len(errors)}")
    print(f"  Warnings: {len(warnings)}")
    for e in errors:
        print(f"  [ERROR] {e}")
    for w in warnings:
        print(f"  [WARN]  {w}")

    if errors:
        sys.exit(1)
    print("PREFLIGHT_OK (config safeguards valid; awaiting clean-room dataset before training).")


if __name__ == "__main__":
    main()
