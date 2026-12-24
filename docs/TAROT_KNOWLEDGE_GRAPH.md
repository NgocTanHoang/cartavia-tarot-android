# CARTAVIA — Tarot Knowledge Graph & Scoring Specification (G4.4)

## 1. Status: `IMPLEMENTED` / `TESTED`
Implemented as a zero-dependency in-memory graph in `TarotKnowledgeGraph.kt` backed by `concepts.json`, `card_relationships.json`, `narrative_fragments_vi.json`, `transitions_vi.json`, `reflection_prompts_vi.json`, and `suggested_actions_vi.json`.

## 2. Controlled Concept Vocabulary (`concepts.json`)
20 controlled concepts (`BEGINNING`, `TRANSFORMATION`, `RECOVERY`, `INTROSPECTION`, `UNCERTAINTY`, `CLARITY`, `CONNECTION`, `BOUNDARIES`, `PATIENCE`, `CONFLICT`, `RESPONSIBILITY`, `STABILITY`, `EXPLORATION`, `ACCEPTANCE`, `TRANSITION`, `BALANCE`, `INDEPENDENCE`, `TRUST`, `LETTING_GO`, `SELF_DISCOVERY`) with cross-concept edges.

## 3. Card Coverage & Relationship Types (`card_relationships.json`)
- Covers all **78 cards** (`major_00`..`major_21`, `wands_01`..`wands_14`, `cups_01`..`cups_14`, `swords_01`..`swords_14`, `pentacles_01`..`pentacles_14`) with distinct `upright_concepts` and `reversed_concepts`.
- Relationship types: `COMPLEMENTARY`, `CONTRASTING`, `REINFORCING`, `TRANSITION`, `RESOLUTION`, `TENSION`, `SHARED_THEME`.
- `TarotKnowledgeGraph.validate(deck, kb)` rejects unknown card IDs and verifies 78-card coverage.

## 4. Expert Rule Scoring (`ExpertRuleEngine.kt`)
- **Hard constraints (pre-scoring):** `cardId`, `orientation`, `focus`, `position`, non-blank text, and personalization exclusion.
- **Normalized weighted scoring:**
  `0.25 * cardRelevance + 0.20 * questionRelevance + 0.15 * positionRelevance + 0.15 * relationshipRelevance + 0.10 * emotionRelevance + 0.10 * trajectoryRelevance + 0.05 * historyRelevance`
  Weights are renormalized dynamically when optional signals (emotions, journal history) are unavailable, with deterministic ID tie-breaking.


---

## Cập nhật Gate G4.8 — Mở rộng & Tách Staging
- Mở rộng `concepts.json` từ `20` lên `48` controlled concepts độc lập ngữ nghĩa, ánh xạ đầy đủ `78/78` lá cho cả `Upright` và `Reversed` trong `card_relationships.json` (`0` tham chiếu lỗi).
- Tách bạch rõ production (`app/src/main/assets/tarot/`: `16` cặp quan hệ `APPROVED`, `10` fragments `APPROVED`, `6` prompts `APPROVED`, `6` actions `APPROVED`, `11` transitions) khỏi staging (`evaluation/staging_corpus/expanded_editorial_corpus_vi.json`: `56` quan hệ cặp bài, `186` fragments, `24` prompts, `24` actions, `53` transitions gắn `GENERATED_PENDING_REVIEW`).
- Báo cáo kiểm toán tự động: `tools/audit_knowledge_base.py` -> `evaluation/reports/kb_coverage_audit.md` và `.json`.
