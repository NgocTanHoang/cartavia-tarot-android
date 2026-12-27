# CARTAVIA R2.1 — Kiểm Định Tokenizer & Assistant-Only Label Masking

## 1. Thông số Tokenizer Thực tế (`unsloth/gemma-3-270m-it`)
- **Vocab size:** `262144`
- **BOS token:** `<bos>` (ID `2`) — kiểm tra `bos_count == 1` trên **100%** mẫu (`add_special_tokens=False` sau `apply_chat_template`).
- **EOS / turn terminator:** `<end_of_turn>` (ID `106`).
- **PAD token:** `<pad>` (ID `0`).
- **Mẫu bị mask toàn bộ (`all -100`):** **`0`**.
- **Kiểm tra giới hạn `max_seq_len <= 512`:** **ĐẠT** (0 mẫu bị cắt xén).

## 2. Phân bố Độ dài Token Toàn tập `v1.1.0`

| Phần | Min | Mean | Median | P90 | P95 | P99 | Max |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Input (`user` + template)** | 123 | 191.33 | 201.0 | 249.0 | 260.0 | 274.0 | 282 |
| **Output (`assistant` + `<end_of_turn>`)** | 61 | 74.0 | 75.0 | 79.0 | 80.0 | 81.0 | 87 |
| **Full Sequence** | 186 | 265.33 | 275.0 | 326.0 | 336.0 | 350.0 | 361 |

- Số mẫu output ngoài khoảng ưu tiên `60–80` tokens: **`52` / `1560` (`3.33%`)** (tất cả đều `<= 120` tokens).

## 3. Kiểm tra Tương thích Format (`Kotlin -> JSONL -> HF -> llama.cpp`)
- `CompactPlanSerializer.toCompactPrompt` → `v1.1.0 JSONL` (`user.content`) → `tokenizer.apply_chat_template` (`<bos><start_of_turn>user\n...<end_of_turn>\n<start_of_turn>model\n...<end_of_turn>\n`) → `llama-completion -cnv -st --jinja`.
- Bảo toàn 100% UTF-8 và dấu tiếng Việt.
- Ghi chú: R1.1 cho thấy mô hình 270M zero-shot dừng EOS ngay trên `A_COMPACT`; sau SFT đúng template này, `<start_of_turn>model\n` sẽ là trigger chuẩn cho cả HF và `llama.cpp --jinja`.

## 4. Năm Mẫu Đã Giải mã Token Giám sát (`labels != -100`, trích từ `train`)

### One Card (`prompt=161`, `assistant=79`, `full=240`)
```text
Sự cạn kiệt dễ xuất hiện khi bạn dành quá nhiều sự chăm lo cho xung quanh mà quên giữ lại chút dịu dàng cho chính mình. Trong tiến trình đối diện với chia tay hoặc buông bỏ, sự kiên nhẫn lắng nghe nhu cầu bản thân có thể giúp bạn từng bước tháo gỡ mệt mỏi và tìm lại sự rõ ràng.<end_of_turn>
```

### Daily Draw (`prompt=156`, `assistant=76`, `full=232`)
```text
Một khoảng dừng có ý thức đang mời bạn buông bớt áp lực kiểm soát và khám phá một góc nhìn mới mẻ hơn. Khi quan sát lại thói quen thường ngày cùng những điều đang chín muồi trong hiện tại bằng sự tỉnh táo, bạn có thể nhận ra lối đi nhẹ nhõm mà sự vội vã dễ bỏ lỡ.<end_of_turn>
```

### Three-Card (PPF) (`prompt=223`, `assistant=74`, `full=297`)
```text
Trước sự mệt mỏi vì mâu thuẫn đồng nghiệp, bạn được gợi ý tách bạch việc công với tâm lý riêng để tránh kiệt sức đồng cảm. Hiện tại, chia sẻ thông tin và nâng cấp kỹ năng sẽ thoáng hơn lối cũ, đồng thời nhắc bạn rà soát nhịp độ để tránh tự trách hay phản ứng vội.<end_of_turn>
```

### Reversed (`prompt=209`, `assistant=76`, `full=285`)
```text
Nỗi buồn bã và mệt mỏi khi công sức chưa ra kết quả như ý có thể khởi nguồn từ lúc bạn dần chấp nhận sự không hoàn hảo của mọi lựa chọn. Hiện tại, cảm giác sốt ruột dễ làm bạn nản lòng nên cần xem lại cách đầu tư thời gian, hướng tới sự công bằng và tỉnh táo với mình.<end_of_turn>
```

### Difficult / SCA (`prompt=256`, `assistant=71`, `full=327`)
```text
Áp lực tự gồng gánh mọi thứ hay nỗi lo phụ thuộc đang làm tinh thần bạn thêm cạn sức. Sự lưu luyến níu giữ những điều không còn phù hợp vô tình làm chậm nhịp hồi phục, nên tựa vào người tin cậy và thận trọng trước hứng khởi chưa rõ ràng sẽ an toàn hơn.<end_of_turn>
```
