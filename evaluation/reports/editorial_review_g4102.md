# CARTAVIA — Autonomous AI Editorial Review Report (G4.10.2)

- **Loại người duyệt:** `AI` (được chủ dự án ủy quyền tường minh cho Gate G4.10.2; **tách biệt hoàn toàn** khỏi đánh giá con người).
- **Phiên bản Knowledge Base đích:** `2.2.0`
- **Quy trình:** 3 lượt duyệt (Pass A: Tarot Semantic Reviewer → Pass B: Vietnamese Senior Editor → Pass C: 2 subagent độc lập không xem điểm Pass A/B).
- **Tổng số mục đã duyệt:** `343` (`89` APPROVED nguyên bản · `246` APPROVED sau biên tập · `8` REJECTED · `0` unresolved).

## 1. Phân bố kết quả theo nhóm nội dung

| Nhóm nội dung | Tổng | APPROVED (giữ nguyên) | APPROVED (đã biên tập) | REJECTED |
|---|---:|---:|---:|---:|
| `relationship` | 56 | 33 | 23 | 0 |
| `fragment` | 186 | 12 | 174 | 0 |
| `prompt` | 24 | 17 | 7 | 0 |
| `action` | 24 | 9 | 15 | 0 |
| `transition` | 53 | 18 | 27 | 8 |

## 2. Hiệu quả khử trùng lặp & sáo ngữ (Trước vs Sau biên tập)

| Chỉ số | Trước G4.10.2 | Sau G4.10.2 |
|---|---:|---:|
| Exact duplicate groups | 0 | 0 |
| Repeated opening groups (`>= 4`) | 1 (`"hôm nay bạn có": 5`) | 0 |
| Repeated card-fragment skeletons (`>= 3`) | 2 (`78` + `78` = `156` mẫu khuôn) | 0 |
| Near-duplicate word 3-gram pairs (`Jaccard >= 0.50`) | 5,451 | 0 |
| Near-duplicate char 4-gram pairs (`Jaccard >= 0.72`) | 2,020 | 0 |
| Banned / cliché hits | 2 (`frag_grw_recovery_01`, `prm_con_03`) | 0 |
| Suggested action word count ngoài `25..40` | 0 | 0 |

## 3. Ví dụ đối chiếu Trước → Sau (trích nguyên văn từ `editorial-review-decisions.json`)

### `stg_frag_major_00_up` (`fragment`, `decision=APPROVED`, `rev=1`, `score=94/100`)
- **Gốc:** Lá The Fool ở chiều Upright gợi mở điểm tựa từ khởi đầu mới, giúp bạn quan sát tình huống với sự tỉnh táo và chủ động.
- **Sau biên tập:** Sẵn sàng bước vào điều chưa biết không đòi hỏi bạn biết trước toàn bộ đường đi; chỉ cần một bước đầu nhẹ nhàng kèm sự tò mò tỉnh táo.
- **Lý do:** Pass A/B rewrite: thay thế hoàn toàn khung câu lặp 78x bằng diễn giải riêng bám biểu tượng Tarot truyền thống, không lặp tên lá/chiều, chiều Reversed hướng phản tư nội tâm.

### `stg_frag_major_13_up` (`fragment`, `decision=APPROVED`, `rev=2`, `score=95/100`)
- **Gốc:** Lá Death ở chiều Upright gợi mở điểm tựa từ khép lại, giúp bạn quan sát tình huống với sự tỉnh táo và chủ động.
- **Sau biên tập:** Khép lại một giai đoạn không còn phù hợp hay một thói quen cũ có thể gợi chút lưu luyến, nhưng khoảng trống ấy cũng mở chỗ cho những điều mới dần hình thành.
- **Lý do:** Pass A/B rewrite: thay thế hoàn toàn khung câu lặp 78x bằng diễn giải riêng bám biểu tượng Tarot truyền thống, không lặp tên lá/chiều, chiều Reversed hướng phản tư nội tâm. | Pass C card text fix. Pass C concept metadata fix -> ['TRANSFORMATION', 'LETTING_GO'].

