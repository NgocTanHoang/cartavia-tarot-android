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


---

## Trạng thái Gate G4.8
- **Trạng thái hiện tại:** `G4.8 IMPLEMENTED — RELEASE VALIDATION PENDING`
- **Hạng mục kỹ thuật đã hoàn tất:** Coverage audit (`tools/audit_knowledge_base.py`), Knowledge Graph 48 concepts + 78/78 cards + approval gate, `NarrativeComposer` V2.2 (`enhanced-offline-2.2`), NLP Holdout 100 (`91.0%` Domain / `91.0%` Intent), Safety Hardening 120 (`100.0%` Recall), Batch B 4 Queens drafts + per-suit contact sheets, tách `testDebug` UI tests (`testReleaseUnitTest` `50/50` PASS, `testDebugUnitTest` `87/87` PASS), `android:allowBackup="false"`, `assembleRelease` + `bundleRelease` + `lintDebug` + `lintVitalRelease`, báo cáo Closed Beta (`docs/CLOSED_BETA_READINESS.md`).
- **Còn chờ để chuyển `RELEASE_READY`:** (1) Hoàn thiện & duyệt `78/78` artwork (hiện `22/78 APPROVED`), (2) Chấm điểm con người cho `36` ca mù (`PENDING_HUMAN_REVIEW`), (3) Đo benchmark vật lý trên thiết bị `4 GB RAM` (`BLOCKED_DEVICE_UNAVAILABLE`).


---

## Trạng thái Gate G4.9
- **Trạng thái:** `IMPLEMENTED` / `TESTED` / `INTERNAL_BETA_READY` (Chưa `RELEASE_CANDIDATE_READY`: còn `PENDING_ARTWORK_REVIEW`, `PENDING_EDITORIAL_REVIEW`, `PENDING_HUMAN_REVIEW`, `BLOCKED_DEVICE_UNAVAILABLE` 4 GB RAM).
- **Kết quả chính:** Khóa cứng `GEMINI_API_KEY = ""` trên Release, hoàn thiện `CARTAVIA Review Studio` (`tools/cartavia-review-studio/`), PoC thủ tục 3 lá + phân loại 48 lá, kiểm toán UX 14 màn hình + sửa inset `CrisisSupportScreen`, benchmark R8 trên `TECNO_CLA5` (`289.2 ms` cold start, `34.58 MB -> 60.63 MB` PSS, `0.11%` jank), và bộ tài liệu Internal Beta.
