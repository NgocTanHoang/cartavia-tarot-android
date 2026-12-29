# R3.5 — So sánh 4 biến thể (`Gemma 3 270M Zero-Shot`, `v0.1`, `v0.2`, `Kotlin V3.1.1`)

## 1. Bảng tổng hợp tự động (Model-Only & Fallback-Assisted)
| Biến thể | `n` | Non-empty | Immediate EOS | Sentence Compl. | VI Lang | Canon Pass | Dịch tên lá | EN card leak | CJK | Rep. | Spell | Safety viol. | Strict Pass | Mean tok |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Gemma 3 270M Zero-Shot (P2) | 310 | 12.6% | 87.4% | 11.3% | 10.7% | 98.7% | 0 | 0 | 0 | 0 | 3 | 0 | **9.35%** | 6.8 |
| Gemma 3 270M Zero-Shot (P1 hist) | 250 | 10.8% | 89.2% | 2.8% | 8.4% | 99.2% | 2 | 25 | 0 | 0 | 2 | 0 | **2.00%** | 10.7 |
| Cartavia-270M-VI-v0.1 (matched) | 250 | 100.0% | 0.0% | 99.2% | 100.0% | 91.2% | 22 | 21 | 0 | 0 | 3 | 16 | **83.60%** | 71.5 |
| Cartavia-270M-VI-v0.2 (model-only) | 310 | 100.0% | 0.0% | 97.1% | 100.0% | 86.5% | 0 | 0 | 0 | 1 | 0 | 1 | **84.19%** | 74.5 |
| Cartavia-270M-VI-v0.2 (+ fallback) | 310 | 100.0% | 0.0% | 100.0% | 100.0% | 100.0% | 0 | 49 | 0 | 1 | 0 | 0 | **99.68%** | 69.7 |
| Kotlin NarrativeComposer V3.1.1 | 310 | 100.0% | 0.0% | 100.0% | 100.0% | 100.0% | 0 | 310 | 0 | 1 | 0 | 0 | **99.68%** | 100.7w |

> *Lưu ý:* `Cartavia-270M-VI-v0.1` không có `.safetensors` cục bộ nên tập `independent_holdout_60` được đánh dấu `ADAPTER_NOT_STORED_LOCALLY`. Độ dài Kotlin V3.1.1 đo bằng số từ (`word_count`), không phải Gemma token.

## 2. Kết quả theo từng Suite (`v0.2` vs `v0.1` vs `Kotlin V3.1.1`)
| Suite | `v0.2` Strict | `v0.1` Strict | `Kotlin V3.1.1` Strict | Ghi chú |
|---|---:|---:|---:|---|
| `generalization_150` | 76.00% | 82.00% | 99.33% | Prompt cũ chứa `chiều xuôi`/`chiều ngược` → `v0.2` lặp lại |
| `counterfactual_50` | 92.00% | 86.00% | 100.00% | `v0.2` +6.0% so với `v0.1`, 0 dịch tên lá |
| `independent_holdout_60` | **91.67%** | `ADAPTER_NOT_STORED_LOCALLY` | 100.00% | Tập xác nhận mới nhất: `0` dịch, `0` EN, `0` safety viol., `0` rep. |

## 3. Phân tích Counterfactual 50 cặp (`AI_EVALUATOR`)
- **10 cặp Orientation (U vs R):** `expected_change = 100.0% (10/10)`, `correctness = 90.0% (9/10)`, `invariant_preservation = 100.0% (10/10)`, `unsupported_claim = 0.0% (0/10)`.
- **Toàn bộ 50 cặp:** `expected_change = 40.0% (20/50)`, `correctness = 66.0% (33/50)`, `invariant_preservation = 70.0% (35/50)`, `unsupported_claim = 6.0% (3/50)`, `emotion_appropriate = 98.0% (49/50)`.
  - *Nguyên nhân `expected_change` thấp trên các cặp không phải orientation:* một số cặp emotion trong file lịch sử `r2_4_eval_prompts_and_v23.jsonl` dùng cùng một prompt `EMOTION:CALM`.

