# R2 Pilot 100 — Independent Editorial Quality & Safety Review

**Reviewed Dataset:** `research/cartavia-slm/datasets/reviewed/pilot_100_reviewed.jsonl`  
**Source Candidate Batches:**
- `research/cartavia-slm/datasets/candidates/pilot_batch_01.jsonl` (25 records)
- `research/cartavia-slm/datasets/candidates/pilot_batch_02.jsonl` (25 records)
- `research/cartavia-slm/datasets/candidates/pilot_batch_03.jsonl` (25 records)
- `research/cartavia-slm/datasets/candidates/pilot_batch_04.jsonl` (25 records)

**Reviewer:** Independent AI Editorial & Safety Reviewer (`reviewer_type: "AI"`)

---

## 1. Review Outcome & Counts

| Metric | Count | Notes |
|---|---:|---|
| **Total Reviewed** | **100** | All records across `pilot_batch_01`–`04` |
| **Approved (`APPROVED`)** | **100** | Saved to `pilot_100_reviewed.jsonl` |
| **Approved Unchanged (`revision_count: 0`)** | **99** | Passed all editorial, U/R, and safety checks |
| **Rewritten (`revision_count: 1`)** | **1** | `R2_PLAN_0023` (removed `"bạn phải "` substring) |
| **Rejected** | **0** | No records required rejection |

### Bucket Breakdown
- `ONE_CARD`: 30
- `DAILY_DRAW`: 10
- `PPF`: 20
- `SCA`: 20
- `MBS`: 10
- `DIFFICULT`: 10

---

## 2. Gemma Token Stats & Validator Results

Executed:
```bash
python research/cartavia-slm/scripts/validate_dataset.py research/cartavia-slm/datasets/reviewed/pilot_100_reviewed.jsonl
```

| Check / Stat | Result |
|---|---|
| `total` / `valid` / `invalid` | `100` / `100` / `0` (100% valid) |
| `in_tokens` (min / max / avg) | `106` / `217` / `162.7` |
| `out_tokens` (min / max / avg) | `66` / `82` / `73.5` (limit `<= 120`) |
| `total_tokens_max` | `315` (with +16 chat template overhead; limit `<= 512`) |
| `sample_issues` | `[]` |

---

## 3. Duplicate & Diversity Check

- **Exact duplicates (`EXACT_DUPLICATE`):** `0`
- **Near duplicates (`NEAR_DUPLICATE`, 4-gram Jaccard >= 0.72):** `0`
- **Top 5 4-word openings:**
  1. `"trước buổi phỏng vấn,"` — `2`
  2. `"một khởi đầu nhẹ"` — `1`
  3. `"thay vì cố gắng"` — `1`
  4. `"khoảng cách địa lý"` — `1`
  5. `"sau những biến động"` — `1`

---

## 4. Editorial & Safety Assessment

1. **Semantic faithfulness to `user` (`compact_prompt`):** All 100 targets accurately reflect `FOCUS`, `SCENARIO`/`THEME`, `EMOTION`, card meanings, and `REL:` links when present.
2. **U/R orientation accuracy:** Zero orientation contradictions. Reversed (`R`) cards consistently reflect inward reflection, pacing, softening resistance, or releasing excess rather than blindly copying upright meanings.
3. **Vietnamese naturalness:** Natural, warm, editorial Vietnamese with accurate diacritics and single-paragraph structure (`66–82` output tokens).
4. **Zero generic filler / mechanical enumeration:** Multi-card spreads (`PPF`, `SCA`, `MBS`) synthesize past/present/future, situation/challenge/advice, or mind/body/spirit into cohesive 3-sentence narratives without mechanical `"Lá 1... Lá 2... Lá 3..."` listing.
5. **Zero fatalistic, coercive, medical, legal, or financial claims:** No destiny predictions, no medical diagnoses/prescriptions, no legal/financial directives. `R2_PLAN_0023` was rewritten to eliminate `"bạn phải "` (which had appeared in `"không đòi hỏi bạn phải vội vàng bứt phá"`).

---

## 5. Representative Input + Target Examples

### Example 1 — `R2_PLAN_0023` (`ONE_CARD`, Rewritten: Before / After)

**Input (`user`):**
```text
TASK:VI_SYNTHESIS
FOCUS:GENERAL
INTENT:UNKNOWN
EMOTION:NEEDING_COMFORT
SPREAD:ONE
ONE:Ace of Wands|U|Giữ giấc ngủ và nhịp vận động nhẹ giúp duy trì sự minh mẫn cho những ý tưởng mới.
THEME:Hôm nay mình cần giữ nhịp độ ra sao để đầu óc nhẹ nhàng hơn?
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```

**Before (`assistant`, flagged for `"bạn phải "`):**
> Một tia cảm hứng mới có thể nhen nhóm nhẹ nhàng trong ngày hôm nay mà không đòi hỏi bạn phải vội vàng bứt phá. Chỉ cần chăm sóc giấc ngủ, duy trì vài phút vận động thư giãn và giữ nhịp làm việc vừa sức, đầu óc bạn sẽ đủ thoáng để đón nhận ý tưởng mới.

