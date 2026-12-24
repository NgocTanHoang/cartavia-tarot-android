# BÁO CÁO KIẾN TRÚC KỸ THUẬT — CARTAVIA (*A Journey Through the Cards*)

**Phiên bản tài liệu:** 1.0 (Giai đoạn hoàn thiện G0–G3 Offline-First)  
**Nền tảng:** Android Native (Kotlin, Jetpack Compose, Material 3)  
**Đối tượng:** Đội ngũ phát triển, Kiểm thử (QA) & Kiến trúc sư phần mềm  

---

## 1. Tổng quan Kiến trúc Hệ thống (Clean Architecture + MVVM + UDF)

**CARTAVIA** được xây dựng theo mô hình **Clean Architecture** kết hợp **MVVM (Model–View–ViewModel)** và luồng dữ liệu một chiều **UDF (Unidirectional Data Flow)** nhằm tách biệt hoàn toàn logic nghiệp vụ cốt lõi, tầng lưu trữ dữ liệu cục bộ và giao diện người dùng Jetpack Compose.

### 1.1 Phân rã các Package Chính (`com.cartavia.app`)

| Tầng (Layer) | Package | Trách nhiệm chính |
| :--- | :--- | :--- |
| **Core** | `core.database` | Khởi tạo Room Database (`CartaviaDatabase` v3), các `@Entity` (`JournalEntryEntity`, `LegalConsentEntity`) và `@Dao` (`JournalDao`, `LegalConsentDao`). |
| **Core** | `core.designsystem` | Hệ thống thiết kế đơn nguồn (`CartaviaTheme`, `Color.kt`, `Tokens.kt`, `Type.kt`) hỗ trợ Dual Theme (`Warm Obsidian` & `Florentine Vellum`) và các thành phần UI tái sử dụng (`CartaviaBottomDock`, `TarotCardFrame`, `CartaviaButton`, `RenaissanceDivider`, `EditorialInsetPanel`). |
| **Core** | `core.di` | Hilt DI Modules (`CartaviaBindingsModule` cho interface bindings & `CartaviaProvidersModule` cho Room, DataStore, `Json`, `SecureRandom`, `ShuffleEngine`). |
| **Core** | `core.safety` | Bộ lọc từ khóa khủng hoảng tâm lý (`CrisisKeywordFilter`) và quản lý trạng thái đồng thuận pháp lý 16+ (`LegalConsentManager`). |
| **Core** | `core.theme` | Quản lý tùy chọn giao diện Sáng/Tối/Hệ thống qua Jetpack DataStore (`ThemePreferencesRepository`) kèm bộ nhớ đệm `cachedThemeMode` chống nháy màn hình khi khởi động lạnh. |
| **Data** | `data.local` | Đọc và giải mã bộ dữ liệu tĩnh 78 lá bài tiếng Việt từ `assets/tarot_cards_vi.json` (`TarotAssetDataSource`, `TarotDeckDto`, `TarotCardDto`). |
| **Data** | `data.repository` | Triển khai các repository ngoại tuyến: `OfflineTarotRepository`, `OfflineJournalRepository`, `OfflineLegalConsentRepository`. |
| **Domain** | `domain.model` | Các mô hình miền bất biến: `TarotCard`, `SpreadDefinition`, `DrawnCard`, `EmotionalProbeOption`, `ReadingInterpretation`. |
| **Domain** | `domain.engine` | Động cơ rút bài (`DefaultShuffleEngine`), cấu hình trải bài (`DefaultSpreadEngine`) và động cơ luận giải theo **Strategy Pattern** (`ReadingInterpreter` / `OfflineCompositionalInterpreter`). |
| **Domain** | `domain.repository` & `domain.safety` | Interface chuẩn (`TarotRepository`, `JournalRepository`, `LegalConsentRepository`) và bộ điều phối chặn khủng hoảng (`CrisisInterceptionEngine`). |
| **Presentation** | `presentation.*` | Các màn hình Compose + ViewModel phát trạng thái qua `StateFlow<UiState>`: `navigation`, `onboarding`, `home`, `reading`, `library`, `journal`, `settings`, `safety`. |