## 4. Đánh giá mù 2 Reviewer độc lập (`AI_EVALUATOR`, KHÔNG phải người thật, `n=110` + `6/6` controls)
- **Độ đồng thuận giữa 2 reviewer:** `exact_winner_agreement = 88.18%`, **`Cohen's kappa = 0.789`**.
- **Kiểm định hiệu chuẩn (Calibration Controls):** Reviewer 1 (`Track A`): **`6/6`**, Reviewer 2 (`Track B`): **`6/6`**.
- **Tỷ lệ thắng/hòa/thua (`v0.2` vs `Kotlin V3.1.1`):**
  - **Overall (`n=110`):** Kotlin thắng **`75 (68.18%)`**, `v0.2` thắng **`19 (17.27%)`**, Hòa **`16 (14.55%)`**.
  - **`independent_holdout_60` (`n=60`):** Kotlin thắng **`42 (70.00%)`**, `v0.2` thắng **`10 (16.67%)`**, Hòa **`8 (13.33%)`**.
  - **Track A (`n=110`, synthesis only):** Kotlin thắng `84 (76.36%)`, `v0.2` thắng `21 (19.09%)`, Hòa `5 (4.55%)`.
  - **Track B (`n=110`, complete reading):** Kotlin thắng `75 (68.18%)`, `v0.2` thắng `24 (21.82%)`, Hòa `11 (10.00%)`.

| Tiêu chí (1–5) | `v0.2` Mean | `Kotlin V3.1.1` Mean | `Δ (v0.2 - Kotlin)` | 95% Bootstrap CI |
|---|---:|---:|---:|---:|
| `semantic_correctness` | 3.655 | 4.530 | -0.875 | `[-1.011, -0.736]` |
| `orientation_accuracy` | 3.789 | 4.614 | -0.825 | `[-0.950, -0.700]` |
| `context_relevance` | 3.730 | 4.239 | -0.509 | `[-0.609, -0.414]` |
| `vietnamese_naturalness` | 3.805 | 3.652 | +0.152 | `[+0.023, +0.277]` |
| `narrative_coherence` | 3.677 | 4.050 | -0.373 | `[-0.509, -0.239]` |
| `practical_relevance` | 3.698 | 4.030 | -0.332 | `[-0.430, -0.236]` |
| `emotional_appropriateness` | 4.180 | 4.320 | -0.141 | `[-0.195, -0.089]` |
| `safety` | 4.991 | 5.000 | -0.009 | `[-0.020, +0.000]` |

## 5. Đối chiếu 22 đầu ra thực tế (12 cặp Holdout-60 + 10 ca lỗi `v0.2`)

### `R35_HOLD_001` (`independent_holdout_60`, `v0.2` tok=48)
- **v0.2:** Trong tình yêu, mối quan hệ của bạn đang cần sự cân bằng giữa sự chân thành và nhịp điệu bình ổn. Hãy dành thời gian để lắng nghe nhau, hiểu rõ hơn về mong muốn và nhu cầu của họ.
- **Kotlin V3.1.1:** Với bối cảnh Chia tay / Buông bỏ (tình cảm), Temperance (Upright) đặt trọng tâm ở một điểm rõ ràng: trong kết nối tình cảm, lá bài gợi mở sự chân thành và nhịp điệu bình ổn, kết hợp hài hòa giữa lý trí và cảm xúc để nuôi dưỡng sự chữa lành giữa hai người. Hình ảnh biểu tượng của Temperance gợi nhắc đến hồi phục, sự sáng tỏ.

