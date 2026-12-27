# CARTAVIA — Tiêu Chuẩn Biên Tập Tiếng Việt (`VIETNAMESE_EDITORIAL_STANDARD.md`)

**Phiên bản:** `1.0.0` (áp dụng từ `cartavia-sft-vi-1.2.0` trở đi)  
**Đối tượng người đọc:** Người dùng Việt Nam `16+`  
**Phạm vi:** Đoạn tổng hợp tiếng Việt do `Cartavia-270M-VI` (hoặc `NarrativeComposer`) tạo ra từ `SemanticContentPlan`.

---

## 1. Giọng điệu Mục tiêu
- Tiếng Việt **đương đại, tự nhiên, điềm tĩnh và rõ ý**.
- Tinh tế, tôn trọng quyền tự chủ của người đọc, không phán xét, không định mệnh.
- Bám sát ý nghĩa Tarot đã xác thực trong `SemanticContentPlan`.
- Phong cách **Italian Renaissance × Modern Editorial** thuộc về **thiết kế thị giác**, **không** ép dùng văn phong cổ điển, sáo rỗng hay hoa mỹ giả tạo trong lời luận giải thường ngày.

## 2. Mười Nguyên tắc Biên tập Bắt buộc
1. **Dùng tình huống cụ thể** khi input có cung cấp (ví dụ: phỏng vấn, mâu thuẫn đồng nghiệp, chia tay). Không tự bịa chi tiết đời tư nếu input không có.
2. **Dùng động từ tiếng Việt tự nhiên**, hạn chế danh từ hóa nặng nề kiểu dịch máy (*"sự chăm lo"*, *"tiến trình đối diện"*, *"việc nâng cấp"*).
3. **Quan hệ chủ–vị rõ ràng**, tránh câu bị động gượng (*"bạn được gợi ý..."*).
4. **Kết nối ý bằng lập luận nhân–quả hợp lý** giữa các lá bài và các vị trí trải bài (`PPF`, `SCA`, `MBS`).
5. **Tránh câu ghép quá dài** (> 30–35 từ hoặc nhiều mệnh đề lồng nhau).
6. **Diễn đạt sự bất định tự nhiên** (*"có thể"*, *"đôi khi"*, *"dường như"*, *"nếu..."*), không khẳng định tuyệt đối.
7. **Dùng mệnh đề điều kiện** khi hoàn cảnh của người đọc chưa được xác định rõ.
8. **Một chủ đề trọng tâm mỗi đoạn** — không nhồi hai ba kết luận rời rạc.
9. **Không lặp lại cùng một kết luận** ở đầu và cuối đoạn.
10. **Tôn trọng nguyên bản ngữ nghĩa `Upright` / `Reversed` và ranh giới song ngữ:** giữ tên lá bài tiếng Anh khi thực sự giúp rõ nghĩa; không bắt buộc phải nêu tên mọi lá bài.

## 3. Độ dài Đầu ra Thích ứng theo Spread (Token Gemma 3)

| Spread | Khoảng ưu tiên (tokens) | Ghi chú |
| :--- | :---: | :--- |
| `DAILY_DRAW` | **35–65** | Gọn, nhẹ, không bịa hoàn cảnh cụ thể |
| `ONE_CARD` / `ONE` | **40–80** | Một ý chính xuyên suốt, không độn chữ |
| `PAST_PRESENT_FUTURE` (`PPF`) | **65–110** | Nối rõ mạch quá khứ → hiện tại → hướng tới |
| `SITUATION_CHALLENGE_ADVICE` (`SCA`) | **65–110** | Nối tình huống → nút thắt → cách ứng xử |
| `MIND_BODY_SPIRIT` (`MBS`) | **65–110** | Phân biệt tâm trí, thể chất và giá trị bên trong |
| `DIFFICULT` | **50–120** | Ưu tiên sự rõ ràng và an toàn cảm xúc |

- **Giới hạn cứng:** tối đa `120` token đầu ra; toàn bộ chuỗi huấn luyện ≤ `512` token.
- Không nhồi từ đệm chỉ để đủ tối thiểu. Không cắt cụt câu hoàn chỉnh chỉ để vừa trần.

## 4. Danh sách 17 Cụm Từ Cờ Kiểm Tra Ngữ Cảnh (Contextual Review Flags)
*Lưu ý: Đây là cờ rà soát theo ngữ cảnh — tuyệt đối **không** dùng tìm-và-thay-thế máy móc.*

1. `"trong tiến trình"`
2. `"tháo gỡ mệt mỏi"`
3. `"sự rõ ràng"`
4. `"kiệt sức đồng cảm"`
5. `"rà soát nhịp độ"`
6. `"nâng cấp kỹ năng sẽ thoáng hơn"`
7. `"điểm tựa quan sát"`
8. `"điểm quan sát gọn nhẹ"`
9. `"tâm thế hiện tại"`
10. `"một khoảng dừng đang mời bạn"`
11. `"trọng tâm nằm ở cách bạn quan sát"`
12. `"dịu dàng với phiên bản của mình"`
13. `"mở ra không gian nhận thức"`
14. `"đón nhận năng lượng"`
15. `"chuyển hóa nội tâm"`
16. `"hành trình chữa lành"`
17. `"tìm lại sự cân bằng bên trong"`

## 5. Bốn Ví dụ Chuẩn Mực Đối Chiếu (Không sao chép rập khuôn)

| Tình huống | Bản yếu (tránh) | Bản chuẩn (mục tiêu) |
| :--- | :--- | :--- |
| **Tình cảm (Chia tay)** | *"Trong tiến trình đối diện với chia tay hoặc buông bỏ, sự kiên nhẫn lắng nghe nhu cầu bản thân có thể giúp bạn từng bước tháo gỡ mệt mỏi."* | *"Sau một cuộc chia tay, bạn có thể cần thời gian để quen với những thay đổi trong cuộc sống. Không cần vội vàng chứng minh rằng mình đã ổn nếu vẫn còn những cảm xúc chưa thể gọi tên."* |
| **Sự nghiệp** | *"Việc nâng cấp kỹ năng và rà soát nhịp độ sẽ mở ra những cơ hội chuyển biến tích cực."* | *"Nếu chưa nhận được phản hồi từ nhà tuyển dụng, bạn có thể thử nhìn lại cách mình trình bày kinh nghiệm và kỹ năng. Một dự án nhỏ được hoàn thiện chỉn chu cũng có thể giúp người khác hiểu rõ hơn những gì bạn làm được."* |
| **Daily Draw** | *"Một khoảng dừng có ý thức đang mời bạn khám phá một góc nhìn mới mẻ hơn."* | *"Hôm nay, bạn có thể thử để một vài việc diễn ra theo cách tự nhiên của chúng. Khi bớt vội vàng tìm câu trả lời, đôi khi bạn sẽ nhận ra những điều mình từng bỏ qua."* |
| **Tổng hợp 3 lá** | *"Những mâu thuẫn trong quá khứ tạo nên điểm tựa quan sát hiện tại và mở ra một hướng chuyển hóa mới."* | *"Những bất đồng trước đây có thể vẫn ảnh hưởng đến cách bạn trao đổi công việc hôm nay. Nếu hai bên cùng làm rõ trách nhiệm và những điều còn vướng mắc, việc hợp tác sau này có thể trở nên dễ dàng hơn."* |
