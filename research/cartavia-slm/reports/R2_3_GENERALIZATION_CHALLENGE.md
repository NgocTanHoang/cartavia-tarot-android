# CARTAVIA R2.3 — Generalization Challenge & Counterfactual Benchmark

## 1. Independent Generalization Challenge Set (`150` cases)
- File: `research/cartavia-slm/datasets/evaluation/r2_3_generalization_challenge.jsonl`
- Total cases: **`150`**
- Multi-card cases disjoint from `v1.2.0` train/val/test: **`110`** / `110` (`100%`)

### Distribution by Spread
- `DAILY`: `20`
- `DIFFICULT`: `25`
- `MBS`: `25`
- `ONE`: `20`
- `PPF`: `30`
- `SCA`: `30`

## 2. Single-Variable Counterfactual Suite (`50` pairs / `100` cases)
- File: `research/cartavia-slm/datasets/evaluation/r2_3_counterfactual_50_pairs.jsonl`
- Total pairs: **`50`**
- `emotion`: `10` pairs
- `focus`: `10` pairs
- `intent`: `10` pairs
- `orientation`: `10` pairs
- `spread_slot`: `10` pairs

## 3. Execution Note
- These datasets are prepared and locked as evaluation-only benchmarks for R3.1+ model runs (must NEVER be used for training).