### 1.2 Strategy Pattern cho Động cơ Luận giải (`ReadingInterpreter`)

Để sẵn sàng nâng cấp lên phân tích ngữ cảnh bằng AI ở giai đoạn G4 mà không phải sửa đổi `ReadingViewModel` hay UI, tầng Domain định nghĩa interface chiến lược:

```kotlin
interface ReadingInterpreter {
    fun interpret(
        spread: SpreadDefinition,
        drawnCards: List<DrawnCard>,
        focus: ReadingFocus = ReadingFocus.GENERAL,
        emotionalProbe: EmotionalProbeOption? = null
    ): ReadingInterpretation
}
```

- **Định tuyến Thống nhất 3 Tầng (`AiProviderRouter`):** `CartaviaBindingsModule` liên kết `ReadingInterpreter` với `AiProviderRouter`, điều phối linh hoạt giữa **Tier 3** (`CartaviaAiBackendClient` / `ResilientReadingInterpreter` chuỗi **`Gemini 4 Hydrogen` $\rightarrow$ `Gemini 3.8 Flash` $\rightarrow$ `Gemini 3.6 Flash` $\rightarrow$ `Gemini 3.5 Flash Lite`**), **Tier 2** (`LocalSlmInterpreter` qua LiteRT-LM), và **Tier 1** (`RuleBasedTarotInterpreter`), bảo vệ bởi `SafetyValidator` 3 lớp.
- **Cấu hình phần cứng mục tiêu:** Tối ưu cho phân khúc tối thiểu **4GB RAM**, được đo kiểm trực tiếp trên thiết bị **TECNO_CLA5** (`7,685 MB` RAM vật lý).

```mermaid
flowchart LR
    Req["ReadingInterpreter.interpretAsync()"] --> Pref{"useAiInterpretation &&<br/>effectiveApiKey.isNotBlank()?"}
    Pref -- "Không" --> Off["OfflineCompositionalInterpreter<br/>(Chế độ Offline)"]
    Pref -- "Có" --> M1["1. gemini-4-hydrogen<br/>(Gemini 4 Hydrogen)"]
    M1 -- "429 / 503 (60s cooldown) / Lỗi" --> M2["2. gemini-3.8-flash<br/>(Gemini 3.8 Flash)"]
    M2 -- "429 / 503 (60s cooldown) / Lỗi" --> M3["3. gemini-3.6-flash<br/>(Gemini 3.6 Flash)"]
    M3 -- "429 / 503 (60s cooldown) / Lỗi" --> M4["4. gemini-3.5-flash-lite<br/>(Gemini 3.5 Flash Lite)"]
    M4 -- "Thất bại" --> Off
    M1 -- "200 OK JSON" --> Out["ReadingInterpretation"]
    M2 -- "200 OK JSON" --> Out
    M3 -- "200 OK JSON" --> Out
    M4 -- "200 OK JSON" --> Out
```

---

## 2. Sơ đồ Cơ sở dữ liệu (Database & Storage ERD)

Ứng dụng sử dụng **Room Database** (`cartavia_offline.db`, version `3`) cho dữ liệu có cấu trúc (nhật ký chiêm nghiệm và nhật ký xác nhận pháp lý), kết hợp **Jetpack DataStore Preferences** (`cartavia_legal_consent.preferences_pb`) cho cấu hình giao diện và cổng 16+, cùng tệp **JSON tĩnh** `tarot_cards_vi.json` cho bộ bài 78 lá.

