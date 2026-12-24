# CARTAVIA — Technical Architecture (G0–G4)

## 1. Architectural Principles
- **Clean Architecture + MVVM** with Unidirectional Data Flow (UDF) via `StateFlow`.
- **Offline-First Core (G0–G3):** All 78 tarot cards and knowledge base datasets reside in `app/src/main/assets/tarot/` (`tarot_cards_vi.json`, `spreads.json`, `scenarios.json`, `combinations.json`, `templates_vi.json`), and all personal journal & legal audit records reside locally in Room (`CartaviaDatabase` v4) and Jetpack DataStore (`ThemePreferencesRepository`).
- **Hybrid 3-Tier AI Routing (G4):** `AiProviderRouter` implements `ReadingInterpreter` and unifies Tier 3 (`CartaviaAiBackendClient` / `ResilientReadingInterpreter` Gemini cascade), Tier 2 (`LocalSlmInterpreter` via LiteRT-LM), and Tier 1 (`RuleBasedTarotInterpreter`), with `SafetyValidator` protecting both input and output.

---

## 2. Package Structure (`com.cartavia.app`)
```text
com.cartavia.app/
├── CartaviaApplication.kt       # @HiltAndroidApp + onTrimMemory SLM lifecycle
├── MainActivity.kt              # @AndroidEntryPoint, cold-start theme sync
├── core/
│   ├── designsystem/
│   │   ├── theme/               # Color.kt, Tokens.kt, Type.kt, Theme.kt
│   │   └── component/           # CartaviaBottomDock.kt, TarotCardFrame.kt, EditorialCard.kt, RenaissanceDivider.kt, CartaviaLogo.kt
│   ├── database/                # CartaviaDatabase (v4), JournalDao, JournalEntryEntity, LegalConsentDao, LegalConsentEntity
│   ├── di/                      # CartaviaModule.kt (Bindings + Providers)
│   ├── safety/                  # CrisisKeywordFilter.kt, LegalConsentManager.kt
│   ├── theme/                   # ThemePreferencesRepository.kt (ThemeMode, AiRoutingMode, SLM & Gemini prefs)
│   └── util/                    # ResultState.kt
├── domain/
│   ├── model/                   # TarotCard, TarotKnowledgeBase, Spread, EmotionalProbe, ReadingInterpretation
│   ├── repository/              # TarotRepository, JournalRepository, LegalConsentRepository
│   ├── safety/                  # CrisisInterceptionEngine.kt, SafetyValidator.kt
│   ├── nlp/                     # VietnameseTextNormalizer.kt, VietnameseNlpModels.kt, VietnameseNlpAnalyzer.kt
│   └── engine/                  # ShuffleEngine, SpreadEngine, ContextBuilder, RuleBasedTarotInterpreter, enhanced/ (TarotKnowledgeGraph, ExpertRuleEngine, OfflineContentRetriever, NarrativeComposer, EnhancedTarotInterpreter), JournalPersonalizationAnalyzer, ResilientReadingInterpreter, AiProviderRouter
├── data/
│   ├── local/                   # TarotCardDto, TarotKnowledgeBaseDto, TarotAssetDataSource, slm/ (SlmModelCatalog, LocalSlmRuntime, LocalSlmInterpreter, SlmBenchmarkRunner)
│   ├── remote/                  # CartaviaAiBackendClient, GeminiApiClient, GeminiModelCascade, NetworkConnectivityChecker
│   └── repository/              # OfflineTarotRepository, OfflineJournalRepository, OfflineLegalConsentRepository
└── presentation/
    ├── navigation/              # CartaviaDestination, CartaviaNavHost (with CartaviaBottomDock)
    ├── onboarding/              # LegalDisclaimerScreen, LegalDisclaimerViewModel
    ├── home/                    # HomeScreen
    ├── library/                 # LibraryScreen, LibraryViewModel, CardDetailScreen, CardDetailViewModel
    ├── reading/                 # SpreadSelectionScreen, QuestionInputScreen, PauseAndBreatheScreen, ShuffleAndDrawScreen, CardRevealScreen, ReadingResultScreen, ReadingViewModel
    ├── journal/                 # JournalScreen, JournalDetailScreen, JournalViewModel
    ├── settings/                # SettingsScreen, SettingsViewModel
    └── safety/                  # CrisisSupportScreen
```

---

## 3. Data, Safety & Interpretation Flow
1. **Asset Loading:** `TarotAssetDataSource` reads `assets/tarot/*.json` via `AssetManager` and decodes them with `kotlinx.serialization.json.Json` on `Dispatchers.IO`. `OfflineTarotRepository` caches the 78-card deck and `TarotKnowledgeBase` in memory.
2. **Pre-Draw Safety Gate:** `CrisisKeywordFilter` / `SafetyValidator` screens user input locally *before* `ShuffleEngine` (`SecureRandom` Fisher–Yates) or any AI/network call runs.
3. **Unified 3-Tier Interpretation:** `AiProviderRouter` routes across `CartaviaAiBackendClient` (Backend Proxy), `LocalSlmInterpreter` (LiteRT-LM on-demand), and `RuleBasedTarotInterpreter` (6-part Vietnamese narrative with lexical deduplication), validating every AI output via `OutputSafetyValidator`.
