# ĐẶC TẢ KIẾN TRÚC ĐỘNG CƠ LUẬN GIẢI TAROT LAI 3 TẦNG — CARTAVIA
**(`docs/CARTAVIA_AI_INTERPRETATION_ARCHITECTURE.md`)**

**Trạng thái:** Đặc tả Kỹ thuật Chuẩn (Specification Only — Không thay đổi mã nguồn)  
**Phiên bản:** 1.0  
**Phạm vi áp dụng:** Nền tảng Android Native (Kotlin, Jetpack Compose, Clean Architecture, tối ưu cho phân khúc tối thiểu **4GB RAM**, kiểm chuẩn thực tế trên thiết bị `TECNO_CLA5` với `7,685 MB` RAM vật lý)

---

## 1. Kiến trúc Hệ thống & Ma trận Suy giảm 3 Tầng (3-Tier Degradation Matrix)

Động cơ luận giải của **CARTAVIA** được thiết kế theo nguyên tắc **Graceful Degradation (Suy giảm mềm dẻo)** dựa trên Strategy Pattern (`ReadingInterpreter` triển khai bởi `AiProviderRouter`), đảm bảo người dùng luôn nhận được bài luận giải trọn vẹn, tự nhiên và an toàn trong mọi điều kiện mạng, hạn mức API hoặc giới hạn phần cứng.

### 1.1 Sơ đồ Điều phối Tổng thể

```mermaid
flowchart TD
    Input["ReadingInput (Spread, DrawnCards, Focus, EmotionalProbe, UserQuestion)"] --> L1{"Layer 1: InputSafetyFilter<br/>(CrisisKeywordFilter)"}
    L1 -- "Phát hiện khủng hoảng" --> Crisis["CrisisSupportScreen<br/>(Dừng xào/rút bài & Không gọi AI)"]
    L1 -- "An toàn" --> Context["ContextBuilder<br/>(Xây dựng hồ sơ ngữ cảnh & Tải Knowledge Base)"]
    Context --> Route{"Chọn Tầng Luận Giải<br/>(Mạng + Tùy chọn + Phần cứng)"}

    Route -- "Online + Bật AI + Có Proxy/Quota" --> Tier3["Tier 3: Online Deep<br/>(Gemini Backend Proxy + Structured Output)"]
    Route -- "Offline + Bật Local SLM + RAM >= 4GB" --> Tier2["Tier 2: Offline Upgrade<br/>(Local SLM via LiteRT-LM / llama.cpp)"]
    Route -- "Mặc định / Dự phòng cuối" --> Tier1["Tier 1: Baseline Offline<br/>(RuleBasedInterpreter + 5-Part KB)"]

    Tier3 -- "Lỗi mạng / 429 / Timeout" --> Tier2Check{"Local SLM sẵn sàng?"}
    Tier2Check -- "Có" --> Tier2
    Tier2Check -- "Không" --> Tier1
    Tier2 -- "OOM / Timeout / Lỗi" --> Tier1

    Tier3 --> L3["Layer 3: OutputSafetyValidator"]
    Tier2 --> L3
    Tier1 --> L3
    L3 -- "Hợp lệ" --> Result["ReadingInterpretation"]
    L3 -- "Vi phạm ràng buộc" --> SafeCopy["Fallback sang Curated Safe Copy (Tier 1)"]
```

### 1.2 Ma trận Suy giảm 3 Tầng (3-Tier Degradation Matrix)

| Tiêu chí | Tier 1: Baseline (Offline Rule-Based) | Tier 2: Offline Upgrade (Local SLM) | Tier 3: Online Deep (Gemini Backend Proxy) |
| :--- | :--- | :--- | :--- |
| **Tên thành phần** | `RuleBasedTarotInterpreter` | `LocalSlmInterpreter` | `CartaviaAiBackendClient` / `ResilientReadingInterpreter` |
| **Điều kiện kích hoạt** | Luôn sẵn sàng (100% thiết bị, 0 MB model phụ) | Offline hoặc Tier 3 lỗi, người dùng bật SLM & thiết bị đạt ngưỡng RAM | Có Internet, người dùng bật AI, còn hạn mức (quota) từ Backend Proxy |
| **Công nghệ cốt lõi** | `ContextBuilder` + `TarotKnowledgeBase` + `TemplateComposer` | **LiteRT-LM** (ưu tiên) hoặc `llama.cpp` JNI fallback; `Qwen3-0.6B` / `Qwen3-1.7B` / `Gemma 3-1B` (INT4/Q4_K_M) | Backend Proxy (Cloud Run / Edge Worker) gọi Gemini API với `responseSchema` (Structured Output) |
| **Ràng buộc ngữ cảnh** | Tất định (Deterministic), không tốn token | Tối đa **`2,048` context tokens**, đầu ra **`400–600` output tokens**, **tối đa 1 request đồng thời** (`Mutex`), nạp theo nhu cầu (on-demand) | Context đầy đủ câu hỏi + lịch sử gần đây + KB metadata; timeout `12s` |
| **Bảo mật API Key** | Không dùng khóa | Không dùng khóa | API Key lưu hoàn toàn trên **Server-Side Proxy**; **không bao giờ nhúng production API key vào client APK** |
| **Độ trễ mục tiêu** | `< 30 ms` | `< 8–15 giây` (nạp lạnh + sinh văn bản trên 4GB RAM) | `1.5–4 giây` |
| **Cơ chế dự phòng** | Không cần (tầng nền cuối cùng) | Tự động giải phóng model & hạ xuống **Tier 1** nếu `OOM` hoặc quá giờ | Hạ xuống **Tier 2** (nếu khả dụng) hoặc **Tier 1** |

