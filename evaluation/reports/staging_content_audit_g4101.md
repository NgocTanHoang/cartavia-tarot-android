# CARTAVIA — Staging Content Quality Audit (G4.10.1)

- **Trạng thái:** Read-only audit hoàn tất (KHÔNG tự động duyệt hoặc promote mục nào vào production).
- **Tổng số mục staging đã kiểm toán:** `343` (`fragment=186`, `relationship=56`, `prompt=24`, `action=24`, `transition=53`)

## 1. Phân bố Hàng đợi Duyệt (Review Queues)

| Queue | Số lượng | Tỷ lệ | Ý nghĩa |
|---|---:|---:|---|
| `HIGH_PRIORITY_REVISION` | 162 | 47.2% | Lặp khuôn ngữ pháp hàng loạt, lỗi cấu trúc/an toàn/word budget |
| `POSSIBLE_DUPLICATE` | 0 | 0.0% | Trùng hoặc gần trùng từ vựng với mục khác |
| `SEMANTIC_REVIEW_REQUIRED` | 1 | 0.3% | Chứa từ sáo rỗng nhẹ hoặc cần rà ngữ nghĩa |
| `READY_FOR_HUMAN_REVIEW` | 180 | 52.5% | Sạch lỗi tự động, sẵn sàng người biên tập đọc duyệt |

## 2. Ví dụ Thực tế & Đề xuất Chỉnh sửa (Tách riêng bản gốc)

### `HIGH_PRIORITY_REVISION`
- **`frag_grw_recovery_01`** (`fragment`):
  - *Bản gốc:* Đi qua biến cố không có nghĩa là bạn phải quay lại y hệt phiên bản cũ; mỗi vết xước được chăm sóc đúng cách đều đang dạy bạn biết điều gì thực sự quan trọng.
  - *Cảnh báo:* UNSAFE_WORDING: Chứa cụm từ cấm 'bạn phải'.
- **`stg_frag_major_00_up`** (`fragment`):
  - *Bản gốc:* Lá The Fool ở chiều Upright gợi mở điểm tựa từ khởi đầu mới, giúp bạn quan sát tình huống với sự tỉnh táo và chủ động.
  - *Cảnh báo:* REPEATED_GRAMMATICAL_TEMPLATE: Dùng chung khung câu (78 mục cùng khuôn).
  - *Đề xuất sửa:* Biên tập lại The Fool (Upright) theo tình huống cụ thể (tách khỏi khuôn 'gợi mở điểm tựa từ...').
- **`stg_frag_major_00_rev`** (`fragment`):
  - *Bản gốc:* Khi The Fool xuất hiện ở chiều Reversed, trọng tâm chuyển về việc rà soát do dự trước khi vội đưa ra kết luận.
  - *Cảnh báo:* REPEATED_GRAMMATICAL_TEMPLATE: Dùng chung khung câu (78 mục cùng khuôn).
  - *Đề xuất sửa:* Biên tập lại The Fool (Reversed) theo góc nhìn phản tư thực tế, tránh lặp mở đầu 'Khi <Card> xuất hiện ở chiều Reversed...'.

### `POSSIBLE_DUPLICATE`
- *(Không có mục nào trong hàng đợi này)*

### `SEMANTIC_REVIEW_REQUIRED`
- **`prm_con_03`** (`prompt`):
  - *Bản gốc:* Nếu buông bớt việc phải kiểm soát phản ứng của người khác, năng lượng đó bạn sẽ dành lại cho việc gì của mình?
  - *Cảnh báo:* CLICHE_FILLER: Lạm dụng từ 'năng lượng'.
  - *Đề xuất sửa:* Thay các từ sáo rỗng ('năng lượng'/'hành trình'/'vũ trụ') bằng từ chỉ tâm thế hoặc hành động cụ thể.

### `READY_FOR_HUMAN_REVIEW`
- **`frag_lov_first_date_01`** (`fragment`):
  - *Bản gốc:* Trong giai đoạn mới tìm hiểu, sự thoải mái tự nhiên quan trọng hơn việc cố gắng gây ấn tượng; hãy quan sát cách hai người lắng nghe nhau qua từng cuộc trò chuyện nhỏ.
- **`frag_lov_long_dist_01`** (`fragment`):
  - *Bản gốc:* Khoảng cách địa lý dễ làm những điều chưa nói thành nỗi lo; duy trì lịch trò chuyện ngắn nhưng đều đặn và rõ ràng kỳ vọng sẽ giúp cả hai an tâm hơn.
- **`frag_lov_breakup_01`** (`fragment`):
  - *Bản gốc:* Sau khi một mối quan hệ khép lại, việc vừa thấy nhẹ nhõm vừa thấy trống trải là điều bình thường; hãy cho mình thời gian thu hồi sự chú ý về nhịp sống riêng.
