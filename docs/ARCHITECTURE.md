# CARTAVIA — Technical Architecture (G0–G3)

## 1. Architectural Principles
- **Clean Architecture + MVVM** with Unidirectional Data Flow (UDF).
- **100% Offline-First (G0–G3):** All tarot deck data is bundled in `app/src/main/assets/tarot/tarot_cards_vi.json` and all personal journal data resides in Room (`CartaviaDatabase`).
- **Strict Gating:** No Retrofit/OkHttp/Ktor, no Google Sign-In, and no Google Play Billing dependencies exist in G0–G3.

---

## 2. Package Structure (`com.cartavia.app`)
```text
com.cartavia.app/
├── CartaviaApplication.kt       # @HiltAndroidApp entry point
├── MainActivity.kt              # @AndroidEntryPoint, edge-to-edge host
├── core/
│   ├── designsystem/
│   │   ├── theme/               # Color.kt, Tokens.kt, Type.kt, Theme.kt
│   │   └── component/           # EditorialCard.kt, RenaissanceDivider.kt, CartaviaLogo.kt
│   ├── database/                # Room entities, DAOs, CartaviaDatabase
│   ├── di/                      # Hilt modules (CartaviaModule.kt)
│   └── util/                    # ResultState.kt
├── domain/
│   ├── model/                   # TarotCard, Spread, ReadingInterpretation
│   ├── repository/              # TarotRepository, JournalRepository interfaces
│   └── engine/                  # ShuffleEngine, SpreadEngine, OfflineInterpretationEngine
├── data/
│   ├── local/                   # TarotCardDto, TarotAssetDataSource
│   └── repository/              # OfflineTarotRepository
└── presentation/
    ├── navigation/              # CartaviaDestination, CartaviaNavHost
    ├── home/                    # HomeScreen (G0 editorial shell)
    ├── library/                 # LibraryPlaceholderScreen (G1 target)
    ├── reading/                 # ReadingPlaceholderScreen (G2 target)
    └── journal/                 # JournalPlaceholderScreen (G3 target)
```

---

## 3. Data & Domain Flow
1. **Asset Loading:** `TarotAssetDataSource` reads `tarot/tarot_cards_vi.json` via `AssetManager` and decodes it with `kotlinx.serialization.json.Json` on `Dispatchers.IO`.
2. **Repository Caching:** `OfflineTarotRepository` caches the decoded deck in memory and exposes `Flow<ResultState<List<TarotCard>>>` / lookup methods.
3. **Reading Engines:**
   - `ShuffleEngine` performs an unbiased Fisher-Yates shuffle with an injectable `Random` instance.
   - `SpreadEngine` maps drawn cards to structured spread positions (*Daily Reflection*, *Three-Card Flow*, *Mind-Body-Spirit*).
   - `OfflineInterpretationEngine` generates cohesive Vietnamese reflection summaries and open-ended journal prompts.

---

## 4. G4–G5 Extension Seams (Design Only)
- `TarotRepository` and `JournalRepository` are pure domain interfaces, allowing future G4 cloud sync or G5 AI-assisted interpretation to be added as new implementations without rewriting domain engines or UI components.