### 1.3 Hợp đồng Giao diện Kotlin (Specification Contract)

```kotlin
enum class InterpretationTier {
    TIER_1_RULE_BASED,
    TIER_2_LOCAL_SLM,
    TIER_3_CLOUD_PROXY
}

interface TarotInterpretationEngine {
    val tier: InterpretationTier
    suspend fun isAvailable(): Boolean
    suspend fun interpret(context: ReadingContext): Result<ReadingInterpretation>
}

interface InterpretationOrchestrator {
    suspend fun generate(input: ReadingInput): OrchestratedReadingResult
}
```

---

## 2. Đặc tả Cơ sở Tri thức Tarot 5 Phần (`assets/tarot/`)

Thay vì phụ thuộc vào văn bản cứng lặp lại, tầng dữ liệu tri thức được tách thành **5 tệp JSON chuẩn hóa** dưới `app/src/main/assets/tarot/` để phục vụ đồng thời cho **Tier 1** (lắp ghép đa biến thể), **Tier 2** (chọn lọc ngữ cảnh gọn cho `2,048` tokens), và **Tier 3** (cung cấp ground-truth symbolism cho Gemini).

### 2.1 `tarot_cards_vi.json` — Kho 78 Lá Bài Đa Biến Thể

Mỗi lá bài (22 Major Arcana + 56 Minor Arcana) chứa đầy đủ sắc thái `upright` / `reversed`, biểu tượng học, 5 lĩnh vực, ảnh hưởng theo vị trí và điều kiện loại trừ ngữ cảnh (`do_not_apply_when`):

```json
{
  "schema_version": "2.0",
  "cards": [
    {
      "id": "major_17",
      "card_number": 17,
      "roman_numeral": "XVII",
      "name_en": "The Star",
      "name_vi": "Ngôi Sao",
      "arcana": "MAJOR",
      "suit": "NONE",
      "element": "AIR",
      "symbolism": "Người phụ nữ rót hai bình nước xuống mặt hồ và đất khô dưới bầu trời tám ngôi sao.",
      "upright": {
        "core_keywords": ["Hy vọng", "Chữa lành", "Sáng tỏ"],
        "positive_nuances": ["Sự bình tĩnh sau giông bão", "Niềm tin tự nhiên trở lại"],
        "challenging_nuances": ["Dễ lý tưởng hóa quá mức nếu thiếu bước thực tế"],
        "domains": {
          "general": ["Biến thể 1...", "Biến thể 2..."],
          "love": ["Biến thể 1...", "Biến thể 2..."],
          "career": ["Biến thể 1...", "Biến thể 2..."],
          "family": ["Biến thể 1..."],
          "inner_growth": ["Biến thể 1..."]
        },
        "position_influences": {
          "past": "Giai đoạn bạn bắt đầu bước ra khỏi sự mệt mỏi cũ.",
          "present": "Khoảng lặng giúp bạn nhìn rõ điều thực sự quan trọng.",
          "advice": "Giữ nhịp độ nhẹ nhàng và tin vào tiến trình hồi phục tự nhiên."
        },
        "do_not_apply_when": ["crisis_acute", "urgent_medical_decision"],
        "suggested_action": "Hãy dành năm phút yên tĩnh ghi lại một điều khiến bạn thấy nhẹ lòng nhất trong hôm nay.",
        "reflection_prompt": "Điều gì đang lặng lẽ nuôi dưỡng lại niềm tin bên trong bạn?"
      },
      "reversed": { }
    }
  ]
}
```

### 2.2 `spreads.json` — Cấu hình Trải bài & Vai trò Vị trí

