# CARTAVIA R2.2 — Kiểm Định Đồng Nhất Tokenizer & Runtime (`R2_2_TOKENIZER_PARITY.md`)

## 1. Giải thích Chênh lệch `262,145` (R2) vs `262,144` (R2.1)
- **`tokenizer.vocab_size` (base vocabulary):** **`262144`** (ID `0..262143`).
- **`len(tokenizer)` (base + added token đặc biệt):** **`262145`** (chênh đúng **`+1`**).
- **Nguyên nhân chính xác:** token **`<image_soft_token>`** có ID **`262144`** (phục vụ multimodal Gemma 3). Đây **không** phải lỗi không tương thích tokenizer đối với bài toán text-only.

## 2. Bảng So sánh HF Tokenizer (`unsloth/gemma-3-270m-it`) vs `gemma-3-270m-it-Q4_K_M.gguf`

| Thuộc tính | Hugging Face (`local`) | GGUF (`Q4_K_M`) | Khớp |
| :--- | :---: | :---: | :---: |
| Số lượng token | `vocab_size=262144` / `len=262145` | `262144` | PASS |
| BOS (`<bos>`) | `2` | `2` | PASS |
| EOS (`<end_of_turn>` / `<eos>`) | `eos_token_id=106` (`<eos>=1`) | `106` | NOTE* |
| PAD (`<pad>`) | `0` | `0` | PASS |
| `<start_of_turn>` / `<end_of_turn>` | `105` / `106` | `<start_of_turn>` / `<end_of_turn>` | PASS |
| `chat_template` byte-exact | len `1654` | len `1654` | PASS |

> *Ghi chú EOS:* GGUF lưu `eos_token_id = 106` (`<eos>`), trong khi chat template `<end_of_turn>` có ID `106`. Trong `llama.cpp`, cần dùng `--jinja` (hoặc cấu hình stop token `<end_of_turn>`) để đảm bảo dừng đúng lượt hội thoại. Không hardcode token ID trong code huấn luyện — luôn đọc động từ `tokenizer.bos_token_id`, `tokenizer.pad_token_id`, `tokenizer.convert_tokens_to_ids('<end_of_turn>')`.

## 3. Kiểm tra Parity trên 100 Prompt Tiếng Việt (`v1.1.0/train.jsonl`)

| Kiểm tra | Kết quả |
| :--- | :---: |
| `bos_count == 1` (`add_special_tokens=False` sau `apply_chat_template`) | **`100 / 100`** |
| `full_ids[:len(prompt_ids)] == prompt_ids` (masking an toàn) | **`100 / 100`** |
| Kết thúc bằng `<end_of_turn>` | **`100 / 100`** |
| Round-trip UTF-8 tiếng Việt khớp tuyệt đối | **`100 / 100`** |

## 4. Rủi ro còn lại
- Không phát hiện lỗi mất dấu tiếng Việt hay lệch `<bos>` khi dùng `add_special_tokens=False`.
- Khi convert checkpoint merged sang GGUF (R3 chính thức), cần chạy lại kiểm tra này trên file GGUF mới để bảo đảm `tokenizer.ggml.eos_token_id` và `chat_template` được giữ nguyên.
