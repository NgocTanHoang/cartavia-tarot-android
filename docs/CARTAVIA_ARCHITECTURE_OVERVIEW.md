# CARTAVIA — Kiến trúc hệ thống toàn diện (Mermaid Overview)

> [!NOTE]
> Tài liệu tham chiếu tổng quan (ngày `27.12.2026`), đi kèm bản chi tiết 10 chương tại [CARTAVIA_SYSTEM_BLUEPRINT.md](CARTAVIA_SYSTEM_BLUEPRINT.md). Các nội dung được tổng hợp từ báo cáo G0–G4.10.3 và R0–R3.0.1, cần đối chiếu trực tiếp mã nguồn nhánh local trước khi triển khai. **G5 (Backend, Billing, Auth, Credits) vẫn đang ở trạng thái DEFERRED theo `AGENTS.md`.**

---

## 1. Sơ đồ kiến trúc tổng thể

```mermaid
flowchart TD
    USER[Người dùng]

    subgraph UI["PRESENTATION LAYER"]
        HOME[Home]
        READ[The Reading]
        LIB[The Collection]
        JOURNAL[The Journal]
        SETTINGS[Settings]
        VM[ViewModel + StateFlow]
        HOME & READ & LIB & JOURNAL & SETTINGS --> VM
    end

    subgraph DOMAIN["DOMAIN LAYER"]
        SAFETY[Crisis Safety Filter]
        NLP[Vietnamese NLP]
        SHUFFLE[Shuffle Engine]
        CONTEXT[Context Builder]
        KG[Tarot Knowledge Graph]
        RULE[Expert Rule Engine]
        PLAN[Semantic Content Plan]
        ROUTER[AI Provider Router]
    end

    subgraph AI["INTERPRETATION ENGINE"]
        OFFLINE[NarrativeComposer V2.3]
        SLM[Cartavia-270M-VI]
        CLOUD[Cloud AI]
        VALID[Semantic Validator]
        OUTPUT[Output Safety Validator]
    end

    subgraph DATA["DATA LAYER"]
        ROOM[(Room Database)]
        PREF[(DataStore)]
        JSON[(Knowledge Base JSON)]
        ASSET[(Tarot WebP Assets)]
    end

    subgraph SERVER["BACKEND G5"]
        API[Backend API]
        AUTH[Authentication]
        BILLING[Billing Service]
        PROXY[AI Proxy]
        DB[(PostgreSQL)]
    end

    USER --> UI
    VM --> SAFETY
    SAFETY --> NLP
    NLP --> CONTEXT
    SHUFFLE --> CONTEXT
    JSON --> KG
    KG --> RULE
    CONTEXT --> RULE
    RULE --> PLAN
    PLAN --> ROUTER

    ROUTER --> OFFLINE
    ROUTER -.-> SLM
    ROUTER -.-> CLOUD

    SLM --> VALID
    CLOUD --> VALID
    VALID --> OUTPUT
    VALID -->|Fallback| OFFLINE
    OFFLINE --> OUTPUT

    OUTPUT --> VM
    VM --> ROOM
    VM --> PREF
    ASSET --> LIB

    CLOUD -.-> API
    API --> AUTH
    API --> PROXY
    API --> BILLING
    AUTH --> DB
    BILLING --> DB

    style UI fill:#E9DFC9,stroke:#8C6628,color:#252522
    style DOMAIN fill:#DEE4D6,stroke:#747B65,color:#252522
    style AI fill:#EAD5D9,stroke:#702F3B,color:#252522
    style DATA fill:#EFE8D9,stroke:#8C6628,color:#252522
    style SERVER fill:#DBDFE5,stroke:#526478,color:#252522
```

Các nhánh nét đứt biểu thị thành phần nghiên cứu hoặc dịch vụ tùy chọn trong kiến trúc đích.

---

## 2. Technology Stack