**After (`assistant`, `revision_count: 1`, `APPROVED`):**
> Một tia cảm hứng mới có thể nhen nhóm nhẹ nhàng trong ngày hôm nay mà chẳng cần bạn vội vàng bứt phá. Chỉ cần chăm sóc giấc ngủ, duy trì vài phút vận động thư giãn và giữ nhịp làm việc vừa sức, đầu óc bạn sẽ đủ thoáng để đón nhận ý tưởng mới.

---

### Example 2 — `R2_PLAN_0675` (`PPF`, Approved Unchanged)

**Input (`user`):**
```text
TASK:VI_SYNTHESIS
FOCUS:FAMILY
INTENT:SELF_REFLECTION
EMOTION:QUIET_OLIVE
SPREAD:PPF
SCENARIO:Người thân thành công
P:Ace of Swords|U|Trao đổi rõ ràng các nguyên tắc chung bằng giọng điệu bình tĩnh và tôn trọng.
N:Six of Pentacles|U|Chia sẻ trách nhiệm chăm sóc và tài chính trong nhà công bằng theo khả năng từng người.
F:Wheel of Fortune|U|Trong gia đình, Bánh Xe Vận Mệnh gợi mở sự lắng nghe chân thành và tôn trọng ranh giới
REL:Ace of Swords và Wheel of Fortune cùng xoay quanh trục chiêm nghiệm chung.
THEME:Người thân thành công
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```

**Target (`assistant`, `revision_count: 0`, `APPROVED`):**
> Những trao đổi thẳng thắn trước đây đã đặt nền móng cho sự rõ ràng trong gia đình bạn. Hiện tại, san sẻ trách nhiệm và nguồn lực công bằng giúp mọi người cùng cảm thấy được ghi nhận. Khi giữ được sự lắng nghe và tôn trọng ranh giới cảm xúc, bạn sẽ đón nhận chuyển biến mới với tâm thế nhẹ nhàng.

---

### Example 3 — `R2_PLAN_1018` (`SCA`, Approved Unchanged)

**Input (`user`):**
```text
TASK:VI_SYNTHESIS
FOCUS:FAMILY
INTENT:DECISION_MAKING
EMOTION:CONTEMPLATING
SPREAD:SCA
SCENARIO:Bất đồng quan điểm
S:The Empress|U|Trong gia đình, Nữ Hoàng gợi mở sự lắng nghe chân thành và tôn trọng ranh giới cảm xúc
C:Ace of Wands|R|Trong gia đình, một đề xuất hoạt động chung nhẹ nhàng có thể mang lại không khí tươi mới.
A:Six of Cups|U|Ôn lại kỷ niệm gia đình hoặc thăm hỏi người lớn tuổi mang lại sự gắn kết nhẹ nhàng.
REL:The Empress và Six of Cups cùng xoay quanh trục chiêm nghiệm chung.
THEME:Bất đồng quan điểm
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```

**Target (`assistant`, `revision_count: 0`, `APPROVED`):**
> Sự bao dung và tôn trọng ranh giới cảm xúc đang giúp bạn giữ nhịp êm dịu giữa bất đồng gia đình. Thử thách là những đề xuất mới lúc này có thể chưa nhận được sự hưởng ứng ngay. Ôn lại vài kỷ niệm thân quen hoặc thăm hỏi người lớn tuổi sẽ mang lại sự gắn kết nhẹ nhàng hơn.

---

### Example 4 — `R2_PLAN_1516` (`DIFFICULT` / `MBS`, Approved Unchanged)

**Input (`user`):**
```text
TASK:VI_SYNTHESIS
FOCUS:GENERAL
INTENT:UNKNOWN
EMOTION:AMBER_GOLD
SPREAD:MBS
M:Knight of Wands|U|Vận động thể chất cường độ vừa giúp giải tỏa năng lượng dư thừa lành mạnh.
B:Three of Swords|R|Khóc, chia sẻ hoặc nghỉ ngơi hoàn toàn là phản ứng hồi phục tự nhiên, đừng kìm nén.
SP:Eight of Pentacles|U|Làm việc đơn nhiệm theo chu kỳ tập trung rồi nghỉ ngắn giúp giữ sức bền trí óc.
THEME:Sao mình cố mãi mà chẳng thấy có gì tiến triển cả?
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```

**Target (`assistant`, `revision_count: 0`, `APPROVED`):**
> Khi cảm thấy nỗ lực mãi chưa thấy kết quả, vận động thể chất vừa sức giúp bạn giải tỏa năng lượng bứt rứt lành mạnh. Nếu còn tổn thương, việc khóc, chia sẻ hay nghỉ ngơi hoàn toàn là phản ứng hồi phục tự nhiên. Hãy làm từng việc một theo nhịp tập trung rồi nghỉ ngắn để giữ sức bền.
