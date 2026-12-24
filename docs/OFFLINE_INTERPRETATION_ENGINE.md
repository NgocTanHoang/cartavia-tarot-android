# CARTAVIA — Enhanced Offline Interpretation Engine (G4.3 – G4.6)

## 1. Status: `IMPLEMENTED` / `TESTED`
`EnhancedTarotInterpreter` (`interpreterVersion = "enhanced-offline-2.1"`) is now the primary offline interpreter in `AiProviderRouter` for `AUTO` and `OFFLINE_RULES`, with `RuleBasedTarotInterpreter` preserved as the stable fallback and baseline.

## 2. Pipeline Architecture
1. **Layer 1 Input Safety:** `CrisisKeywordFilter` / `SafetyValidator.validateInput` runs before any NLP, shuffling, personalization, SLM, or network call.
2. **Vietnamese NLP (`domain/nlp/`):**
   - `VietnameseTextNormalizer`: NFC normalization, lowercase, punctuation/whitespace normalization, accent-stripped fallback matching, and safe abbreviation expansion (`ko`, `dc`, `cv`, `ny`, `cty`, `pv`, etc.).
   - `VietnameseNlpAnalyzer`: Deterministic domain, intent (`QuestionIntent`), emotion (`DetectedEmotion`), entity, negation, life-stage, and `QuestionType` extraction backed by `intent_keywords_vi.json`, `emotion_keywords_vi.json`, and `question_patterns_vi.json` (with built-in fallback rules).
   - Explicit user-selected `ReadingFocus`, `ScenarioDefinition`, and `EmotionalProbeOption` always take priority over uncertain NLP inference.
3. **Context Enrichment (`ContextBuilder`):** Extends `ReadingContextPacket` backward-compatibly with NLP outputs, relevant concepts, card relationships, contradictory signals, narrative tone, optional `PersonalizationContext`, and deterministic `sessionSeed`.
4. **Knowledge Graph, Expert Rules, Retrieval & Narrative Composition (`domain/engine/enhanced/`):**
   - `TarotKnowledgeGraph`, `ExpertRuleEngine`, `OfflineContentRetriever`, `NarrativeComposer`.
   - Enforces semantic + lexical deduplication, English Tarot terms, non-fatalistic Vietnamese prose, and `25–40` word `suggested_action` compliance.
5. **Layer 3 Output Safety:** `SafetyValidator.validateOrFallback` validates every output before rendering.


---

## Cập nhật Gate G4.8 — NarrativeComposer V2.2 & Kiểm soát Duyệt nội dung
- Nâng cấp `NarrativeComposer` lên `enhanced-offline-2.2`: đa dạng hóa câu mở đầu và từ nối theo `sessionSeed` + loại quan hệ cặp bài (`CONTRASTING`, `TENSION`, `REINFORCING`, `COMPLEMENTARY`), 4 biến thể diễn giải chiều `Reversed` không định mệnh, và lọc trùng lặp theo cụm khái niệm (`CONCEPT_CLUSTERS`).
- `ExpertRuleEngine` và `OfflineContentRetriever` kiểm tra bắt buộc `reviewStatus == "APPROVED"` trước khi đưa fragment, reflection prompt hoặc suggested action vào luận giải.
- Cải thiện `VietnameseNlpAnalyzer` (trọng số cụm từ, tie-break theo vị trí xuất hiện sớm, hiệu chỉnh ngưỡng tin cậy cho `TIMING_EXPLORATION` và `SELF_REFLECTION`).
