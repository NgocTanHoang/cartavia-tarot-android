# CARTAVIA R2.2 — Đánh Giá Đối Chiếu Phản Thực (`R2_2_COUNTERFACTUAL_EVALUATION.md`)

- **Dataset:** `research/cartavia-slm/datasets/counterfactual_dev_100.jsonl` (**`96` cases = `48` cặp đối lập**)
- **Độc lập hoàn toàn** với `train.jsonl`, `validation.jsonl`, và `test.jsonl` (tập sealed).
- **Tỷ lệ phân biệt đạt chuẩn (`Jaccard < 0.72`):** **`48 / 48` (100.0%)**
- **Độ tương đồng từ vựng trung bình (Jaccard) giữa hai vế đối lập:** **`0.2542`** (càng thấp = càng nhạy ngữ cảnh, không dùng văn mẫu chung).

## 1. Thống kê theo Nhóm Phép thử Đối lập

| Nhóm | Số cặp | Số case | Jaccard TB | Phân biệt đạt (`< 0.72`) |
| :--- | :---: | :---: | :---: | :---: |
| `card_swap` | 10 | 20 | `0.1789` | **10/10** |
| `context_specificity` | 2 | 4 | `0.0391` | **2/2** |
| `focus_swap` | 10 | 20 | `0.3857` | **10/10** |
| `orientation_flip` | 22 | 44 | `0.2830` | **22/22** |
| `position_role_swap` | 2 | 4 | `0.0668` | **2/2** |
| `question_polarity` | 2 | 4 | `0.0582` | **2/2** |

## 2. Tập Bổ Sung Tổ Hợp 3 Lá Chưa Từng Gặp (`unseen_combos_eval.jsonl`)
- Đã sinh **`40`** tổ hợp 3 lá hoàn toàn **không trùng** với `train`, `validation`, hoặc `test` (`0` overlap).
- Dùng để đánh giá khả năng khái quát hóa khi chạy model R3 sau này.

## 3. Ba Cặp Mẫu Minh Họa
### CF_01 (`orientation_flip`, Jaccard = `0.5`)
- **A (Ace of Cups|U (LOVE)):** Đặt Ace of Cups (Upright) cạnh băn khoăn về Tình cảm trong bối cảnh Chia tay / Buông bỏ (Nâng đỡ quá trình chấp nhận cảm xúc mất mát và từng bước thu hồi năng lượng về lại chính mình.), trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức.
- **B (Ace of Cups|R (GENERAL)):** Đặt Ace of Cups (Reversed) cạnh băn khoăn về Tổng quan, trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức.

### CF_02 (`orientation_flip`, Jaccard = `0.4384`)
- **A (Ace of Pentacles|U (PERSONAL_GROWTH)):** Đặt Ace of Pentacles (Upright) cạnh băn khoăn về Cảm xúc & Phát triển trong bối cảnh Buồn bã / Thất vọng (Thừa nhận cảm xúc chùng xuống một cách dịu dàng mà không tự trách bản thân.), trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức.
- **B (Ace of Pentacles|R (FAMILY)):** Đặt Ace of Pentacles (Reversed) cạnh băn khoăn về Gia đình trong bối cảnh Bất đồng quan điểm (Tôn trọng sự khác biệt thế hệ, giữ sự điềm tĩnh và bảo vệ ranh giới cảm xúc cá nhân.), trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức.

### CF_03 (`orientation_flip`, Jaccard = `0.4714`)
- **A (Ace of Swords|U (CAREER)):** Đặt Ace of Swords (Upright) cạnh băn khoăn về Sự nghiệp trong bối cảnh Mâu thuẫn đồng nghiệp (Tách bạch vấn đề công việc khỏi cảm xúc cá nhân và thiết lập giao tiếp chuyên nghiệp, rõ ràng.), trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức.
- **B (Ace of Swords|R (LOVE)):** Đặt Ace of Swords (Reversed) cạnh băn khoăn về Tình cảm trong bối cảnh Cam kết / Cầu hôn (Quan sát sự đồng thuận về giá trị sống dài hạn và cảm giác bình yên khi đồng hành.), trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức.

