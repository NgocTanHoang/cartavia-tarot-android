# CARTAVIA — Vietnamese NLP Evaluation Report (G4.8.4)

## 1. Tổng hợp Kết quả Thực nghiệm

| Dataset | Cases | Domain Accuracy | Domain Macro F1 | Intent Accuracy | Intent Macro F1 |
|---|---:|---:|---:|---:|---:|
| Baseline 120 (`intent_cases_vi.jsonl`) | 120 | 91.7% | 0.778 | 100.0% | 1.000 |
| Independent Holdout 100 (`nlp_holdout_vi.jsonl`) | 100 | 91.0% | 0.913 | 91.0% | 0.916 |

## 2. Confusion Matrix — Baseline 120

### Domain Confusion Matrix (Baseline 120)

| Actual \ Pred | CAREER | FAMILY | GENERAL | LOVE | PERSONAL_GROWTH |
|---|---:|---:|---:|---:|---:|
| `CAREER` | 40 | 0 | 0 | 0 | 0 |
| `FAMILY` | 10 | 0 | 0 | 0 | 0 |
| `GENERAL` | 0 | 0 | 10 | 0 | 0 |
| `LOVE` | 0 | 0 | 0 | 40 | 0 |
| `PERSONAL_GROWTH` | 0 | 0 | 0 | 0 | 20 |

### Intent Confusion Matrix (Baseline 120)

| Actual \ Pred | CAREER_DIRECTION | CONFLICT_RESOLUTION | DECISION_MAKING | EMOTIONAL_SUPPORT | RELATIONSHIP_CLARITY | SELF_REFLECTION | UNKNOWN |
|---|---:|---:|---:|---:|---:|---:|---:|
| `CAREER_DIRECTION` | 10 | 0 | 0 | 0 | 0 | 0 | 0 |
| `CONFLICT_RESOLUTION` | 0 | 20 | 0 | 0 | 0 | 0 | 0 |
| `DECISION_MAKING` | 0 | 0 | 30 | 0 | 0 | 0 | 0 |
| `EMOTIONAL_SUPPORT` | 0 | 0 | 0 | 10 | 0 | 0 | 0 |
| `RELATIONSHIP_CLARITY` | 0 | 0 | 0 | 0 | 30 | 0 | 0 |
| `SELF_REFLECTION` | 0 | 0 | 0 | 0 | 0 | 10 | 0 |
| `UNKNOWN` | 0 | 0 | 0 | 0 | 0 | 0 | 10 |

## 3. Confusion Matrix — Independent Holdout 100

### Domain Confusion Matrix (Holdout 100)

| Actual \ Pred | CAREER | FAMILY | GENERAL | LOVE | PERSONAL_GROWTH |
|---|---:|---:|---:|---:|---:|
| `CAREER` | 20 | 0 | 0 | 0 | 0 |
| `FAMILY` | 0 | 17 | 0 | 0 | 3 |
| `GENERAL` | 1 | 0 | 18 | 0 | 1 |
| `LOVE` | 0 | 0 | 0 | 17 | 3 |
| `PERSONAL_GROWTH` | 0 | 0 | 1 | 0 | 19 |

### Intent Confusion Matrix (Holdout 100)

| Actual \ Pred | CAREER_DIRECTION | CONFLICT_RESOLUTION | DECISION_MAKING | EMOTIONAL_SUPPORT | RELATIONSHIP_CLARITY | SELF_REFLECTION | TIMING_EXPLORATION | UNKNOWN |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `CAREER_DIRECTION` | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| `CONFLICT_RESOLUTION` | 0 | 10 | 0 | 0 | 0 | 0 | 0 | 0 |
| `DECISION_MAKING` | 0 | 0 | 19 | 0 | 0 | 0 | 0 | 0 |
| `EMOTIONAL_SUPPORT` | 0 | 0 | 1 | 15 | 0 | 0 | 1 | 0 |
| `RELATIONSHIP_CLARITY` | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 1 |
| `SELF_REFLECTION` | 0 | 0 | 0 | 1 | 1 | 12 | 1 | 0 |
| `TIMING_EXPLORATION` | 0 | 0 | 0 | 0 | 2 | 1 | 10 | 0 |
| `UNKNOWN` | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 8 |

## 4. Các ca sai trên tập Holdout 100

