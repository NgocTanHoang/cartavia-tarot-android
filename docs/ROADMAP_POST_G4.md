# CARTAVIA — Post-G4 Development Roadmap (G4.1 – G4.7)

| Gate | Scope | Status |
| :--- | :--- | :--- |
| **G4.1** | Repository stabilization, `.gitignore`, SLM feature freeze (`ENABLE_EXPERIMENTAL_SLM`), release LiteRT-LM exclusion, `DeckScope.FULL_DECK` default | **IMPLEMENTED** |
| **G4.2** | Complete 56 Minor Arcana prompts (`branding/tarot-deck/prompts/`), `artwork-manifest.json`, `validate_tarot_assets.py`, 4 Ace drafts (`GENERATED_PENDING_REVIEW`), `TarotCardFrame` fallback | **IMPLEMENTED** (22/78 `APPROVED` WebP; 4 Ace drafts `PENDING_REVIEW`) |
| **G4.3** | Deterministic Vietnamese NLP (`VietnameseTextNormalizer`, `VietnameseNlpAnalyzer`), 3 lexicon JSONs, backward-compatible `ReadingContextPacket` enrichment | **IMPLEMENTED** |
| **G4.4** | In-memory `TarotKnowledgeGraph` (78 cards), `ExpertRuleEngine`, `OfflineContentRetriever`, `NarrativeComposer`, `EnhancedTarotInterpreter` | **IMPLEMENTED** |
| **G4.5** | Local opt-in Journal personalization (`enableJournalPersonalization`, default `false`), bounded Room queries, `JournalPersonalizationAnalyzer`, `JournalScreen` reflection summary | **IMPLEMENTED** |
| **G4.6** | Updated `AiProviderRouter` (Enhanced Offline default in `AUTO`), simplified `SettingsScreen` (experimental SLM hidden in release), `sessionSeed` determinism | **IMPLEMENTED** |
| **G4.7** | 360-case synthetic Vietnamese evaluation dataset (`evaluation/datasets/`), automated comparison suite, debug/release/lint verification | **IMPLEMENTED** (Human 1–5 review `PENDING_REVIEW`) |
| **G5** | Deep Reading monetization, Reading Credits, Google Play Billing, Account Sync | **DEFERRED** |
