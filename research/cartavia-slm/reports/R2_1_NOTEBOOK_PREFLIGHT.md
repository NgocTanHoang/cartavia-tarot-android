# CARTAVIA R2.1 — Kiểm Tra Preflight Notebook Huấn Luyện R3 (`R2_1_NOTEBOOK_PREFLIGHT.md`)

## 1. Các lỗi Đã Phát hiện & Sửa trong `train_cartavia_270m_vi_lora.ipynb`
1. **Effective Batch Size:** Chỉnh `gradient_accumulation_steps` từ `2` (batch hiệu dụng `16`) lên **`4`** (batch hiệu dụng **`32`** với `per_device_train_batch_size = 8`).
2. **Loại bỏ `DataCollatorForCompletionOnlyLM` (deprecated trong các bản TRL mới):** Thay bằng `AssistantOnlyMaskingCollator` tường minh sử dụng `add_special_tokens=False` sau `tokenizer.apply_chat_template(...)`, đảm bảo:
   - Mọi token prompt của `user` và token `<pad>` đều có label = **`-100`**.
   - Chỉ token câu trả lời `assistant` và token kết thúc lượt (`<end_of_turn>`) được tính loss.
   - Assert không có mẫu nào bị mask toàn bộ và đúng `1` token `<bos>`.
3. **Đường dẫn dataset:** Chuyển sang `datasets/v1.1.0/` (`train.jsonl`, `validation.jsonl`; **tách biệt** `test.jsonl` để không bao giờ rò rỉ trong huấn luyện/early stopping).
4. **Cấu hình LoRA & Kiến trúc:** Xác nhận `target_modules = ["q_proj", "k_proj", "v_proj", "o_proj", "gate_proj", "up_proj", "down_proj"]` khớp kiến trúc Gemma 3, `r=16`, `lora_alpha=32`, `lora_dropout=0.05`, `fp16=True`, `lr=1e-4`, `epochs=3`, `seed=42`, `max_seq_len=512`.

## 2. Trạng thái Preflight
- **Cú pháp JSON / Python notebook:** Hợp lệ (được kiểm tra tự động qua Python `json.loads` + `ast.parse`).
- **Smoke test preprocessing:** Thực hiện bởi `validate_tokenizer_and_masking.py` trên dữ liệu `v1.1.0`.
- **Chưa chạy GPU training R3** (đúng phạm vi R2.1).