Định nghĩa cấu trúc các trải bài (`One Card`, `Past – Present – Future`, `Situation – Challenge – Advice`, `Five-Card Cross`) và vai trò ngữ nghĩa của từng khe (`slot_role`):

```json
{
  "spreads": [
    {
      "id": "THREE_CARD_FLOW",
      "title_en": "Past – Present – Future",
      "card_count": 3,
      "slots": [
        { "index": 0, "slot_role": "past", "label_vi": "Quá khứ", "prompt_vi": "Nền tảng dẫn đến hiện tại" },
        { "index": 1, "slot_role": "present", "label_vi": "Hiện tại", "prompt_vi": "Tâm thế và điểm tựa lúc này" },
        { "index": 2, "slot_role": "future", "label_vi": "Hướng mở", "prompt_vi": "Khả năng chuyển biến phía trước" }
      ]
    }
  ]
}
```

### 2.3 `scenarios.json` — Kịch bản Đời sống Chi tiết

Ánh xạ câu hỏi hoặc chủ đề của người dùng vào các kịch bản tâm lý thực tế thuộc 4 nhóm: **Love**, **Career**, **Family**, và **Emotional/Personal Growth**:

```json
{
  "scenarios": [
    {
      "id": "career_burnout_crossroads",
      "domain": "CAREER",
      "keywords_vi": ["kiệt sức", "áp lực", "chuyển việc", "mất động lực"],
      "tone_framing_vi": "Ưu tiên thừa nhận sự quá tải trước khi gợi ý điều chỉnh ranh giới công việc.",
      "focus_angle_vi": "Cân bằng năng lượng và tái định nghĩa mục tiêu ngắn hạn"
    }
  ]
}
```

### 2.4 `combinations.json` — Quy tắc Tương tác & Động lực Lá bài

Quy định logic tổng hợp đa lá ở **Tier 1** và cung cấp tín hiệu tóm tắt cho **Tier 2 / Tier 3**:

- **`elemental_rules`:** Tương tác giữa 4 nguyên tố `FIRE` (Wands), `WATER` (Cups), `AIR` (Swords), `EARTH` (Pentacles) — ví dụ: *Thiếu `EARTH` trong trải bài 3+ lá $\rightarrow$ gợi ý neo vào hành động thực tế*.
- **`valence_trajectory_rules`:** Phân tích độ dốc `valenceDelta` (`ASCENDING_RECOVERY`, `SUSTAINED_MOMENTUM`, `DESCENDING_CAUTION`, `INTERNAL_CONTEMPLATION`, `BALANCED_EQUILIBRIUM`).
- **`orientation_ratio_rules`:** Tỷ lệ `Upright` / `Reversed` (hướng ngoại vs. hướng nội).
- **`high_impact_pairs`:** Các cặp lá đặc biệt khi xuất hiện cùng nhau (ví dụ: `The Tower` + `The Star` $\rightarrow$ *Đổ vỡ cấu trúc cũ mở đường cho sự hồi phục*).

```json
{
  "high_impact_pairs": [
    {
      "card_ids": ["major_16", "major_17"],
      "pair_title": "The Tower + The Star",
      "synthesis_vi": "Sau biến động làm lung lay thói quen cũ, một khoảng sáng mới đang dần hình thành để bạn tái thiết bình tĩnh hơn."
    }
  ],
  "elemental_rules": [
    {
      "condition": "missing_earth_in_multi_card",
      "guidance_suffix_vi": "Hãy chọn một việc cụ thể có thể chạm tay vào trong hôm nay để giữ nhịp ổn định."
    }
  ]
}
```

### 2.5 `templates_vi.json` — Khung Kể chuyện 6 Phần & Chống Lặp Từ vựng

Cấu trúc bài luận giải chuẩn hóa 6 phần của **RuleBasedInterpreter (Tier 1)** kèm cơ chế **Lexical Deduplication** (theo dõi tập cụm từ mở đầu/liên kết đã dùng trong phiên để không lặp cấu trúc câu giữa các khe bài):

1. `opening_empathy` (Thừa nhận tâm thế / câu hỏi / `EmotionalProbe`)
2. `holistic_arc` (Bức tranh tổng thể từ `combinations.json` + tỷ lệ `Upright`/`Reversed`)
3. `slot_reflections` (Luận giải từng vị trí theo `position_influences` + `domains` + chống lặp từ)
4. `nuance_balance` (Cân bằng giữa `positive_nuances` và `challenging_nuances`)
5. `suggested_action` (1 bước nhỏ thực tế `25–40` từ tiếng Việt)
6. `reflection_prompt` (1 câu hỏi tự phản tư mở)