```mermaid
erDiagram
    JOURNAL_ENTRIES {
        INTEGER id PK "autoGenerate = true"
        INTEGER createdAtEpochMillis "NOT NULL"
        TEXT spreadId "NOT NULL"
        TEXT spreadTitleEn "NOT NULL"
        TEXT topicLabelVi "NOT NULL"
        TEXT userQuestionVi "NOT NULL"
        TEXT emotionalProbeLabelVi "NULLABLE"
        TEXT drawnCardsJson "JSON array of JournalDrawnCardSnapshot"
        TEXT overallSynthesisVi "NOT NULL"
        TEXT personalNoteVi "DEFAULT ''"
    }

    JOURNAL_DRAWN_CARD_SNAPSHOT {
        TEXT cardId "FK -> tarot_cards_vi.id"
        TEXT cardNameEn "NOT NULL"
        BOOLEAN isReversed "NOT NULL"
        TEXT slotLabelVi "NOT NULL"
        TEXT romanNumeral "NULLABLE"
    }

    LEGAL_CONSENT_LOG {
        INTEGER id PK "autoGenerate = true"
        TEXT termsVersion "NOT NULL"
        BOOLEAN hasAcceptedTerms "NOT NULL"
        BOOLEAN hasConfirmedAge16Plus "NOT NULL"
        INTEGER acceptedAtEpochMillis "NOT NULL"
    }

    DATASTORE_PREFERENCES {
        TEXT cartavia_theme_mode "DARK | LIGHT | SYSTEM"
        TEXT accepted_terms_version "e.g. 1.0"
        BOOLEAN is_age_verified_16_plus "true | false"
        INTEGER consent_timestamp_ms "Epoch millis"
    }

    TAROT_CARDS_VI_JSON {
        TEXT id PK "major_00 .. minor_pentacles_14"
        INTEGER card_number "0..77"
        TEXT roman_numeral "0..XXI"
        TEXT name_en "English taxonomy"
        TEXT name_vi "Hidden search metadata"
        TEXT arcana "MAJOR | MINOR"
        TEXT suit "NONE | WANDS | CUPS | SWORDS | PENTACLES"
        TEXT image_path "assets/tarot/full/<id>.webp"
        TEXT thumbnail_path "assets/tarot/thumbnails/<id>.webp"
    }

    JOURNAL_ENTRIES ||--|{ JOURNAL_DRAWN_CARD_SNAPSHOT : "serializes via drawnCardsJson"
    JOURNAL_DRAWN_CARD_SNAPSHOT }o--|| TAROT_CARDS_VI_JSON : "references cardId"
```

---

## 3. Sơ đồ Tuần tự (Sequence Diagrams)

### Luồng 1: Trải bài & Luận giải Offline 2 tầng (Safety Gate $\rightarrow$ Cut-the-Deck $\rightarrow$ 3D Reveal)

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant QI as QuestionInputScreen
    participant VM as ReadingViewModel
    participant Crisis as CrisisInterceptionEngine
    participant Shuffle as DefaultShuffleEngine
    participant Interp as OfflineCompositionalInterpreter
    participant UI as ShuffleAndDraw / CardReveal / Result

    User->>QI: Chọn chủ đề, EmotionalProbe (tùy chọn) & nhập câu hỏi
    User->>QI: Nhấn "Tiếp tục nghi thức"
    QI->>VM: submitQuestionAndPrepareReading()
    VM->>Crisis: evaluate(question)
    alt Phát hiện từ khóa khủng hoảng
        Crisis-->>VM: CrisisResult(isTriggered = true)
        VM-->>QI: Điều hướng sang CrisisSupportScreen
    else An toàn
        Crisis-->>VM: CrisisResult(isTriggered = false)
        VM->>Shuffle: shuffleAndPrecompute(deck, spread)
        Note over Shuffle: SecureRandom + Fisher-Yates<br/>Tính Upright/Reversed (50/50) TRƯỚC animation
        Shuffle-->>VM: List<DrawnCard>
        VM->>Interp: interpret(spread, drawnCards, focus, emotionalProbe)
        Interp-->>VM: ReadingInterpretation (2 tầng + tỷ lệ năng lượng)
        VM-->>UI: Chuyển PauseAndBreathe -> ShuffleAndDraw
        User->>UI: Cắt bài (Cut the Deck) & chọn lá trên quạt bài
        User->>UI: Nhấn "Lật tất cả" trên CardRevealScreen
        Note over UI: graphicsLayer 3D flip (hoặc Crossfade nếu Reduced Motion)
        UI-->>User: Hiển thị ReadingResultScreen (chạm lá để cuộn tới chi tiết)
    end