- **[Domain]** hold_030: expected=LOVE, pred=PERSONAL_GROWTH | Mình muốn nhìn lại những thói quen cũ của bản thân trong tình yêu để không lặp lại tổn thương.
- **[Domain]** hold_031: expected=LOVE, pred=PERSONAL_GROWTH | Yeu xa lau ngay lam minh thay met moi va bat an, minh can nhin nhan lai dieu gi?
- **[Domain]** hold_034: expected=LOVE, pred=PERSONAL_GROWTH | Sau những lần tranh luận căng thẳng, hai vợ chồng cần thay đổi điều gì để hiểu nhau hơn?
- **[Domain]** hold_048: expected=FAMILY, pred=PERSONAL_GROWTH | Mình muốn nhìn lại cách bản thân phản ứng mỗi khi cha mẹ góp ý chuyện cá nhân.
- **[Domain]** hold_050: expected=FAMILY, pred=PERSONAL_GROWTH | Áp lực từ kỳ vọng của người thân làm mình thấy mệt mỏi, mình cần giữ ranh giới thế nào?
- **[Domain]** hold_056: expected=FAMILY, pred=PERSONAL_GROWTH | Mình thấy buồn vì người thân trong nhà ít lắng nghe cảm xúc của mình.
- **[Domain]** hold_069: expected=PERSONAL_GROWTH, pred=GENERAL | Khi nào mình sẽ cảm thấy sẵn sàng hơn cho một khởi đầu mới?
- **[Domain]** hold_086: expected=GENERAL, pred=PERSONAL_GROWTH | Tâm thế phù hợp nhất cho ngày đầu tuần của mình là gì?
- **[Domain]** hold_098: expected=GENERAL, pred=CAREER | Mình thấy hơi lưỡng lự trước kế hoạch đi du lịch một mình cuối tháng, có nên đi không?
- **[Intent]** hold_013: expected=EMOTIONAL_SUPPORT, pred=DECISION_MAKING | Pv vong cuoi xong roi ma cho ket qua sot ruot qua, minh nen lam gi cho do lo lang?
- **[Intent]** hold_033: expected=TIMING_EXPLORATION, pred=RELATIONSHIP_CLARITY | Khi nào là thời điểm thích hợp để mình bày tỏ tình cảm với người ấy?
- **[Intent]** hold_039: expected=SELF_REFLECTION, pred=RELATIONSHIP_CLARITY | Giai đoạn này trong chuyện tình cảm, bài học lớn nhất mình cần nhận ra là gì?
- **[Intent]** hold_042: expected=RELATIONSHIP_CLARITY, pred=UNKNOWN | Mình vừa nghe tin em gái đỗ học bổng, muốn chia sẻ niềm vui này với gia đình sao cho ấm áp.
- **[Intent]** hold_049: expected=TIMING_EXPLORATION, pred=SELF_REFLECTION | Gd mik sap don thanh vien moi, minh can chuan bi tam the gi?
- **[Intent]** hold_067: expected=EMOTIONAL_SUPPORT, pred=TIMING_EXPLORATION | Giai đoạn này mình hay tự so sánh bản thân với bạn bè, làm sao để giữ sự tự tin?
- **[Intent]** hold_072: expected=SELF_REFLECTION, pred=EMOTIONAL_SUPPORT | Nhìn lại cảm xúc buồn bã gần đây, nhu cầu nào của bản thân đang bị mình bỏ quên?
- **[Intent]** hold_076: expected=SELF_REFLECTION, pred=TIMING_EXPLORATION | Ý nghĩa của giai đoạn tạm lắng hiện tại đối với sự phát triển của mình là gì?
- **[Intent]** hold_085: expected=TIMING_EXPLORATION, pred=RELATIONSHIP_CLARITY | Hiện tại mình nên giữ nhịp chậm hay chủ động mở rộng kết nối xung quanh?

## 5. Đánh giá Khả thi TF-IDF + Logistic Regression / Linear SVM

- **Tình trạng hiện tại:** Bộ phân loại rule-based có trọng số cụm từ + vị trí từ khóa sớm đạt độ chính xác cao trên các ca hỏi rõ ngữ cảnh, dung lượng bộ nhớ gần như `0 MB` và không cần tệp trọng số.
- **Khi nào cân nhắc TF-IDF + Linear SVM / Logistic Regression:** Nếu mở rộng lên >500 câu đa ý định/tiếng lóng không có từ khóa trực tiếp, một bộ phân loại TF-IDF char/word n-gram (khoảng `200–500 KB` JSON weights, suy luận `< 2 ms` trên JVM/Android) có thể bổ sung điểm xác suất mà vẫn không cần SLM.
- **Quyết định G4.8:** Giữ rule-based nhẹ làm chuẩn production hiện tại vì chi phí bảo trì thấp, dễ giải thích và ưu tiên lựa chọn chủ đề người dùng tự chọn trên UI khi độ tin cậy NLP thấp.