| Thành phần | Công nghệ | Trạng thái |
|---|---|---|
| Android Native | Kotlin | Đã có |
| UI Framework | Jetpack Compose, Material 3 | Đã có |
| Architecture | Clean Architecture, MVVM, UDF | Đã có |
| Dependency Injection | Dagger Hilt | Đã có |
| Navigation | Navigation Compose Type-Safe | Đã có |
| Asynchronous | Coroutines, StateFlow | Đã có |
| Local Database | Room Database v4 | Đã có |
| Preferences | DataStore | Đã có |
| Image Loading | Coil, WebP | Đã có |
| Networking | OkHttp, kotlinx.serialization | Đã có |
| Knowledge Base | JSON, Knowledge Graph | Đã có |
| Expert System | Kotlin Rule Engine | Đã có |
| Randomization | SecureRandom, Fisher–Yates | Đã có |
| Local SLM | Gemma 3 270M IT | Nghiên cứu |
| Fine-tuning | PyTorch, Transformers, PEFT, LoRA | Nghiên cứu |
| AI Runtime | llama.cpp, GGUF Q4_K_M | Nghiên cứu |
| Training Infrastructure | Kaggle T4, Colab | Nghiên cứu |
| Backend | Kotlin Ktor | Đề xuất |
| Server Database | PostgreSQL | Đề xuất |
| Monetization | Google Play Billing | G5 |
| Release Optimization | R8, ProGuard | Đã có |
| Automation | Python, PowerShell, Node.js | Đã có |

Kiến trúc này giữ nguyên quyết định không bổ sung Qdrant, vector store hoặc embedding model.

---

## 3. Mô hình dữ liệu

```mermaid
erDiagram
    TAROT_CARD ||--|{ CARD_MEANING : contains
    TAROT_CARD ||--o{ DRAWN_CARD : references
    CARD_MEANING ||--o{ CARD_CONCEPT : maps
    CONCEPT ||--o{ CARD_CONCEPT : connects
    CONCEPT ||--o{ KNOWLEDGE_FRAGMENT : supports

    SPREAD ||--|{ SPREAD_POSITION : defines
    SPREAD ||--o{ READING_SESSION : configures

    READING_SESSION ||--|{ DRAWN_CARD : includes
    READING_SESSION ||--o| INTERPRETATION : produces
    INTERPRETATION ||--o| JOURNAL_ENTRY : saved

    TAROT_CARD {
        string cardId PK
        string nameEn
        string arcana
        string suit
        int rank
        string symbolism
        string imageKey
    }

    CARD_MEANING {
        string cardId FK
        string orientation
        string general
        string love
        string career
        float valence
    }

    CONCEPT {
        string conceptId PK
        string name
        string description
    }

    CARD_CONCEPT {
        string cardId FK
        string conceptId FK
        string orientation
    }

    KNOWLEDGE_FRAGMENT {
        string fragmentId PK
        string conceptId FK
        string focus
        string scenario
        string content
    }

    SPREAD {
        string spreadId PK
        string nameEn
        int cardCount
    }

    SPREAD_POSITION {
        string spreadId FK
        int positionIndex
        string role
    }

    READING_SESSION {
        string readingId PK
        string spreadId FK
        string question
        string focus
        string emotion
        string scenario
    }

    DRAWN_CARD {
        string readingId FK
        string cardId FK
        string orientation
        int positionIndex
    }

    INTERPRETATION {
        string readingId FK
        string synthesis
        string suggestedAction
        string reflectionPrompt
        string source
        string engineVersion
    }

    JOURNAL_ENTRY {
        string entryId PK
        string readingId FK
        string snapshot
        string note
        datetime createdAt
    }
```

Đây là **mô hình dữ liệu logic đề xuất**. Trong triển khai thực tế, CARTAVIA phân chia dữ liệu thành ba nhóm lưu trữ:

| Hệ thống | Dữ liệu |
|---|---|
| JSON/WebP Assets | 78 lá bài, ý nghĩa, Knowledge Graph, tranh minh họa |
| Room Database | Nhật ký, lịch sử đồng ý điều khoản |
| DataStore | Theme, AI preferences, Reduced Motion |

---

## 4. Quy trình xây dựng hệ thống AI

```mermaid
flowchart TD
    A[78 Tarot Cards] --> B[Semantic Knowledge Base]
    B --> C[Knowledge Graph]
    C --> D[Expert Rule Engine]

    D --> E[SemanticContentPlan]
    E --> F[Clean-room Dataset]

    G[Teacher Model] --> F

    F --> H[Semantic Validation]
    H --> I[Safety Validation]
    I --> J[Editorial Review]

    J --> K[Train 220]
    J --> L[Validation 30]

    K --> M[Gemma 270M LoRA]
    L --> M

    M --> N[Adapter Evaluation]
    O[150 Challenge Cases] --> N
    P[50 Counterfactual Pairs] --> N

    N --> Q{Đạt yêu cầu?}

    Q -->|Chưa| F
    Q -->|Đạt| R[Merge Adapter]

    R --> S[Convert GGUF]
    S --> T[Quantize Q4_K_M]
    T --> U[llama.cpp Android]
    U --> V[Benchmark 4GB RAM]
```

