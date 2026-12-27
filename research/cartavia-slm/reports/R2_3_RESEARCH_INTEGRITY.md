# CARTAVIA R2.3 — Kiểm Định Toàn Vẹn Kho Lưu Trữ & Artifact (`R2_3_RESEARCH_INTEGRITY.md`)

- **Branch:** `research/cartavia-slm-gemma270m` · **HEAD:** `a2dd001`
- **Sealed `test.jsonl` (`v1.1.0` == `v1.2.0`):** **`VERIFIED MATCH`** (`b1737bb548704fad...`)
- **Tổng file đang được Git track trong `research/cartavia-slm/`:** `211`

## 1. Bảng SHA-256 & Kích thước Dataset Đã Đóng băng

| Version | Split | Số mẫu | Bytes | SHA-256 (16 ký tự đầu) |
| :--- | :--- | :---: | :---: | :--- |
| `v1.0.0` | `train.jsonl` | 1248 | 1285816 | `dfd695603b9fa170` |
| `v1.0.0` | `validation.jsonl` | 156 | 161315 | `5b48ea44050ef4be` |
| `v1.0.0` | `test.jsonl` | 156 | 159489 | `1b9bf708d459e916` |
| `v1.1.0` | `train.jsonl` | 1248 | 1799796 | `acc8e5b52130a542` |
| `v1.1.0` | `validation.jsonl` | 156 | 225973 | `5127f197e6ebda3a` |
| `v1.1.0` | `test.jsonl` | 156 | 222578 | `b1737bb548704fad` |
| `v1.2.0` | `train.jsonl` | 1248 | 1795476 | `ba6d0f8b26f9ce4b` |
| `v1.2.0` | `validation.jsonl` | 156 | 224168 | `c6f4a4b00eca7f7a` |
| `v1.2.0` | `test.jsonl` | 156 | 222578 | `b1737bb548704fad` |

## 2. Kết quả Kiểm toán Git Tracking & Rủi ro

| Nhóm kiểm tra | Số file tracked | Trạng thái |
| :--- | :---: | :--- |
| `restricted_datasets` | **21** | FLAGGED (local research branch only — KHÔNG push public) |
| `private_eval_keys` | **0** | CLEAN |
| `model_binaries` | **0** | CLEAN |
| `tokenizer_binaries` | **0** | CLEAN |
| `credentials_or_env` | **0** | CLEAN |

> **Lưu ý trung thực:** Các bản `v1.0.0`, `v1.1.0`, `v1.2.0` (chứa target nguồn gốc Gemini bị hạn chế) đang được track **local** trên nhánh nghiên cứu riêng `research/cartavia-slm-gemma270m` (`0` file model binary, `0` private eval key, `0` credentials). Không tự ý viết lại lịch sử Git; tuyệt đối **không** push nhánh này lên repo công khai nếu chưa loại bỏ dữ liệu restricted.