```

### Luồng 2: Lưu trữ & Quản lý Nhật ký (`The Journal`)

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant Result as ReadingResultScreen
    participant RVM as ReadingViewModel
    participant Repo as OfflineJournalRepository
    participant Dao as JournalDao (Room)
    participant JVM as JournalViewModel
    participant JUI as JournalScreen / JournalDetailScreen

    User->>Result: Nhấn "Lưu Journal"
    Result->>RVM: saveCurrentReadingToJournal()
    RVM->>Repo: saveEntry(...)
    Note over Repo: Encode List<JournalDrawnCardSnapshot><br/>thành drawnCardsJson qua kotlinx.serialization
    Repo->>Dao: insert(JournalEntryEntity)
    Dao-->>Repo: entryId (Long)
    Repo-->>RVM: entryId
    RVM-->>Result: Cập nhật nút thành "Đã lưu" + Snackbar

    User->>JUI: Mở tab "The Journal" trên CartaviaBottomDock
    JUI->>JVM: observeEntries(selectedFilter)
    JVM->>Dao: observeAll() / observeByTopic(topic)
    Dao-->>JUI: Flow<List<JournalEntryEntity>>
    User->>JUI: Chọn 1 bản ghi -> JournalDetailScreen
    User->>JUI: Nhập ghi chú cá nhân & nhấn "Lưu ghi chú"
    JUI->>JVM: updatePersonalNote(entryId, note)
    JVM->>Dao: updatePersonalNote(id, note)
```

---

## 4. Cấu trúc Cây Giao diện & Điều hướng (UI Navigation & Screen Hierarchy)

Điều hướng sử dụng **Navigation Compose Type-Safe** (`@Serializable` trong `CartaviaDestination.kt`) với cổng kiểm tra pháp lý ở gốc và thanh điều hướng nổi **CartaviaBottomDock** tự động ẩn/hiện khi cuộn (`BottomDockScrollState` qua `NestedScrollConnection`).

```mermaid
flowchart TD
    Launch["MainActivity (Cold-start theme sync)"] --> CheckTerms{"LegalConsentManager<br/>Đã đồng ý v1.0 & 16+?"}
    CheckTerms -- "Chưa" --> Legal["LegalDisclaimerScreen"]
    Legal -- "Xác nhận 16+" --> Home

    CheckTerms -- "Đã xác nhận" --> DockShell["Hub Scaffold + CartaviaBottomDock (Auto-Hide on Scroll)"]

    subgraph DockShell ["4 Tab Điều hướng Chính (English Labels)"]
        Home["Home (HomeScreen)"]
        ReadingTab["The Reading (SpreadSelectionScreen)"]
        CollectionTab["The Collection (LibraryScreen)"]
        JournalTab["The Journal (JournalScreen)"]
    end

    Home -- "Cài đặt" --> Settings["SettingsScreen<br/>(Warm Obsidian / Florentine Vellum / System)"]
    Settings -- "Xem miễn trừ" --> LegalView["LegalDisclaimerScreen (Read-only)"]

    CollectionTab -- "Chọn lá bài" --> CardDetail["CardDetailScreen (Card Anatomy)"]
    JournalTab -- "Chọn bản ghi" --> JournalDetail["JournalDetailScreen (Ghi chú & Xóa)"]

    Home -- "Rút nhanh 1 lá" --> QuestionInput
    ReadingTab -- "Tiếp tục đặt ý định" --> QuestionInput

    subgraph ReadingFlow ["CartaviaDestination.ReadingFlow (Shared ReadingViewModel)"]
        QuestionInput["QuestionInputScreen<br/>(Chủ đề + EmotionalProbe 2x2)"] --> SafetyCheck{"CrisisKeywordFilter"}
        SafetyCheck -- "Có dấu hiệu khủng hoảng" --> Crisis["CrisisSupportScreen"]
        SafetyCheck -- "An toàn" --> Breathe["PauseAndBreatheScreen<br/>(Nhịp thở 4s + Coil Preload)"]
        Breathe -- "popUpTo(inclusive = true)" --> Shuffle["ShuffleAndDrawScreen<br/>(Riffle -> Cut the Deck -> Fan Draw)"]
        Shuffle -- "popUpTo(inclusive = true)" --> Reveal["CardRevealScreen<br/>(3D Flip / Reduced Motion)"]
        Reveal -- "popUpTo(inclusive = true)" --> Result["ReadingResultScreen<br/>(BackHandler -> Home)"]
    end
```