### `stg_frag_swords_04_rev` (`fragment`, `decision=APPROVED`, `rev=2`, `score=95/100`)
- **Gốc:** Khi Four of Swords xuất hiện ở chiều Reversed, trọng tâm chuyển về việc rà soát quá tải trước khi vội đưa ra kết luận.
- **Sau biên tập:** Khi khó thật sự yên lòng dù đang nghỉ ngơi, hoặc bồn chồn muốn quay lại nhịp cũ quá sớm, thử hít thở chậm và chỉ chọn một việc thật nhỏ nếu bạn thấy đã đủ sức.
- **Lý do:** Pass A/B rewrite: thay thế hoàn toàn khung câu lặp 78x bằng diễn giải riêng bám biểu tượng Tarot truyền thống, không lặp tên lá/chiều, chiều Reversed hướng phản tư nội tâm. | Pass C card text fix.

### `stg_frag_wands_10_rev` (`fragment`, `decision=APPROVED`, `rev=2`, `score=95/100`)
- **Gốc:** Khi Ten of Wands xuất hiện ở chiều Reversed, trọng tâm chuyển về việc rà soát quá tải trước khi vội đưa ra kết luận.
- **Sau biên tập:** Cảm giác quá tải nhắc bạn xem điều gì có thể san sẻ ngay thay vì cố giữ hết vì ngại nhờ vả; đôi khi đặt bớt một phần việc cũng là bước đầu lấy lại nhẹ nhõm.
- **Lý do:** Pass A/B rewrite: thay thế hoàn toàn khung câu lặp 78x bằng diễn giải riêng bám biểu tượng Tarot truyền thống, không lặp tên lá/chiều, chiều Reversed hướng phản tư nội tâm. | Pass C card text fix. Pass C concept metadata fix -> ['RESPONSIBILITY', 'MUTUAL_SUPPORT', 'REST'].

### `rel_swords_01_swords_02` (`relationship`, `decision=APPROVED`, `rev=1`, `score=92/100`)
- **Gốc:** Thế giằng co lưỡng lự chỉ được tháo gỡ khi bạn gọi tên thẳng thắn điều mình thực sự biết.
- **Sau biên tập:** Thế giằng co lưỡng lự có thể được tháo gỡ dễ hơn khi bạn gọi tên thẳng thắn điều mình thực sự biết.
- **Lý do:** Pass A/B: quan hệ cặp bài chính xác, tiếng Việt tự nhiên, không lặp khuôn. | Pass C HIGH: đảo chiều RESOLUTION thành swords_02->swords_01 và bỏ lối nói tuyệt đối 'chỉ được tháo gỡ khi'.

### `frag_grw_recovery_01` (`fragment`, `decision=APPROVED`, `rev=1`, `score=92/100`)
- **Gốc:** Đi qua biến cố không có nghĩa là bạn phải quay lại y hệt phiên bản cũ; mỗi vết xước được chăm sóc đúng cách đều đang dạy bạn biết điều gì thực sự quan trọng.
- **Sau biên tập:** Đi qua biến cố không đòi hỏi bạn quay lại y hệt phiên bản cũ; mỗi vết xước được chăm sóc đúng cách đều gợi cho bạn thấy điều gì thực sự quan trọng.
- **Lý do:** Sửa cụm cấm an toàn 'bạn phải' -> 'không đòi hỏi bạn' và bỏ lối nói tuyệt đối.

### `prm_con_03` (`prompt`, `decision=APPROVED`, `rev=2`, `score=93/100`)
- **Gốc:** Nếu buông bớt việc phải kiểm soát phản ứng của người khác, năng lượng đó bạn sẽ dành lại cho việc gì của mình?
- **Sau biên tập:** Nếu bớt đặt nặng việc kiểm soát phản ứng của người khác, sự chú ý và sức lực đó bạn sẽ dành lại cho việc gì của mình?
- **Lý do:** Loại bỏ từ sáo rỗng 'năng lượng' -> 'sự chú ý và sức lực'. | Pass C MEDIUM: bỏ giả định 'phải kiểm soát'.