---

## 3. Kiến trúc An toàn & Chặn Khủng hoảng 3 Lớp (3-Layer Safety Architecture)

### Lớp 1: `InputSafetyFilter` (Chặn cục bộ trước khi chạy bất kỳ Engine nào)
- **Thực thi bởi:** `CrisisKeywordFilter` (chạy đồng bộ trên thiết bị, `0` độ trễ mạng).
- **Phạm vi phát hiện:** Chuẩn hóa Unicode/tiếng Việt không dấu & có dấu, phát hiện từ khóa tự hại, tự tử, bạo lực cấp tính hoặc tình huống khẩn cấp y tế/tâm lý.
- **Hành động:** Hủy ngay luồng xào/rút bài (`precomputedDraws = emptyList()`), **tuyệt đối không gửi văn bản lên Tier 2 hay Tier 3**, điều hướng thẳng tới `CrisisSupportScreen` kèm đường dây hỗ trợ khẩn cấp tại Việt Nam.

### Lớp 2: Ràng buộc Sinh văn bản & System Prompt Chuẩn hóa (Versioned System Prompt)
Áp dụng cho cả **Tier 2 (Local SLM)** và **Tier 3 (Gemini Backend Proxy)**:
- **Phiên bản hóa:** `SYSTEM_PROMPT_VERSION = "cartavia-vi-1.0"`.
- **Các điều cấm tuyệt đối:**
  1. Cấm tiên tri định mệnh (*"chắc chắn sẽ xảy ra"*, *"vũ trụ đã an bài"*, *"số phận ấn định"*).
  2. Cấm đọc tâm trí bên thứ ba (*"người ấy chắc chắn đang nghĩ..."*, *"họ sẽ quay lại vào ngày..."*).
  3. Cấm tư vấn y tế, chẩn đoán tâm lý, tư vấn pháp lý hoặc đầu tư tài chính.
  4. Cấm ra lệnh áp đặt (*"Bạn phải..."*, *"Bắt buộc..."*, *"Đừng bao giờ..."*).
- **Ràng buộc song ngữ:** Giữ nguyên tiếng Anh đối với tên lá bài, tên trải bài và `Upright`/`Reversed`; toàn bộ nội dung luận giải dùng tiếng Việt tự nhiên, cân bằng, độ dài `suggested_action` trong khoảng `25–40` từ.

### Lớp 3: `OutputSafetyValidator` (Kiểm định Đầu ra & Safe Fallback)
Chạy cục bộ trên Android trước khi đưa `ReadingInterpretation` lên UI:
1. **Kiểm tra cấu trúc Schema:** Xác minh đủ các trường bắt buộc (`overallSynthesis`, `positionInterpretations.size == spread.cardCount`, `combinedGuidance`, `reflectionPrompt`) và không rỗng.
2. **Quét biểu thức cấm (`ProhibitedPhraseScanner`):** Kiểm tra đầu ra của Tier 2 / Tier 3 xem có chứa cụm từ mê tín, khẳng định tuyệt đối hoặc lời khuyên chuyên môn trái phép không.
3. **Hành động khi vi phạm:** Từ chối bản sinh AI đó và **hạ cánh im lặng (silent fallback)** về bản `Curated Safe Copy` từ **Tier 1 (`RuleBasedInterpreter`)**, không hiển thị thông báo lỗi kỹ thuật gây gián đoạn trải nghiệm người dùng.

---

## 4. Giao thức Kiểm chuẩn RAM 4GB & Hợp đồng Android (`TECNO_CLA5`)

Để **Tier 2 (Local SLM)** có thể vận hành an toàn trên các thiết bị phổ thông RAM 4GB (như `TECNO_CLA5` — Android, `1080×2436`) mà không bị hệ điều hành **LMK (Low Memory Killer)** chấm dứt tiến trình, mọi bản build tích hợp SLM phải vượt qua giao thức kiểm chuẩn sau:

