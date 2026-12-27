"""
CARTAVIA R3.1 Pilot Pre-Flight Validator.
HARD ERROR if clean-room dataset is missing, incomplete, or contains any non-PERMITTED row.
"""
import json
import sys
from pathlib import Path

CFG_PATH = Path("research/cartavia-slm/configs/r3_1_pilot.yaml")
CLEAN_TRAIN = Path("research/cartavia-slm/datasets/clean_room/v2.0.0/train.jsonl")
CLEAN_VAL = Path("research/cartavia-slm/datasets/clean_room/v2.0.0/validation.jsonl")


def main():
    errors = []
    if not CFG_PATH.exists():
        print(f"ERROR: Missing {CFG_PATH}")
        sys.exit(1)

    text = CFG_PATH.read_text(encoding="utf-8")
    for must_have in [
        "assistant_only_loss: true",
        "dtype: float32",
        "gradient_checkpointing: true",
        "fp16: false",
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

    for label, fp in (("train", CLEAN_TRAIN), ("validation", CLEAN_VAL)):
        if not fp.exists():
            errors.append(f"HARD_GUARD: Missing clean-room {label} dataset: {fp}")
            continue
        rows = [json.loads(l) for l in fp.read_text(encoding="utf-8").splitlines() if l.strip()]
        if not rows:
            errors.append(f"HARD_GUARD: Empty clean-room {label} dataset: {fp}")
        for i, r in enumerate(rows, 1):
            if r.get("training_eligibility") != "PERMITTED":
                errors.append(f"HARD_GUARD: {fp} line {i} has training_eligibility={r.get('training_eligibility')}")

    print(f"R3.1 Pilot Validator Result: errors={len(errors)}")
    for e in errors:
        print(f"  [ERROR] {e}")
    if errors:
        sys.exit(1)
    print("READINESS_PASS: All config safeguards and clean-room PERMITTED datasets verified.")


if __name__ == "__main__":
    main()