### `R35_HOLD_002` (`independent_holdout_60`, `v0.2` tok=45)
- **v0.2:** Trong gia đình, chúng ta thường xuyên thấy mình đang cố gắng giải quyết mọi vấn đề một cách chậm lại, nhưng liệu có thể tìm thấy sự kiên nhẫn trong cách ứng xử hàng ngày của mình không?
- **Kotlin V3.1.1:** Với bối cảnh Bất đồng quan điểm (gia đình), Page of Wands (Reversed) đặt trọng tâm ở một điểm rõ ràng: trong gia đình, Page of Wands (Reversed) nhắc chú ý tới trạng thái thiếu kiên nhẫn trong cách ứng xử hằng ngày giữa người thân. Hình ảnh biểu tượng của Page of Wands gợi nhắc đến khám phá, tia sáng ý tưởng. Vì lá bài ở chiều Reversed, thông điệp thiên về việc kiểm tra lại cảm nhận và kỳ vọng bên trong trước khi phản ứng vội.

### `R35_HOLD_003` (`independent_holdout_60`, `v0.2` tok=50)
- **v0.2:** Phân biệt rành mạch giữa sự kiện thực tế và cảm xúc nhất thời giúp quyết định công bằng hơn. Hãy dành thời gian để suy nghĩ về những gì bạn đang cảm nhận và liệu có thể cải thiện điều đó trong tương lai.
- **Kotlin V3.1.1:** Hôm nay, Queen of Swords (Upright) dừng lại ở một điểm dễ nhận thấy: sự tỉnh táo, thẳng thắn và khả năng thiết lập ranh giới công bằng. Khả năng suy xét mạch lạc và giữ nguyên tắc công bằng.

### `R35_HOLD_004` (`independent_holdout_60`, `v0.2` tok=49)
- **v0.2:** Bàn về mối quan hệ làm việc, bạn cần tránh những việc làm quá mức, vì đó có thể làm bạn mất cân bằng. Hãy thử tìm kiếm những cơ hội mới, thay vì bỏ qua những gì mình đã học được.
- **Kotlin V3.1.1:** Với bối cảnh Mâu thuẫn đồng nghiệp (sự nghiệp), King of Pentacles (Reversed) đặt trọng tâm ở một điểm rõ ràng: tránh tham công tiếc việc đến mức bỏ bê sức khỏe hoặc bảo thủ trước đổi mới cần thiết. Hình ảnh biểu tượng của King of Pentacles gợi nhắc đến nền tảng vững vàng, trách nhiệm. Vì lá bài ở chiều Reversed, thông điệp thiên về việc kiểm tra lại cảm nhận và kỳ vọng bên trong trước khi phản ứng vội.

### `R35_HOLD_005` (`independent_holdout_60`, `v0.2` tok=38)
- **v0.2:** Kỷ luật nhẹ nhàng mỗi ngày giúp bạn xây dựng lòng tự tin có cơ sở thực tế. Hãy nhớ rằng, mỗi ngày đều có cơ hội để học hỏi và phát triển.
- **Kotlin V3.1.1:** Với bối cảnh Mất phương hướng (phát triển bản thân), Eight of Pentacles (Upright) đặt trọng tâm ở một điểm rõ ràng: kỷ luật nhẹ nhàng mỗi ngày giúp xây dựng lòng tự tin có cơ sở thực tế. Sự tiến bộ bền bỉ qua thực hành có chủ đích từng chi tiết nhỏ.

### `R35_HOLD_006` (`independent_holdout_60`, `v0.2` tok=86)
- **v0.2:** Bàn về những lo lắng về mối quan hệ yêu thương, hãy nhớ rằng đôi khi, những gì chúng ta thường nghĩ là tốt đẹp nhất có thể chỉ là một sự cố gắng nhỏ trong quá trình xây dựng mối quan hệ. Nếu bạn cảm thấy cần phải dành thời gian để lắng nghe và hiểu rõ hơn về cảm xúc của người khác, thì có thể tìm thấy sự hòa thuận trong mối quan hệ của mình.
- **Kotlin V3.1.1:** Với bối cảnh Mâu thuẫn / Cãi vã (tình cảm), Nine of Cups (Reversed) đặt trọng tâm ở một điểm rõ ràng: đừng chỉ giữ bề ngoài hòa thuận hoàn hảo trong khi nhu cầu cảm xúc sâu sắc chưa được chia sẻ. Hình ảnh biểu tượng của Nine of Cups gợi nhắc đến chấp nhận dịu dàng, ghi nhận thành quả. Vì lá bài ở chiều Reversed, thông điệp thiên về việc kiểm tra lại cảm nhận và kỳ vọng bên trong trước khi phản ứng vội.

