# CARTAVIA R2.3 — Training Eligibility Matrix & Provenance Policy

| Dataset | Records | Provenance | Training Eligibility | Notes |
| :--- | :---: | :--- | :---: | :--- |
| `r3_0_smoke_eligible_64.jsonl` | 64 | Clean-room Kotlin `NarrativeComposer V2.3` | **`PERMITTED`** | Only dataset authorized for Kaggle GPU smoke tests (`R3.0.1`). Zero Gemini rows. |
| `v1.0.0/{train,val,test}.jsonl` | 1,560 | Frozen R2 baseline | `RESTRICTED_DO_NOT_TRAIN` | Immutable historical baseline. |
| `v1.1.0/{train,val,test}.jsonl` | 1,560 | Frozen R2.1 repaired | `RESTRICTED_DO_NOT_TRAIN` | Inherits upstream provenance restriction. |
| `v1.2.0/{train,val,test}.jsonl` | 1,560 | Frozen R2.2 edited | `RESTRICTED_PENDING_CLEAN_ROOM` | `test.jsonl` is sealed eval-only; `train/val` must be replaced with clean-room data for commercial R3.1+ training. |
| `r2_3_generalization_challenge.jsonl` | 150 | Synthetic eval specs (input-only) | `EVAL_ONLY_NEVER_TRAIN` | 100% disjoint multi-card combos. |
| `r2_3_counterfactual_50_pairs.jsonl` | 50 pairs | Synthetic single-variable pairs | `EVAL_ONLY_NEVER_TRAIN` | Varied variables: orientation, focus, emotion, intent, spread slot. |

## Policy Enforcement
- Zero restricted rows were uploaded to Kaggle in `R3.0.1`.
- Zero `test.jsonl` or `evaluation/*.jsonl` rows may enter any training config (`validate_r3_1_pilot.py` enforces this automatically).