### `act_career_02` (`action`, `decision=APPROVED`, `rev=1`, `score=93/100`)
- **Gốc:** Hôm nay bạn có thể chọn một vị trí hoặc kỹ năng mình quan tâm, tóm tắt ba điểm mạnh thực tế của bản thân ra giấy để chuẩn bị tự tin hơn cho lần trao đổi tới.
- **Sau biên tập:** Hãy thử chọn một vị trí hoặc kỹ năng mình quan tâm, tóm tắt ba điểm mạnh thực tế của bản thân ra giấy để chuẩn bị vững vàng cho lần trao đổi tới.
- **Lý do:** Đa dạng mở đầu (bỏ lặp 'Hôm nay bạn có thể...'), giữ đúng 33 từ.

### `tr_contrast_connectors_vi_01` (`transition:contrast_connectors_vi`, `decision=APPROVED`, `rev=2`, `score=93/100`)
- **Gốc:** Ở chiều ngược lại, một tín hiệu chững lại nhắc bạn chậm nhịp quan sát:
- **Sau biên tập:** Trái ngược với sắc thái trước đó,
- **Lý do:** Đổi dấu ':' thành ',' để nối mượt với 'ở vị trí <slot>,' trong NarrativeComposer. | Pass C transition fix: loại bỏ comma splice, theme gán cứng và chủ ngữ treo.

### `tr_closing_bridges_vi_00` (`transition:closing_bridges_vi`, `decision=REJECTED`, `rev=0`, `score=45/100`)
- **Gốc:** Để đưa những suy tư này vào thực tế một cách nhẹ nhàng,
- **Quyết định:** REJECTED — REJECTED (UNUSED_INCOMPLETE_PREFIX): Mệnh đề nối dang dở không được NarrativeComposer tiêu thụ và sai ngữ pháp nếu ghép trước các câu suggested_actions_vi viết hoa độc lập.

## 4. Production Knowledge Base Trước vs Sau Promotion

| Dataset | Trước G4.10.2 | Sau G4.10.2 | Thay đổi |
|---|---:|---:|---:|
| `concepts.json` | 48 | 48 | +0 |
| `card_relationships.json` (explicit pairs) | 16 | 72 | +56 |
| `narrative_fragments_vi.json` | 10 | 196 | +186 |
| `reflection_prompts_vi.json` | 6 | 30 | +24 |
| `suggested_actions_vi.json` | 6 | 30 | +24 |
| `transitions_vi.json` (active pools) | 11 | 56 | +45 |
| `closing_bridges_vi` | 0 (staging) | 0 (excluded) | 8 REJECTED |

## 5. Vấn đề tồn đọng phát hiện ngoài phạm vi biên tập staging

- **`ContextBuilder.kt:129`:** rò rỉ chuỗi mã nội bộ `QUESTION_NEGATION_WITH_BRIGHT_CARDS` thẳng vào `overallSynthesis` khi gặp câu hỏi phủ định với lá bài sáng (phát hiện từ AI Blind Evaluation `g4101-blind-v2`).
- **`tarot_cards_vi.json` (Minor Arcana):** các từ khóa mặc định của 56 lá Ẩn Phụ còn mang khuôn chung (ví dụ `swords_03` gắn `'Sự mở rộng hợp tác'`, `swords_09` gắn `'Sự chín muồi cận kề'`, và nhãn bộ bài bị ghép thô thành `'chủ đề gậy và quá tải'`, `'chủ đề tiền và quá tải'`).
- **`RuleBasedTarotInterpreter` / `NarrativeComposer`:** trải bài `One Card` vẫn dùng từ số nhiều (`'Tổng hòa các lá bài'`, `'các vị trí đã rút'`) và suy diễn tỷ lệ `1/1 lá Upright`.