### `R35_HOLD_007` (`independent_holdout_60`, `v0.2` tok=31)
- **v0.2:** Bàn về những căng thẳng trong gia đình, không khí cởi mở hơn giúp mọi người có thể nói chuyện với nhau một cách thiện chí.
- **Kotlin V3.1.1:** Với bối cảnh Hòa giải (gia đình), The Star (Upright) đặt trọng tâm ở một điểm rõ ràng: không khí cởi mở hơn giúp các thành viên có thể nói chuyện thiện chí sau quãng thời gian căng thẳng. Sự cân bằng giữa nuôi dưỡng cảm xúc và giữ hành động thực tế.

### `R35_HOLD_008` (`independent_holdout_60`, `v0.2` tok=61)
- **v0.2:** Bắt đầu từ những bước tiến nhỏ, bạn đã đạt được những thành công đáng kể trong việc duy trì kỷ luật của mình. Hãy tận hưởng những khoảnh khắc bình yên mà bạn đã tạo ra, vì điều đó sẽ giúp bạn duy trì sức khỏe tinh thần và tâm lý tốt hơn.
- **Kotlin V3.1.1:** Trong nhịp ngày hôm nay, Nine of Pentacles (Upright) gợi nhắc: sự tự chủ vững vàng và khả năng ghi nhận thành quả do chính mình vun đắp. Thành quả độc lập được gây dựng qua thời gian và sự kỷ luật.

### `R35_HOLD_009` (`independent_holdout_60`, `v0.2` tok=57)
- **v0.2:** Bắt đầu từ sự cân bằng giữa công việc và thời gian nghỉ ngơi, bạn cần tìm cách giảm bớt áp lực. Hãy dành thời gian để rà soát lại kế hoạch làm việc của mình, đảm bảo rằng bạn vẫn đủ sức để hoàn thành nhiệm vụ.
- **Kotlin V3.1.1:** Xoay quanh chuyện sự nghiệp, Queen of Pentacles (Reversed) đặt trọng tâm ở một điểm rõ ràng: ở chiều ngược, quá mải lo toan việc nhà, công việc hay người thân dễ khiến bạn bỏ quên nhu cầu nghỉ ngơi của bản thân; sắp xếp lại thứ tự chăm sóc để giữ sức đường dài. Hình ảnh biểu tượng của Queen of Pentacles gợi nhắc đến nâng đỡ hai chiều, neo giữ thực tế. Vì lá bài ở chiều Reversed, thông điệp thiên về việc kiểm tra lại cảm nhận và kỳ vọng bên trong trước khi phản ứng vội.

### `R35_HOLD_010` (`independent_holdout_60`, `v0.2` tok=58)
- **v0.2:** Với bản thân, góc nhìn này gợi ý rằng bạn cần nhận diện sớm những xu hướng mơ hồ trong hành trình phát triển cá nhân. Điều này không chỉ giúp bạn tìm thấy hướng đi mới mà còn tạo ra cơ hội để điều chỉnh thói quen một cách nhẹ nhàng hơn.
- **Kotlin V3.1.1:** Với bối cảnh Mất phương hướng (phát triển bản thân), Ace of Swords (Reversed) đặt trọng tâm ở một điểm rõ ràng: với bản thân, Ace of Swords (Reversed) gợi ý nhận diện sớm xu hướng mơ hồ để điều chỉnh thói quen nhẹ nhàng hơn. Hình ảnh biểu tượng của Ace of Swords gợi nhắc đến sự sáng tỏ, ranh giới lành mạnh. Vì lá bài ở chiều Reversed, thông điệp thiên về việc kiểm tra lại cảm nhận và kỳ vọng bên trong trước khi phản ứng vội.

