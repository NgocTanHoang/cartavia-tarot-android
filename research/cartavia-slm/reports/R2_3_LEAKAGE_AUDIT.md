# CARTAVIA R2.3 — 12-Key Deep Leakage Audit

- **Dataset:** `cartavia-sft-vi-1.2.0` (`train=1248`, `val=156`, `test=156`)

## 1. 12-Key Overlap Matrix

| Key | Train∩Val | Train∩Test | Val∩Test | Unique Train | Unique Val | Unique Test |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| `k01_exact_prompt` | 0 | 0 | 0 | 1245 | 156 | 155 |
| `k02_norm_prompt` | 0 | 0 | 0 | 1245 | 156 | 155 |
| `k03_exact_target` | 0 | 0 | 0 | 1248 | 156 | 156 |
| `k04_norm_target` | 0 | 0 | 0 | 1248 | 156 | 156 |
| `k05_card_names_unordered` | 105 | 98 | 65 | 156 | 105 | 98 |
| `k06_card_ori_unordered` | 123 | 118 | 53 | 343 | 126 | 126 |
| `k07_card_ori_ordered` | 123 | 118 | 53 | 343 | 126 | 126 |
| `k08_card_slot_ori` | 108 | 111 | 36 | 566 | 135 | 137 |
| `k09_card_ori_plus_focus` | 66 | 63 | 10 | 932 | 147 | 145 |
| `k10_card_ori_plus_scenario` | 32 | 35 | 6 | 1085 | 150 | 148 |
| `k11_spread_focus_intent_emotion` | 82 | 86 | 47 | 162 | 82 | 86 |
| `k12_target_opening_5gram` | 25 | 18 | 4 | 1054 | 154 | 153 |

## 2. TF-IDF Cosine Similarity (Targets)

| Split Pair | Max Cosine | Mean Max Cosine | ≥ 0.70 | ≥ 0.80 | ≥ 0.90 |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `train_validation` | 0.5817 | 0.3389 | 0 | 0 | 0 |
| `train_test` | 0.5546 | 0.3098 | 0 | 0 | 0 |
| `validation_test` | 0.5356 | 0.2102 | 0 | 0 | 0 |

## 3. Jaccard Word-Set Overlap (Targets)

| Split Pair | Max Jaccard | Mean Max Jaccard | ≥ 0.60 | ≥ 0.70 | ≥ 0.80 |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `train_validation` | 0.5938 | 0.3602 | 0 | 0 | 0 |
| `train_test` | 0.5156 | 0.3223 | 0 | 0 | 0 |
| `validation_test` | 0.507 | 0.2531 | 0 | 0 | 0 |

## 4. External Eval Overlap Check
- `unseen_combos_eval.jsonl` (`40` cases): combo overlap with `v1.2.0` = **`0`**
- `counterfactual_dev_100.jsonl` (`52` pairs): prompt overlap with `v1.2.0` = **`40`**