---

## 5. Danh mục Công nghệ Lõi & Kỹ thuật Chủ đạo

### 5.1 Ngăn xếp Công nghệ (Tech Stack)

- **Ngôn ngữ & UI:** Kotlin, Jetpack Compose BOM, Material 3 (tùy biến hoàn toàn qua `CartaviaTheme`), Navigation Compose Type-Safe (`kotlinx-serialization-json`).
- **Kiến trúc & DI:** Clean Architecture + MVVM + `StateFlow`, Dagger Hilt (`@HiltAndroidApp`, `@HiltViewModel`).
- **Lưu trữ cục bộ:** Room Database (`journal_entries`, `legal_consent_log`), Jetpack DataStore Preferences (`ThemeMode` & Legal Gate).
- **Xử lý ảnh:** Coil (`AsyncImage` + `ImageLoader` singleton chia sẻ bộ nhớ đệm).
- **Kiểm thử tự động:** JUnit 4, Robolectric (kiểm thử UI đa kích thước màn hình, Dual Theme, BottomDock, Reversed alignment), Turbine / Coroutines Test, và ADB UI Automator trên thiết bị thật (`TECNO_CLA5`).

### 5.2 Các Kỹ thuật Chủ đạo

1. **Hệ thống Dual Theme (`Warm Obsidian` & `Florentine Vellum`) & Chống nháy khởi động lạnh:**
   - Hỗ trợ nền tối dịu mắt `Warm Obsidian` (`#1C1B19`, chữ ngà `#F4EFE6`, họa tiết vàng sâm-panh `#E2C88B`) và nền giấy cổ `Florentine Vellum` (`#F4EFE6`, chữ mực `#1E1D1A`, đồng khắc `#8C6628`).
   - `ThemePreferencesRepository` lưu `cachedThemeMode` đồng bộ kết hợp `MainActivity` chờ phát giá trị `ThemeMode` đầu tiên từ DataStore trước khi render frame đầu tiên, loại bỏ hoàn toàn hiện tượng lóe Dark Mode khi mở app ở Light Mode.
2. **Ranh giới Song ngữ Hai Tầng (Two-Tier Bilingual Boundary):**
   - Toàn bộ danh pháp Tarot (`Major Arcana`, `Wands/Cups/Swords/Pentacles`, tên 78 lá bài, `Upright`/`Reversed`, tiêu đề 4 tab `CartaviaBottomDock`, tên trải bài) giữ nguyên tiếng Anh với font serif *Cormorant Garamond*.
   - Toàn bộ hướng dẫn nghi thức, bộ lọc chủ đề, câu hỏi tự vấn, gợi ý hành vi (`suggested_action`) và nhật ký dùng tiếng Việt chuẩn dấu với font *Be Vietnam Pro*.