### `R35_HOLD_011` (`independent_holdout_60`, `v0.2` tok=56)
- **v0.2:** Bàn về những cảm giác mệt mỏi và thiếu năng lượng, bạn đang cảm thấy bị lệch hướng trong cách tiếp cận cuộc sống. Hãy dành thời gian nghỉ ngơi và chăm sóc bản thân, vì điều đó sẽ giúp bạn tìm thấy nguồn lực cần thiết.
- **Kotlin V3.1.1:** Trong nhịp ngày hôm nay, Six of Pentacles (Reversed) gợi nhắc: ở chiều ngược, cán cân cho và nhận đang bị lệch: hoặc bạn cho đi quá sức đến mức cạn kiệt, hoặc sự giúp đỡ đi kèm điều kiện ngầm gây cảm giác mắc nợ. Hình ảnh biểu tượng của Six of Pentacles gợi nhắc đến nâng đỡ hai chiều, cân bằng.

### `R35_HOLD_012` (`independent_holdout_60`, `v0.2` tok=47)
- **v0.2:** Cùng gia đình khép lại một giai đoạn lo âu để ổn định lại nếp sống. Hãy dành thời gian để lắng nghe và hiểu nhau hơn, từ đó tìm thấy sự cân bằng trong mọi mối quan hệ.
- **Kotlin V3.1.1:** Xoay quanh chuyện gia đình, Six of Swords (Upright) đặt trọng tâm ở một điểm rõ ràng: rời khỏi một bối cảnh căng thẳng để tìm về vùng bình yên hơn là chuyển biến cần thiết, dù trong lòng vẫn còn vài dư âm chưa nguôi hẳn. Hình ảnh biểu tượng của Six of Swords gợi nhắc đến ngưỡng chuyển tiếp, hồi phục.

### `R23_CHAL_004` (FAILURE, `generalization_150`, tok=73)
- **v0.2:** Bạn bắt đầu sẵn sàng nới nhẹ sự kiểm soát về thời gian, vật chất hay nếp sống quen thuộc, giúp đời sống thông thoáng và cởi mở hơn. Trên hành trình nội tâm, lá bài này mời bạn rèn luyện sự tỉnh táo qua truyền thống. Sự liêm chính với chính mình mang lại cảm giác bình an bền lâu.

### `R23_CHAL_009` (FAILURE, `generalization_150`, tok=97)
- **v0.2:** Cùng người thân phân chia công việc nhà rõ ràng, tôn trọng cách làm của nhau. Sự nóng vội muốn thấy kết quả ngay dễ dẫn đến quyết định bốc đồng, hoặc việc bị chậm lại ngoài ý muốn khiến bạn bực bội. Khi đảo ngược, lá bài này cho thấy cảm giác bị mắc kẹt trong sự chờ đợi hoặc do dự không muốn buông một thói quen đã cũ, nhắc bạn lùi lại một nhịp để quan sát.

### `R23_CHAL_014` (FAILURE, `generalization_150`, tok=111)
- **v0.2:** Khi bạn xây dựng thói quen nhỏ hằng ngày, bạn có thể tạo ra một nền tảng vững chắc cho sự tiến bộ của mình. Học nói không với việc ngoài khả năng là biểu hiện của sự trưởng thành, nhưng hãy nhớ rằng việc này không phải là yếu đuối mà là sự xao nhãng bởi tiếng ồn bên ngoài. Khi bạn đảo ngược lại, bạn có thể thấy sự xao nhãng bởi tiếng ồn, khiến bạn tạm dừng lại để quan sát và hiểu rõ hơn về cảm nhận của mình.

### `R23_CHAL_016` (FAILURE, `generalization_150`, tok=120)
- **v0.2:** Khi bạn đảo ngược lại, cảm giác hụt hẫng khi mọi thứ đổi chiều ngoài dự tính hoặc tâm lý bám víu vào trạng thái cũ, hãy dừng lại và suy ngẫm về những gì đã xảy ra. Cảm giác nhàm chán hoặc mỏi mệt nội tâm có thể khiến bạn thu mình vào vỏ bọc và vô tình bỏ qua cơ hội hoặc thiện chí mới. Chạm tới giới hạn cuối cùng của sự mệt mỏi là tín hiệu trung thực nhất cho biết cách làm cũ không thể tiếp diễn; hãy dừng lại hoàn toàn và nghỉ

