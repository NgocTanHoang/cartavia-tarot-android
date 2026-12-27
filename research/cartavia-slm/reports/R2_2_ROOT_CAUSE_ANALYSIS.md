# CARTAVIA R2.2 — Phân Tích Gốc Rễ Chất Lượng Tiếng Việt (`R2_2_ROOT_CAUSE_ANALYSIS.md`)

## 1. Bốn Ví dụ Đại diện Được Truy vết Gốc (`v1.1.0`)

| Ví dụ | Split / ID | Spread / Focus | Vấn đề chính |
| :---: | :--- | :--- | :--- |
| **A** | `train` / `R2_PLAN_0004` | `ONE` / `LOVE` (`The Empress\|R`) | Danh từ hóa nặng (*"sự cạn kiệt"*, *"sự chăm lo"*, *"trong tiến trình đối diện"*, *"sự rõ ràng"*), lặp lại sát câu gloss trong prompt. |
| **B** | `train` / `R2_PLAN_0013` | `ONE` / `GENERAL` (`The Hanged Man\|U`) | Nhân hóa gượng kiểu dịch máy (*"Một khoảng dừng có ý thức đang mời bạn..."*), sáo ngữ tự lực. |
| **C** | `train` / `R2_PLAN_0673` | `PPF` / `CAREER` (`Queen of Cups\|R`, `Four of Pentacles\|R`, `Strength\|R`) | Câu bị động gượng (*"bạn được gợi ý..."*), cụm gượng (*"kiệt sức đồng cảm"*, *"nâng cấp kỹ năng sẽ thoáng hơn lối cũ"*, *"rà soát nhịp độ"*), mạch thời gian bị gãy. |
| **D** | `train` / `R2_PLAN_0676` | `PPF` / `PERSONAL_GROWTH` (`Two of Swords\|U`, `Seven of Pentacles\|R`, `Justice\|U`) | Đảo ngược quan hệ nhân–quả (*"mệt mỏi... có thể khởi nguồn từ lúc bạn dần chấp nhận sự không hoàn hảo"*), ghép 3 ý quá khít trong 1–2 câu. |

## 2. Bốn Nguyên nhân Gốc rễ Hệ thống Đã Xác minh
1. **KB Translationese Echoing (lặp văn phong dịch từ prompt):** Nhiều câu gloss trong `tarot_cards_vi.json` chứa cấu trúc dịch máy (*"khoảng dừng có ý thức"*, *"mời bạn"*, *"tháo gỡ cảm giác cạn kiệt"*, *"kiệt sức đồng cảm"*, *"rà soát lại nhịp độ"*). Teacher R2.1 sao chép gần nguyên văn sang đầu ra.
2. **Ép cứng khung `60–80` token cho mọi spread:** Gây hiệu ứng kép — trải `ONE`/`DAILY` bị **độn chữ trừu tượng** (*"trong tiến trình"*, *"tìm lại sự rõ ràng"*), còn trải 3 lá (`PPF`/`SCA`/`MBS`) bị **nén quá chặt**, dễ làm đứt mạch nhân–quả (điển hình Ví dụ C & D).
3. **Rubric chấm R2.1 quá dễ và thiếu mồi hiệu chuẩn:** R2.1 chỉ chia 3 trục chung không có ngưỡng loại trừ bắt buộc hay mẫu âm (*negative decoys*), dẫn tới lạm phát điểm **`210/210 >= 90` (`96.79/100`)**.
4. **Giải trình 5 `mid_trunc_lines` còn lại trong R2.1:** Toàn bộ 5 dòng đều là **`Seven of Swords|U`** (`R2_PLAN_0057`, `0525`, `0756`, `1539`, `1498`) kết thúc bằng dấu **`?`** (*"...đang né tránh một cuộc đối thoại thẳng thắn?"*). Bộ lọc cũ kiểm tra `not line.endswith(".")` nên báo dương tính giả. Kiểm tra lại toàn bộ `1,680` plan trong `r2_plans_1680_v110.jsonl` xác nhận **`0`** câu bị cắt cụt thực sự ở các trường card / `REL:` / `THEME:`.

## 3. Quét Tần suất 17 Cụm từ Cờ Kiểm Tra Ngữ Cảnh (`v1.1.0`, `1,404` mẫu `train + validation`)

| Cụm từ cờ | Số lần xuất hiện |
| :--- | :---: |
| `"sự rõ ràng"` | **27** |
| `"rà soát nhịp độ"` | **4** |
| `"tháo gỡ mệt mỏi"` | **2** |
| `"trong tiến trình"` | **1** |
| `"kiệt sức đồng cảm"` | **1** |
| `"nâng cấp kỹ năng sẽ thoáng hơn"` | **1** |
| 11 cụm còn lại (`điểm tựa quan sát`, `tâm thế hiện tại`, `một khoảng dừng đang mời bạn`, `chuyển hóa nội tâm`, `hành trình chữa lành`, ...) | **0** |
| **Tổng cộng** | **36** |

> *Ghi chú:* Ngoài 36 lượt khớp chính xác các cụm cờ, nhiều biến thể gần nghĩa (ví dụ *"một khoảng dừng có ý thức đang mời bạn"*, *"tự trách mình"*, danh từ hóa bằng *"sự..."*) vẫn cần rà soát từng mẫu một trên toàn bộ `1,404` bản ghi `train + validation`.

## 4. Hướng Khắc phục ở `v1.2.0`
- Ban hành [VIETNAMESE_EDITORIAL_STANDARD.md](../docs/VIETNAMESE_EDITORIAL_STANDARD.md).
- Bỏ ràng buộc cứng `60–80` token → chuyển sang khoảng độ dài thích ứng theo spread.
- Rà soát & biên tập trực tiếp từng bản ghi trong toàn bộ **`1,404`** mẫu `train + validation` (bảo toàn tuyệt đối `test.jsonl`).
- Thực hiện đánh giá mù đối chiếu 3 ứng viên + **18 mẫu âm hiệu chuẩn** theo rubric nghiêm ngặt `100` điểm.