3. **Tính toàn vẹn Rút bài Mật mã học (`SecureRandom`) & Hoạt ảnh 3D có kiểm soát:**
   - `DefaultShuffleEngine` sử dụng `java.security.SecureRandom` cùng thuật toán **Fisher–Yates** và tính độc lập chiều lá (`Upright` / `Reversed` 50/50) *trước khi* hiển thị hiệu ứng lật bài.
   - `CardRevealScreen` dùng `graphicsLayer` với `cameraDistance = 14f * density` cho hiệu ứng lật 3D chân thực, tự động chuyển sang `Crossfade` khi người dùng bật **Reduced Motion** (`ANIMATOR_DURATION_SCALE == 0f`) trên hệ thống.
4. **Tối ưu RAM 4GB & Responsive Đa thiết bị:**
   - Bộ 78 ảnh WebP (`720×1200`) được nạp bất đồng bộ qua Coil với `Bitmap.Config.RGB_565` và kích thước thumbnail giới hạn trong `PauseAndBreatheScreen` để không bao giờ nạp toàn bộ 78 ảnh cùng lúc vào bộ nhớ.
   - `BoxWithConstraints` cùng lưới thích ứng (`GridCells.Adaptive`) đảm bảo hiển thị chuẩn xác trên điện thoại nhỏ (`360dp`), cỡ chữ lớn Accessibility, máy tính bảng và chế độ chia đôi màn hình (Split-Screen).

### 5.3 Kết quả Đo kiểm Thực tế trên Thiết bị `TECNO_CLA5` (Phase 7)

- **Cấu hình thiết bị đo:** `TECNO_CLA5` (`1080×2436`, `7,685 MB` RAM vật lý).
- **Bài kiểm tra áp lực 5 phiên trải bài 3 lá liên tiếp (`Past – Present – Future`):**
  - **Tỷ lệ thành công:** `5/5` phiên hoàn tất, `0` crash trong `logcat`.
  - **Đỉnh bộ nhớ PSS (`dumpsys meminfo`):** Run 1 `211.1 MB` $\rightarrow$ Run 2 `218.4 MB` $\rightarrow$ Run 3 **`219.2 MB` (Peak)** $\rightarrow$ Run 4 `199.5 MB` $\rightarrow$ Run 5 `204.7 MB` (dưới xa ngưỡng trần thích ứng khi chưa nạp tệp `.litertlm`).
  - **Hiệu năng khung hình (`dumpsys gfxinfo`):** `8,250` khung hình, chỉ `46` khung hình giật (`0.56%`), `90th percentile = 25 ms`, `95th percentile = 30 ms`, `99th percentile = 61 ms`.
- **Phân tầng RAM Thích ứng 4GB/8GB (`SlmModelCatalog.resolveRamProfile`) & Đường dẫn Tìm kiếm Kép:**
  - **Tìm kiếm kép:** `LocalSlmRuntime` và `SettingsViewModel` kiểm tra lần lượt `filesDir/models/` và `getExternalFilesDir(null)/models/` (`/sdcard/Android/data/com.cartavia.app/files/models/`) để hỗ trợ đẩy tệp `.litertlm` trực tiếp qua `adb push` không cần root/`run-as`.
  - **Low-RAM Profile (`totalMem <= 4,500 MB`):** Khóa ở `Qwen3-0.6B (Q4)` (vô hiệu hóa chip `Qwen3-1.7B (Q4)` với ghi chú *"Cần thiết bị từ 6GB RAM"*), mặc định CPU-only (`allowGpuDelegate = false`), trần PSS `1,100 MB`, `1,536` context tokens / `400` output tokens.
  - **High-RAM Profile (`totalMem > 4,500 MB`, như `TECNO_CLA5` `7,685 MB`):** Mở khóa cả `Qwen3-0.6B (Q4)`, `Qwen3-1.7B (Q4)` và `Gemma 3-1B (Q4)`, cho phép bật GPU Delegate, trần PSS `1,650 MB`, `2,048` context tokens / `550` output tokens.