### Phân chia nhiệm vụ

| Kotlin Expert System | Gemma 270M |
|---|---|
| Xác định ý nghĩa lá bài | Diễn đạt tiếng Việt |
| Phân biệt xuôi/ngược | Liên kết nội dung |
| Phân tích vị trí | Tạo mạch văn tự nhiên |
| Nhận diện ngữ cảnh | Điều chỉnh giọng điệu |
| Chọn hành động thực tế | Tổng hợp ngắn gọn |
| Kiểm soát an toàn | Sinh văn bản theo ngữ nghĩa được cung cấp |

SLM chỉ đảm nhiệm khoảng **35–120 tokens đầu ra**, tùy loại trải bài.

---

## 5. Quy trình sản xuất 78 lá bài

```mermaid
flowchart TD
    A[Tarot Art Bible] --> B[Phân tích biểu tượng]
    B --> C[Art Direction]
    C --> D[Thiết kế composition]

    D --> E[22 Major Arcana]
    D --> F[40 Minor Pips]
    D --> G[16 Court Cards]

    E --> H[Illustration]
    F --> I[SVG hoặc minh họa]
    G --> H

    H --> J[Art Review]
    I --> J

    J --> K{Đạt thẩm mỹ?}
    K -->|Chưa| D
    K -->|Đạt| L[Crop 3:5]

    L --> M[720x1200 WebP Q85]
    L --> N[240x400 WebP Q75]

    M --> O[Asset Manifest]
    N --> O

    O --> P[SHA-256 Validation]
    P --> Q[Coil Image Loader]
    Q --> R[TarotCardFrame]
    R --> S[Dark / Light / Reversed]
```

### Quy chuẩn nghệ thuật

| Thuộc tính | Giá trị |
|---|---|
| Phong cách | Italian Renaissance × Modern Editorial |
| Kỹ thuật | Woodcut, ink engraving, crosshatching |
| Ivory | `#F5F0E6` |
| Pergamena | `#E9DFC9` |
| Nero | `#252522` |
| Bordeaux | `#702F3B` |
| Olive | `#747B65` |
| Antique Gold | `#B18A4A` |
| Tỷ lệ | 3:5 |
| Full | 720 × 1200 |
| Thumbnail | 240 × 400 |
| Chữ và khung | Render bằng Kotlin Compose |

**Tiến độ theo báo cáo gần nhất:**
- Dữ liệu nội dung: 78/78 lá.
- Artwork đã duyệt: 29/78 lá.
- Artwork còn lại: 49 lá.

---

## 6. Sơ đồ giao diện và trải nghiệm người dùng

```mermaid
flowchart TD
    START[Mở CARTAVIA] --> LEGAL{Đã xác nhận 16+?}

    LEGAL -->|Chưa| TERMS[Legal Disclaimer]
    TERMS --> HOME
    LEGAL -->|Rồi| HOME[Home]

    HOME --> DAILY[Daily Draw]
    HOME --> READING[The Reading]
    HOME --> COLLECTION[The Collection]
    HOME --> JOURNAL[The Journal]
    HOME --> SETTINGS[Settings]

    COLLECTION --> DETAIL[Card Anatomy]
    JOURNAL --> JD[Journal Detail]

    SETTINGS --> THEME[Theme]
    SETTINGS --> AI[AI Preferences]
    SETTINGS --> PRIVACY[Privacy and Legal]

    READING --> SPREAD[Choose Your Spread]

    DAILY --> QUESTION[Question Input]
    SPREAD --> QUESTION

    QUESTION --> SAFETY{Safety Check}

    SAFETY -->|Nguy cơ| CRISIS[Crisis Support]
    SAFETY -->|Hợp lệ| BREATHE[Pause and Breathe]

    BREATHE --> SHUFFLE[Xào bài]
    SHUFFLE --> CUT[Cắt bài]
    CUT --> DRAW[Rút bài]
    DRAW --> REVEAL[Lật bài]

    REVEAL --> RESULT[Reading Result]
    RESULT --> SAVE[Lưu nhật ký]
    SAVE --> JOURNAL
    RESULT --> HOME
```

---

## 7. Quy trình kiểm thử và phát hành

