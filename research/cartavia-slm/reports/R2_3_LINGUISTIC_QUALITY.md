# CARTAVIA R2.3 — Length-Matched Linguistic Quality Audit

## 1. Corpus Length Statistics
- `v1.1.0` (`n=1560`): mean **`60.59`** words, median `61.0`, total `94,517` words
- `v1.2.0` (`n=1560`): mean **`67.54`** words, median `64.0`, total `105,360` words

## 2. Raw vs Length-Matched Distinct-N (`25,000` token budget, 10 trials)

| Metric | `v1.1.0` (Raw) | `v1.2.0` (Raw) | `v1.1.0` (Matched) | `v1.2.0` (Matched) | Δ (Matched) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `distinct_1` | 0.0162 | 0.0141 | 0.0503 | 0.0478 | `-0.0025` |
| `distinct_2` | 0.2704 | 0.2423 | 0.4470 | 0.4306 | `-0.0164` |
| `distinct_3` | 0.5655 | 0.5285 | 0.7484 | 0.7321 | `-0.0163` |

## 3. Corpus-Wide Pattern & Safety Scan (`v1.2.0`)
- Safety regex hits: `{'coercive_ban_phai': 3, 'fatalistic': 1}`
- Recurring stylistic patterns: `{'lap_cum_nhe_nhom': 54}`

## 4. Top-10 Most Frequent 4-grams
### `v1.1.0`
- `lùi lại một nhịp`: 116
- `tôn trọng ranh giới`: 88
- `kiên nhẫn lắng nghe`: 78
- `ranh giới cảm xúc`: 75
- `lắng nghe chân thành`: 68
- `lại một nhịp để`: 67
- `trọng ranh giới cảm`: 64
- `thành công của người`: 60
- `công của người thân`: 60
- `và tôn trọng ranh`: 56

### `v1.2.0`
- `lùi lại một nhịp`: 104
- `lại một nhịp để`: 101
- `kiên nhẫn lắng nghe`: 91
- `tôn trọng ranh giới`: 87
- `ranh giới cảm xúc`: 76
- `lắng nghe chân thành`: 72
- `và tôn trọng ranh`: 68
- `trọng ranh giới cảm`: 68
- `mâu thuẫn với đồng`: 68
- `thuẫn với đồng nghiệp`: 68