| Chỉ số Kiểm chuẩn (Benchmark Metric) | Ngưỡng Mục tiêu (Target) | Phương pháp Đo & Ràng buộc Kỹ thuật |
| :--- | :--- | :--- |
| **Đỉnh bộ nhớ PSS toàn app (`Peak PSS`)** | **`<= 1.4 GB`** | Đo qua `adb shell dumpsys meminfo com.cartavia.app` trên thiết bị phân khúc tối thiểu 4GB RAM (và thiết bị kiểm chuẩn `TECNO_CLA5` `7,685 MB` RAM) trong suốt chu trình nạp model + sinh 600 tokens + cuộn `CardRevealScreen` (5 lá). |
| **Thời gian nạp lạnh Model (`Cold Load`)** | **`<= 4.0 giây`** | Đo từ lúc người dùng bấm xác nhận nạp SLM tới khi sẵn sàng sinh token đầu tiên (`mmap` weights, giải phóng ngay khi rời màn hình kết quả hoặc nhận `onTrimMemory(TRIM_MEMORY_RUNNING_LOW)`). |
| **Tốc độ sinh (`Throughput`)** | **`>= 8–12 tokens/giây`** | Đo trên 4 nhân CPU hiệu năng / GPU delegate của `TECNO_CLA5` với `2,048` context tokens và `400–600` output tokens. |
| **Tỷ lệ bị OS kill (`LMK Kill Rate`)** | **`0%`** (0/20 phiên liên tiếp) | Chạy bài test tự động 20 phiên liên tiếp (chuyển đổi giữa `The Collection` 78 lá Coil `RGB_565` và phiên luận giải SLM); bắt buộc dùng `Mutex` bảo đảm chỉ 1 request SLM tại một thời điểm. |
| **Khởi động app ở Tier 1 (Không bật SLM)** | **`<= 180 MB PSS`** | Model SLM không được nạp vào RAM lúc khởi động (`on-demand loading only`), đảm bảo tốc độ mở app tức thì cho đa số người dùng. |

### 4.1 Kết quả Đo kiểm Thực tế (Observed Telemetry trên `TECNO_CLA5`)

- **5 phiên trải bài 3 lá liên tiếp (`adb shell dumpsys meminfo com.cartavia.app`, Tier 1):** `211.1 MB` / `218.4 MB` / **`219.2 MB` (Peak)** / `199.5 MB` / `204.7 MB` (`0%` OS kill, `0` crash).
- **Đo kiểm thực tế Tier 2 (`Qwen3-0.6B.litertlm`, `585 MB` qua `/sdcard/Android/data/com.cartavia.app/files/models/`):**
  - **GPU Delegate (`Backend.GPU()`):** `GL mtrack` tăng lên `1,756 MB`, `Peak PSS` đạt **`2,402 MB`**. Cơ chế `MemoryGuardTriggered` (`> 1,650 MB`) tự động ngắt SLM và fallback an toàn về `RuleBasedTarotInterpreter` (`0` crash).
  - **CPU-only (`Backend.CPU()`, `maxNumTokens = 1024`):** `GL mtrack` chỉ `46.8 MB`, nhưng `Other mmap` (`590.7 MB`) + `Native Heap` (`1,098.9 MB`) đạt **`1,912.4 MB` PSS** (`1,958,266 KB`), vượt trần `1,650 MB` trong tiến trình chính. Do đó, bản phát hành giữ **Tier 1 (`RuleBasedTarotInterpreter`)** và **Tier 3 (`Gemini`)** làm tuyến chính ổn định; Local SLM chỉ kích hoạt tùy chọn khi thiết bị có gói model nén nhẹ phù hợp hoặc ở tiến trình `:slm` riêng biệt.
- **Độ mượt khung hình (`adb shell dumpsys gfxinfo com.cartavia.app`):** `8,250` frames rendered, **`46` janky frames (`0.56%`)**, `90th = 25ms`, `95th = 30ms`, `99th = 61ms`.
- **Phân tầng RAM Thích ứng 4GB/8GB & Đường dẫn Kép (`SlmModelCatalog`):**
  - **Đường dẫn kép:** Kiểm tra cả `filesDir/models/` và `getExternalFilesDir(null)/models/` (`/sdcard/Android/data/com.cartavia.app/files/models/`) để hỗ trợ đẩy `.litertlm` qua `adb push` không cần root/`run-as`.
  - **Low-RAM (`totalMem <= 4,500 MB`):** Chỉ cho phép `Qwen3-0.6B (Q4)`, khóa GPU Delegate (`CPU-only`), trần PSS `1,100 MB`, `1,536` context / `400` output tokens.
  - **High-RAM (`totalMem > 4,500 MB`, như `TECNO_CLA5` `7,685 MB`):** Mở khóa `Qwen3-1.7B (Q4)` và GPU Delegate, trần PSS `1,650 MB`, `2,048` context / `550` output tokens.
- **Khuyến nghị chọn Model:** `Qwen3-0.6B (Q4)` (~450 MB) cho máy RAM 4GB chặt; `Gemma 3-1B (Q4)` (~750 MB) cho cấu hình cân bằng; `Qwen3-1.7B (Q4)` (~1,050 MB) cho máy 6–8GB RAM như `TECNO_CLA5` (`7,685 MB`).
