# Dataset Card — `cartavia-sft-vi-clean-2.0.0`

- **Training Eligibility:** `PERMITTED` (100% clean-room; zero restricted `v1.0.0–v1.2.0` targets)
- **Teacher:** `{'Qwen/Qwen2.5-7B-Instruct': 235}` (`{'apache-2.0': 235}`)
- **Counts:** Train=`205`, Validation=`30`, Rejected=`38`
- **Coverage:** Cards `78/78`, Card×Orientation `155/156`
- **Tokens (Gemma 3 270M tokenizer):** Input max=`275` (mean `211.32`), Output max=`120` (mean `76.76`), Total max=`377`
- **Leakage:** Train∩Val prompt=`0`, target=`0`

## Distribution
```json
{
  "dataset_version": "cartavia-sft-vi-clean-2.0.0",
  "total_teacher_candidates": 280,
  "approved_total": 235,
  "rejected_total": 38,
  "train_count": 205,
  "validation_count": 30,
  "bucket_distribution": {
    "ONE_CARD": 60,
    "DAILY_DRAW": 17,
    "PAST_PRESENT_FUTURE": 48,
    "SITUATION_CHALLENGE_ADVICE": 50,
    "MIND_BODY_SPIRIT": 30,
    "DIFFICULT": 30
  },
  "bucket_shortfalls": {
    "DAILY_DRAW": "got 17 < need 30",
    "PAST_PRESENT_FUTURE": "got 48 < need 50"
  },
  "focus_distribution": {
    "PERSONAL_GROWTH": 53,
    "LOVE": 60,
    "CAREER": 58,
    "GENERAL": 32,
    "FAMILY": 32
  },
  "spread_distribution": {
    "ONE": 84,
    "PPF": 56,
    "SCA": 58,
    "MBS": 37
  },
  "card_coverage": "78/78",
  "card_orientation_coverage": "155/156",
  "tokens": {
    "input_min": 122,
    "input_max": 275,
    "input_mean": 211.32,
    "output_min": 35,
    "output_max": 120,
    "output_mean": 76.76,
    "total_min": 164,
    "total_max": 377,
    "total_mean": 288.09
  },
  "overlap_checks": {
    "train_val_exact_prompt": 0,
    "train_val_exact_target": 0,
    "restricted_overlap_rejected": 15,
    "eval_suite_overlap_rejected": 0
  },
  "teacher_provenance_summary": {
    "Qwen/Qwen2.5-7B-Instruct": 235
  },
  "license_summary": {
    "apache-2.0": 235
  }
}
```