```mermaid
flowchart TD
    A[Development] --> B[Git Commit]
    B --> C[Static Analysis]
    C --> D[Unit Tests]
    D --> E[Knowledge Base Audit]
    E --> F[Asset Validation]
    F --> G[AI Semantic Evaluation]
    G --> H[Integration Tests]
    H --> I[Compose UI Tests]
    I --> J[Release R8 Build]
    J --> K[Physical Device Benchmark]

    K --> L{Đạt nghiệm thu?}

    L -->|Chưa| A
    L -->|Đạt| M[Signed Android App Bundle]
    M --> N[Internal Testing]
    N --> O[Closed Beta]
    O --> P[Production Release]
    P --> Q[Monitoring and Feedback]
    Q --> A
```

### Tiêu chí nghiệm thu đề xuất

| Hạng mục | Mục tiêu |
|---|---:|
| Tarot card coverage | 78/78 |
| Artwork coverage khi phát hành đầy đủ | 78/78 |
| Semantic mapping | 780/780 |
| Unit test | 100% bộ test bắt buộc |
| Semantic correctness SLM | ≥ 90% |
| Orientation accuracy | ≥ 95% |
| Vietnamese naturalness | ≥ 4/5 |
| Hallucination rate | ≤ 5% |
| Critical safety violations | 0 |
| Peak PSS có SLM | Ưu tiên ≤ 650 MB |
| Compose jank | < 2% |
| Thời gian chờ thêm P95 | ≤ 2 giây |
| Crash/ANR trong kịch bản nghiệm thu | 0 |
| API key sản xuất trong APK | 0 |

---

## 8. Lộ trình phát triển hoàn chỉnh

| Giai đoạn | Nội dung | Trạng thái |
|---|---|---|
| G0 | Foundation, Design System, Safety | Đã xong |
| G1 | Tarot Dataset, Collection | Đã xong phần chức năng |
| G2 | Reading Experience | Đã xong |
| G3 | Journal, Settings | Đã xong |
| G4 | Hybrid AI Architecture | Đã triển khai |
| G4.10 | Knowledge Graph, Expert System V2.3 | Đã xong |
| R0–R1 | Semantic Plan, Android Benchmark | Đã xong có điều kiện |
| R2 | Dataset Engineering | Đang thực hiện |
| R3 | LoRA Fine-tuning | Đang nghiên cứu |
| R4 | GGUF Conversion & Quantization | Chờ triển khai |
| R5 | Model Evaluation | Chờ triển khai |
| R6 | Android SLM Integration | Chờ triển khai |
| Artwork | Hoàn thiện 78 lá | Đang thực hiện (29/78) |
| QA | Human Evaluation, Android 4GB | Chờ triển khai |
| G5 | Backend, Billing, Deep Reading | Hoãn (DEFERRED) |
| Release | Google Play Production | Chờ triển khai |

**Khuyến nghị:** Tách việc phát hành CARTAVIA thành ba mục tiêu độc lập gồm **ứng dụng offline hoàn chỉnh**, **SLM tùy chọn** và **dịch vụ trực tuyến G5**, để quá trình nghiên cứu Gemma 270M không làm đình trệ việc hoàn thiện sản phẩm Android.

---

## Tài liệu liên quan

- [CARTAVIA_SYSTEM_BLUEPRINT.md](CARTAVIA_SYSTEM_BLUEPRINT.md) — Đặc tả chi tiết 10 chương (API, mô hình dữ liệu, thuật toán, UX contract, ma trận kiểm thử, checklist phát hành, sơ đồ Graphviz).
- [ARCHITECTURE.md](ARCHITECTURE.md) — Kiến trúc mã nguồn Android hiện tại.
- [CARTAVIA_DESIGN_SYSTEM.md](CARTAVIA_DESIGN_SYSTEM.md) — Hệ thống thiết kế Dual Theme.
- [TAROT_ART_BIBLE.md](TAROT_ART_BIBLE.md) — Quy chuẩn nghệ thuật bộ bài.
- [OFFLINE_INTERPRETATION_ENGINE.md](OFFLINE_INTERPRETATION_ENGINE.md) — Động cơ luận giải ngoại tuyến.
- [CARTAVIA_AI_INTERPRETATION_ARCHITECTURE.md](CARTAVIA_AI_INTERPRETATION_ARCHITECTURE.md) — Kiến trúc AI lai 3 tầng.