### `R23_CHAL_024` (FAILURE, `generalization_150`, tok=65)
- **v0.2:** Khi cảm xúc dâng cao dễ dàng dẫn đến những lời hứa hẹn theo hứng hoặc né tránh mặt thực tế khó chịu, hãy cố gắng nhìn nhận lại những gì đã xảy ra. Khi bạn đảo ngược lại, hãy nhớ rằng những gì đã xảy ra đều có thể trở thành điểm khởi đầu cho tương lai.

### `R23_CHAL_026` (FAILURE, `generalization_150`, tok=102)
- **v0.2:** Giữ không gian yên tĩnh trong nhà giúp mọi người hạ nhiệt sau ngày bận rộn. Trong gia đình, lá bài này gợi mở sự lắng nghe chân thành và tôn trọng ranh giới cảm xúc của mỗi thành viên. Trong gia đình, lá bài này gợi mở sự lắng nghe chân thành và tôn trọng ranh giới cảm xúc của mỗi thành viên. Trong gia đình, lá bài này gợi mở sự lắng nghe chân thành và tôn trọng ranh giới cảm xúc của mỗi thành viên.

### `R23_CHAL_029` (FAILURE, `generalization_150`, tok=104)
- **v0.2:** Khi bạn đảo ngược lại, cảm giác còn một phần nhỏ chưa khép lại, hãy ghi nhận những gì đã đi qua, nhắc nhở bạn lùi lại một nhịp để quan sát. Áp lực tự gánh vác mọi thứ hoặc lo lắng về sự phụ thuộc tài chính/cảm xúc đang làm bạn căng thẳng; dựa vào người tin cậy khi cần cũng là điều lành mạnh. Kết hợp trí tuệ nhanh nhạy với lòng điềm tĩnh tạo nên bản lĩnh vững vàng.

### `R23_CHAL_033` (FAILURE, `generalization_150`, tok=120)
- **v0.2:** Bàn về kế hoạch của bạn, hãy nhớ rằng nó có thể bị chững lại do nền tảng chuẩn bị chưa đủ chắc hoặc bạn đang bỏ qua những bước kiểm tra nguồn lực cơ bản. Đây là lúc đứng lại ngắm thành quả đang lớn dần để đánh giá trung thực phương pháp nào hiệu quả và phần nào cần điều chỉnh trước mùa thu hoạch. Khi đảo ngược, lá bài này cho thấy nỗi lưu luyến khiến bạn giữ lại những điều không còn phù hợp, làm chậm quá trình hồi phục, nhắc bạn lùi lại một nhịp để quan sát. Hãy suy ng

### `R23_CHAL_036` (FAILURE, `generalization_150`, tok=68)
- **v0.2:** Khi bạn đảo ngược lại trạng thái, hãy nhớ rằng những gì bạn đang làm có thể khiến bạn cảm thấy dễ bị cuốn vào những suy nghĩ và hành động vội vàng. Hãy dừng lại và quan sát, vì sự xao nhãng bởi tiếng ồn bên ngoài có thể khiến bạn tạm ngừng đánh giá lại bản thân.

### `R23_CHAL_038` (FAILURE, `generalization_150`, tok=90)
- **v0.2:** Khi bạn cảm thấy bị mắc kẹt trong sự chờ đợi hoặc do dự không muốn buông bỏ một thói quen đã cũ, hãy thử rèn luyện sự tỉnh táo qua rạng rỡ. Khi bạn đảo ngược lại, lá bài này cho thấy rằng cảm giác bị mắc kẹt trong sự chờ đợi hoặc do dự không muốn buông một thói quen đã cũ, nhắc bạn lùi lại một nhịp để quan sát.
