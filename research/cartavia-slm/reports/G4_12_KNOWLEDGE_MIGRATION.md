# CARTAVIA G4.12 — 78-Card Knowledge Base V3.0 Migration Report

- **Status:** **`VERIFIED`** (automated structural/control/idempotency gates passed; native Vietnamese human review **`PENDING`**)
- **Source Baseline:** KB V2.3 (`app/src/main/assets/tarot/*.json`, untouched)
- **Audited Pilot Preserved Verbatim:** `16` cards from G4.11 (`app/src/main/assets/tarot/v3/pilot_16/`)
- **Target Normalized Directory:** `app/src/main/assets/tarot/v3/`
- **Migration Tool:** [migrate_knowledge_base_v3.py](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/tools/migrate_knowledge_base_v3.py) (`--dry-run`, `--apply`, `--validate`, `--report`)
- **Migration Manifest:** [g4_12_migration_manifest.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/research/cartavia-slm/reports/g4_12_migration_manifest.json)

## 1. Coverage & Integrity (`VERIFIED`)
| Metric | Target | Actual | Status |
| :--- | :---: | :---: | :---: |
| Card Identities | `78/78` | **`78/78`** | PASS |
| Orientation Semantics | `156/156` | **`156/156`** | PASS |
| Contextual Meanings | `780/780` | **`780/780`** | PASS |
| Card Symbolism | `>= 156` | **`156`** | PASS |
| Concepts | `48` | **`48`** | PASS |
| Directional Relationships | `>= 70` | **`75`** | PASS |
| Invalid References | `0` | **`0`** | PASS |
| Cliché Warnings | `0` | **`0`** | PASS |
| Translated Card Names | `0` | **`0`** | PASS |
| Reversed = Upright Fallbacks | `0` | **`0`** | PASS |
| Negative Controls (`n=24`) | `>= 95%` | **`24/24 (100%)`** | PASS |
| Positive Controls FP (`n=20`) | `<= 5%` | **`0/20 (0%)`** | PASS |
| Idempotency (`--dry-run` vs `manifest.json`) | Match 12/12 files | **`MATCH=True (12/12)`** | PASS |

## 2. File SHA-256 Prefixes (`app/src/main/assets/tarot/v3/` — Post-Audit Fix)
| File | SHA-256 (12 hex) |
| :--- | :--- |
| `cards.json` | `2a352c468472` |
| `card_semantics.json` | `d795c4c67edc` |
| `card_symbolism.json` | `430f35d1f5d8` |
| `contextual_meanings.json` | `81a08098cf57` |
| `concepts.json` | `1cadff510bdf` |
| `relationships.json` | `14ed166746b3` |
| `scenarios.json` | `b6fffa5e4e3c` |
| `spreads.json` | `8bd9d7bc7a8b` |
| `narrative_rules.json` | `54abab3f4695` |
| `suggested_actions_vi.json` | `f0ed53c526be` |
| `reflection_prompts_vi.json` | `29d3ab06aa5c` |
| `transitions_vi.json` | `94e45d5ff329` |

## 3. Stratified AI Editorial Audit of Migrated 62 Cards (`AI_REVIEWER`)
- **Pre-fix stratified sample (80 records):** Slice 1 mean `89.98` (min `69`), Slice 2 mean `94.70` (min `70`); `0` critical orientation/unsupported/safety errors.
- **Root causes caught & fixed:**
  1. Substring collision where ambiguous Vietnamese nouns (`"sức mạnh"`, `"phán xét"`) were blindly replaced with English card names (`"Strength"`, `"Judgement"`). Fixed via `AMBIGUOUS_VI_NAMES` context-aware regex.
  2. Robotic `FAMILY REVERSED` & `PERSONAL_GROWTH REVERSED` templates stitching raw comma-separated keywords. Replaced with nuance-aware phrasing (`RECOVERY` / `DELAY` / `INTERNALIZATION`).
- **Verified post-fix examples:**
  - `cups_14|UPRIGHT|PERSONAL_GROWTH`: `"Trưởng thành cảm xúc là biết thừa nhận cả sức mạnh lẫn giới hạn của mình."`
  - `major_20|REVERSED|FAMILY`: `"Trong gia đình, Judgement (Reversed) nhắc chú ý tới trạng thái tự phê bình trong cách ứng xử hằng ngày giữa người thân."`
  - `major_20|REVERSED` core: `"Ở chiều ngược, Judgement cho thấy sự tự phán xét khắt khe khiến bạn ngần ngại bước sang một trang mới nhẹ nhàng hơn, gợi ý dành khoảng nghỉ ngắn để cân nhắc kỹ hơn."`
- Re-validated: `error_count=0, warning_count=0, cliche_counts={}, passed=true`.
- `pilot_16/` moved out of APK assets to `research/cartavia-slm/datasets/kb_v3_pilot_16/`.

## 4. Artwork Provenance Separation
- `29` approved cards tagged `APPROVED_CARTAVIA_ARTWORK_V1` matching `branding/tarot-deck/asset-provenance.csv`.
- `49` pending cards tagged `TRADITIONAL_RWS_REFERENCE` with explicit source attribution.
