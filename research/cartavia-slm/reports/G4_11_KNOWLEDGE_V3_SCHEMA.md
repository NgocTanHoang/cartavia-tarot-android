# CARTAVIA G4.11 — Knowledge Base V3.0 Schema Specification

- **Status:** **`VERIFIED`**
- **Schema Version:** `3.0.0`
- **Kotlin Models:** [KnowledgeBaseV3Models.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/domain/model/v3/KnowledgeBaseV3Models.kt)
- **Loader:** [KnowledgeBaseV3Loader.kt](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/java/com/cartavia/app/data/local/v3/KnowledgeBaseV3Loader.kt)
- **Backward Compatibility:** Preserves all 78 canonical `card_id`s, `name_en` titles, `artwork_id` mappings, `spread_id`s, Room v4 journal history, and V2.3 baseline files untouched under `app/src/main/assets/tarot/*.json`.

## Six Normalized Logical Models
1. **`TarotCardIdentity`** — `card_id, name_en, arcana, suit, rank, element, artwork_id, symbolism_ids`
2. **`CardSemantics`** — `card_id, orientation, core_meaning, core_concepts, supporting_concepts, semantic_tags, emotional_valence, interpretation_boundaries, forbidden_inferences, reversed_nuance_type`
3. **`CardSymbolism`** — `symbol_id, card_id, visual_description, symbolic_meaning, applicable_concepts, source_reference, artwork_version` (distinguishes `APPROVED_CARTAVIA_ARTWORK_V1` from `TRADITIONAL_RWS_REFERENCE`)
4. **`ContextualMeaning`** — `card_id, orientation, focus, meaning, applicable_scenarios, excluded_scenarios, optional_examples, evidence_requirements, review_status`
5. **`CardRelationshipV3`** — Directional, orientation-aware rules (`REINFORCES`, `CONTRASTS`, `BALANCES`, `TRANSFORMS`, `COMPLEMENTS`, `CREATES_TENSION`, `SUPPORTS_RECOVERY`)
6. **`NarrativeEvidence`** — Grounded evidence traceability (`USER_STATED_FACT`, `USER_SELECTED_CONTEXT`, `USER_REPORTED_EMOTION`, `CARD_CORE_MEANING`, `CARD_SYMBOLISM`, `CONTEXTUAL_INTERPRETATION`, `CARD_RELATIONSHIP`, `OPTIONAL_EXAMPLE`, `REFLECTION_SUGGESTION`)

## Key Safety Guarantees
- `KnowledgeBaseV3.contextualMeaningFor(cardId, orientation, focus)` falls back **only** to `GENERAL` within the **same orientation** — never crosses `REVERSED → UPRIGHT`.
- `OPTIONAL_EXAMPLE` items are attached by `EvidenceBuilder` **only** when every token in `evidence_requirements` is actually present in user input.
- Questions, fears, hypotheticals, and third-party speculations are routed to `userConcerns`, never elevated into `userFacts`.