- **Kết quả Đo kiểm Thực tế Local SLM (`Qwen3-0.6B.litertlm`, `613,722,264` bytes) trên `TECNO_CLA5` (`7,685 MB` RAM):**
  - **Đường dẫn nạp:** Đã đẩy trực tiếp qua `adb push` vào `/sdcard/Android/data/com.cartavia.app/files/models/qwen3-0.6b-q4.litertlm` (không cần root/`run-as`), UI nhận diện `Qwen3-0.6B (Q4) ✓` và hiển thị hồ sơ `Hiệu năng cao (6GB+) · 2048 ngữ cảnh · 550 đầu ra · Trần PSS 1650 MB`.
  - **Chế độ GPU Delegate (`Backend.GPU()`):** Bộ đệm OpenCL/GL của driver Mali (`GL mtrack`) tăng lên `1,756 MB`, đưa `Peak PSS` lên **`2,402 MB`** (lần 1) / **`2,476 MB`** (lần 2). Cơ chế bảo vệ bộ nhớ `MemoryGuardTriggered` (`> 1,650 MB`) đã kích hoạt chính xác, tự động đóng `Engine`, tắt `useLocalSlm`, hiển thị thông báo *"Vượt ngưỡng RAM an toàn (2402MB > 1650MB). Đã tự động tắt SLM."* và chuyển về Tier 1 (`RuleBasedTarotInterpreter`) với `0` crash.
  - **Chế độ CPU-only (`Backend.CPU()`, `maxNumTokens = 1024`):** `GL mtrack` giảm còn `46.8 MB`, nhưng `Other mmap` (`590.7 MB`) + `Native Heap` (`1,098.9 MB`) đẩy `Total PSS` lên **`1,912.4 MB`** (`1,958,266 KB`) trong quá trình nạp/giải nén trọng số XNNPACK. Điều này chứng minh `Qwen3-0.6B.litertlm` (`585 MB`) vượt ngưỡng trần an toàn `1,650 MB` cho tiến trình chính; khuyến nghị chạy Local SLM trong tiến trình `:slm` tách biệt hoặc dùng gói Q4 nhỏ hơn (`<= 350 MB`), đồng thời giữ **Tier 1 (`RuleBasedTarotInterpreter`)** và **Tier 3 (`Gemini API`)** làm tuyến mặc định ổn định nhất.
- **Khuyến nghị Mô hình Local SLM:**
  - **Thiết bị 4GB RAM chặt:** Dùng **`Qwen3-0.6B (Q4)`** bản nén nhẹ (`<= 350 MB`) hoặc ưu tiên Tier 1 `RuleBasedTarotInterpreter` để giữ tổng PSS dưới `1,100 MB`.
  - **Thiết bị 6GB–8GB+ RAM (như `TECNO_CLA5`):** Cần tách tiến trình `:slm` nếu dùng `Qwen3-0.6B` / `Qwen3-1.7B` (`~1.9 GB` PSS trên CPU), hoặc giữ **Tier 3 (Gemini)** / **Tier 1 (Offline Rule-Based)** mặc định.
- **Kiểm chứng Build Release R8 (`assembleRelease`):**
  - Đã bật `isMinifyEnabled = true` và `isShrinkResources = true` trong `app/build.gradle.kts` kèm quy tắc ProGuard cho `kotlinx.serialization`, Room, Hilt, `com.google.ai.edge.litertlm.**` và OkHttp/Okio trong `app/proguard-rules.pro`.
  - Kết quả `./gradlew assembleRelease` (Gradle `8.11.1`): `BUILD SUCCESSFUL` (`54` tasks, `0` lỗi missing-class hoặc serialization, `lintVitalRelease` đạt chuẩn).
