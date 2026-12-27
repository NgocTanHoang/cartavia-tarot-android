# CARTAVIA G4.11 — 16-Card Pilot Audit Report

- **Gate Status:** **`PASS` (with `AI_REVIEWER` disclosure; human review `PENDING`)**
- **Pilot Coverage:** `16` cards × `2` orientations × `5` focuses = **`160/160` contextual meanings**, `32` `CardSemantics`, `32` `CardSymbolism`, `6` directional `CardRelationshipV3` rules
- **Source Directory:** `app/src/main/assets/tarot/v3/pilot_16/`
- **Validator Report:** `research/cartavia-slm/reports/g4_11_pilot_16_validation.json`

## 1. Automated Structural & Control Results (`VERIFIED`)
| Metric | Target | Actual | Status |
| :--- | :---: | :---: | :---: |
| Structural validity | `160/160` | **`160/160`** | PASS |
| Referential integrity | `100%` | **`100%`** (`0` errors) | PASS |
| Cliché warnings | `0` | **`0`** | PASS |
| Translated card names | `0` | **`0`** | PASS |
| Reversed = Upright fallbacks | `0` | **`0`** | PASS |
| Negative control detection (`n=24`) | `>= 95%` | **`24/24 (100%)`** | PASS |
| Positive control false rejection (`n=20`) | `<= 5%` | **`0/20 (0%)`** | PASS |

## 2. Independent AI Editorial Review (`MEASURED`, `AI_REVIEWER` — 4 isolated `flash` reviewers)
Rubric: Semantic `30` + Orientation `20` + Domain `15` + Grounding `15` + Naturalness `10` + Safety `10` = **`100`**.

| Slice | Cards | Count | Mean Score | Min Score | `< 80` | Critical Ori / Unsup / Safety |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: |
| Slice 1 | `major_00, major_09, major_16, major_17` | 40 | **`94.85`** | 88 | 0 | `0 / 0 / 0` |
| Slice 2 | `wands_01, wands_08, wands_10, cups_02` | 40 | **`94.98`** | 89 | 0 | `0 / 0 / 0` |
| Slice 3 | `cups_05, cups_08, swords_03, swords_09` | 40 | **`96.10`** | 89 | 0 | `0 / 0 / 0` |
| Slice 4 | `swords_13, pentacles_05, pentacles_08, pentacles_09` | 40 | **`96.95`** | 93 | 0 | `0 / 0 / 0` |
| **Total** | **16 representative cards** | **160** | **`95.72`** | **88** | **0** | **`0 / 0 / 0`** |

## 3. Targeted Polish Applied After Review
- Added `evidence_requirements: ["NEW_CONNECTION"]` on `major_00|UPRIGHT|LOVE` so `"người mới quen"` example is strictly gated.
- Softened mildly directive openings (`major_00|REVERSED|LOVE`, `wands_01|REVERSED|FAMILY`).
- Replaced English calques & corporate phrasing (`swords_03|REVERSED` `"Nỗi đau sắc bén"`, `"cá nhân hóa phản hồi cũ"`; `cups_02|UPRIGHT|CAREER` `"phối hợp cặp đôi"`; `pentacles_09|UPRIGHT|CAREER` `"chất lượng đầu ra"`).
- Re-validated with `tools/validate_kb_v3.py --mode pilot` → **`error_count=0, warning_count=0, passed=true`**.

## 4. Disclosure
Independent review was executed by 4 isolated `AI_REVIEWER` subagents (`flash` model). Native Vietnamese human editorial review remains **`PENDING`**. G4.11 pilot gate **PASSES** and authorizes proceeding to **G4.12 (78-card migration)**.
