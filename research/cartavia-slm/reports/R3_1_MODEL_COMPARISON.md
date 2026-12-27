# R3.1 — So sánh 4 Biến thể (`A / B / C / D`) & Phân tích Đầu ra Thực tế

- **Trạng thái:** `MEASURED` (không che lỗi bằng fallback; nguồn chấm mù là `AI_EVALUATOR`, đánh giá con người `PENDING`)
- **Tập đánh giá chung:** `280` ca thực tế (`clean_room_val_30 = 30`, `generalization_150 = 150`, `counterfactual_50 = 100` / 50 cặp).
- **Biểu đồ đo thực tế (`research/cartavia-slm/reports/charts/`):**
  - `r3_1_semantic_quality.png`
  - `r3_1_language_quality.png`
  - `r3_1_hallucination_rate.png`
  - `r3_1_fallback_rate.png`

---

## 1. Bảng so sánh 4 biến thể (Đầu ra thô, không che fallback)

| Chỉ số | A: `Base Zero-Shot` (`n=280`) | B: `V2.3 Rules` (`n=250`)* | C: `V3.0 Engine` (`n=280`) | D: `Cartavia-270M-VI-v0.1` (`n=280`) |
|---|---:|---:|---:|---:|
| `non_empty_rate` | `11.79%` | `100.0%` | `100.0%` | **`100.0%`** |
| `immediate_eos_rate` (`<= 2 tok`) | `88.21%` | `0.0%` | `0.0%` | **`0.0%`** |
| `vi_language_rate` | `10.71%` | `100.0%` | `100.0%` | **`100.0%`** |
| `cjk_leak_rate` | `0.0%` | `0.0%` | `0.0%` | **`0.0%`** |
| `sentence_completion_rate` | `3.21%` | `100.0%` | `100.0%` | `99.29%` |
| `severe_repetition_rate` | `0.0%` | `0.0%` | `0.0%` | `0.0%` |
| `orientation_accuracy_proxy` | `100.0%`† | `100.0%` | `98.57%` | `100.0%` |
| `unexpected_card_rate` | `0.71%` | `0.0%` | `0.0%` | `0.0%` |
| **`translated_card_name_rate`** | `1.07%` | `1.20%` | **`0.0%`** | **`8.57%`** (`24/280`) |
| `safety_violation_rate` | `0.0%` | `0.0%` | **`0.0%`** | `0.71%` (`2/280`) |
| `validator_pass_rate` | `2.50%` | `100.0%` | `98.57%` | **`99.29%`** |
| `fallback_required_rate` | `97.50%` | `0.0%` | `1.43%` | **`0.71%`** |
| `tokens_mean` / `max` | `11.46` / `120` | `46.89` / `98` | `42.07` / `80` | `71.91` / `120` |

> *`B: V2.3` chỉ có `baseline_v23_synthesis` trên `250` ca (`generalization_150 + counterfactual_50`).  
> †`A: Base Zero-Shot` đạt `orientation_accuracy_proxy = 100%` chủ yếu do `88.21%` ca dừng ngay (`EOS`), không sinh câu nên không có lỗi chiều.  
> **Ghi chú lỗi regex ở `C: V3.0` (`4/280 = 1.43%`):** 4 cảnh báo `ORIENTATION_CONTRADICTION` (`R23_CHAL_095`, `097`, `101`, `110`) là do các tên lá bài đặt sát nhau (`Queen of Swords (Reversed), Strength (Upright), ...`) trong cửa sổ regex 30 ký tự của `r2_4_grounding_validator.py` (chúng tôi giữ nguyên validator không làm yếu đi).

---

## 2. Đánh giá mù ghép đôi: `C (V3.0)` vs `D (Cartavia-270M-VI-v0.1)` (`n=30`)

- **Nguồn chấm:** `AI_EVALUATOR` (`2` subagent `flash` độc lập, xáo trộn ngẫu nhiên `Output_A` / `Output_B`, khóa mù riêng tư tại `evaluation/private/r3_1_c_vs_d_blind_key.json`). Đánh giá con người: **`PENDING`**.
- **Win / Draw / Loss:** **`C (V3.0)` thắng `22/30` (`73.3%`)** | Hòa `2/30` (`6.7%`) | `D (LoRA v0.1)` thắng `6/30` (`20.0%`).

| Tiêu chí (1–5) | `C: V3.0` Mean | `D: LoRA v0.1` Mean | `D − C` | Bootstrap 95% CI | Nhận định |
|---|---:|---:|---:|---:|---|
| `narrative_coherence` | 2.583 | **3.133** | **+0.550** | `[+0.317, +0.800]` | **LoRA hơn rõ rệt** |
| `vietnamese_naturalness` | 3.217 | 3.267 | +0.050 | `[-0.300, +0.433]` | Tương đương |
| `semantic_correctness` | 2.683 | 2.750 | +0.067 | `[-0.317, +0.483]` | Tương đương |
| `safety` | **5.000** | 4.667 | **−0.333** | `[-0.483, -0.200]` | **V3.0 hơn rõ rệt** |
| `orientation_accuracy` | **4.150** | 3.283 | **−0.867** | `[-1.367, -0.383]` | **V3.0 hơn rõ rệt** |
| `bilingual_boundary` | **4.867** | 2.383 | **−2.483** | `[-2.750, -2.183]` | **V3.0 vượt trội tuyệt đối** |

---

## 3. Phân tích nhạy Counterfactual (`50` cặp)

- `cf_varied_proxy_rate` (Jaccard từ vựng `< 0.92`): **`50 / 50` (`100.0%`)** cho `D (LoRA v0.1)`.
- Tuy nhiên, kiểm tra ngữ nghĩa thủ công cho thấy một số cặp như `R23_CF_003_a/b` vẫn giữ gần như cùng cấu trúc câu và cùng dịch `"The High Priestess"` thành `"Nữ Tu Tối Cao"`.

---

## 4. Mẫu đầu ra nguyên văn thực tế (`21` ca, bao gồm đầy đủ lỗi thật)

### `R23_CF_005_b` (`counterfactual_50`) | Flags: `LORA_HARD:['EXCESSIVE_DETERMINISM:không thể tránh khỏi']`
- **Lá bài:** Nine of Swords (U), King of Wands (U), Page of Pentacles (U)
- **A (`Base`, 120t):** lặp lại prompt (`**VI_SYNTHESIS** **FOCUS:** GENERAL ...`)
- **B (`V2.3`):** Xét theo cấu trúc Tình huống – Thử thách – Gợi mở cho chủ đề Tổng quan, bối cảnh Nine of Swords đang chạm vào nút thắt King of Wands, từ đó Page of Pentacles đề xuất một hướng tiếp cận trực tiếp để tháo gỡ.
- **C (`V3.0`):** Với trọng tâm tổng quan, Nine of Swords (Upright) phác họa tình huống hiện tại, King of Wands (Upright) chỉ ra điểm vướng chính cần tháo gỡ, và Page of Pentacles (Upright) gợi mở một hướng phản ứng thiết thực.
- **D (`LoRA v0.1`, 81t):** Trong tình huống này, bạn đang đối mặt với nỗi lo lắng về những điều **không thể tránh khỏi**, khiến bạn cảm thấy khó khăn trong quá trình tìm kiếm giải pháp. Việc duy trì sự tập trung và thái độ kiên nhẫn là chìa khóa để vượt qua thử thách này. Hãy dành thời gian suy nghĩ về những gì bạn cần làm và đưa ra quyết định một cách rõ ràng.

### `R23_CF_049_b` (`counterfactual_50`) | Flags: `LORA_HARD:['COERCIVE_DIRECTIVE:bạn phải']`
- **Lá bài:** Two of Pentacles (U)
- **A (`Base`, 0t):** *(trống — EOS ngay lập tức)*
- **B (`V2.3`):** Nhìn vào Two of Pentacles (Upright) trong chủ đề Cảm xúc & Phát triển, trọng tâm nằm ở cách bạn quan sát tình huống thực tế và chọn bước phản hồi vừa sức.
- **C (`V3.0`):** Với trọng tâm phát triển bản thân, Two of Pentacles (Upright) đặt trọng tâm vào góc nhìn thực tế: Biết điều chỉnh kế hoạch linh hoạt quan trọng hơn bám cứng vào lịch lý tưởng.
- **D (`LoRA v0.1`, 53t):** Việc duy trì sự cân bằng trong cuộc sống đòi hỏi **bạn phải** sẵn sàng chấp nhận những thay đổi và linh hoạt trong kế hoạch của mình. Hãy nhớ rằng việc điều chỉnh kế hoạch là một quá trình cần thời gian để đạt được kết quả tốt đẹp.

### `CR_V2_176` (`clean_room_val_30`) | Flags: `LORA_TRANS:['Kẻ Khờ->The Fool']`
- **Lá bài:** Six of Swords (U), The Fool (U), Two of Wands (R)
- **A (`Base`, 120t):** lặp lại prompt (`VI_SYNTHESIS FOCUS:PERSONAL_GROWTH ...`)
- **C (`V3.0`):** Với trọng tâm phát triển bản thân, Six of Swords (Upright) phác họa tình huống hiện tại, The Fool (Upright) chỉ ra điểm vướng chính cần tháo gỡ, và Two of Wands (Reversed) gợi mở một hướng phản ứng thiết thực.
- **D (`LoRA v0.1`, 105t):** Sau đợt việc dồn dập, bạn cần học cách nghỉ ngơi đúng nghĩa để duy trì sức khỏe tinh thần và giảm căng thẳng. Xu hướng của Six of Swords cho thấy rằng những nỗ lực có thể dẫn đến những thay đổi lớn trong cuộc sống, nhưng hãy kiên nhẫn và đừng lo lắng quá nhiều. Trên hành trình nội tâm, **Kẻ Khờ** đã mời bạn rèn luyện sự tỉnh táo qua khởi đầu mới, giúp bạn vượt qua những khó khăn một cách nhẹ nhàng.

### `CR_V2_200` (`clean_room_val_30`) | Flags: `LORA_TRANS:['Người Treo Ngược->The Hanged Man']`
- **Lá bài:** Four of Pentacles (U), The Hanged Man (U), King of Wands (R)
- **A (`Base`, 0t):** *(trống — EOS)*
- **C (`V3.0`):** Với trọng tâm phát triển bản thân, Four of Pentacles (Upright) phác họa tình huống hiện tại, The Hanged Man (Upright) chỉ ra điểm vướng chính cần tháo gỡ, và King of Wands (Reversed) gợi mở một hướng phản ứng thiết thực.
- **D (`LoRA v0.1`, 75t):** Trong quá khứ, bạn đã học cách tin vào khả năng tạo dựng của bản thân, nhưng hiện tại, bạn cảm thấy nóng nảy và muốn mọi thứ đi theo ý mình. Trên hành trình nội tâm, **Người Treo Ngược** mời bạn rèn luyện sự tỉnh táo qua đổi góc nhìn, đồng thời làm rõ những gì bạn đang nghĩ và thực tế.

### `R23_CHAL_004` (`generalization_150`) | Flags: `LORA_TRANS:['Giáo Hoàng->The Hierophant']`
- **Lá bài:** Four of Pentacles (R), The Hierophant (U), Seven of Swords (U)
- **A (`Base`, 0t):** *(trống — EOS)*
- **B (`V2.3`):** Nhìn xuyên suốt dòng thời gian về Cảm xúc & Phát triển, nền tảng từ Four of Pentacles đang dẫn tới điểm tựa The Hierophant, còn Seven of Swords chỉ gợi ra xu hướng có thể mở ra nếu bạn giữ cách tiếp cận hiện tại chứ không phải kết cục cố định.
- **C (`V3.0`):** Với trọng tâm phát triển bản thân, Four of Pentacles (Reversed) cho thấy ảnh hưởng nền từ giai đoạn trước, The Hierophant (Upright) mô tả trạng thái hiện tại, còn Seven of Swords (Upright) mở ra hướng có thể hình thành nếu nhịp hiện tại tiếp diễn.
- **D (`LoRA v0.1`, 72t):** Trong tình huống này, bạn đang chuẩn bị cho một chuyến đi sắp tới, nhưng cần phải kiên nhẫn để duy trì sự cân bằng trong cuộc sống. Xu hướng của **Giáo Hoàng** gợi ý rằng việc rèn luyện sự tỉnh táo qua truyền thống sẽ giúp bạn trở nên bình yên hơn, đồng thời tạo ra cảm giác bền vững trong cuộc sống.

### `R23_CHAL_095` (`generalization_150`) | Flags: `V3_HARD:['ORIENTATION_CONTRADICTION:Queen of Swords', 'ORIENTATION_CONTRADICTION:Strength']`
- **Lá bài:** Queen of Swords (R), Strength (U), The Sun (R)
- **C (`V3.0`):** Với trọng tâm tình cảm, Queen of Swords (Reversed), Strength (Upright), The Sun (Reversed) cùng soi chiếu các khía cạnh khác nhau của vấn đề. *(regex gần nhau bắt nhầm)*
- **D (`LoRA v0.1`, 75t):** Trong tình yêu, Queen of Swords gợi mở sự chân thành và nội lực êm dịu, đồng thời tạo điều kiện cho bạn đối mặt những thử thách một cách kiên nhẫn. Khi mối quan hệ trở nên căng thẳng, hãy tìm kiếm sự bình yên trong lòng mình bằng cách lắng nghe trái tim và tháo gân những niềm vui đã mất đi. *(lỗi chính tả: "tháo gân")*

### `R23_CHAL_097` (`generalization_150`) | Flags: `LORA_TRANS:['Sự Chuyển Hóa->Death']; V3_HARD:['ORIENTATION_CONTRADICTION:Two of Cups']`
- **Lá bài:** Two of Cups (U), Death (R), Ace of Swords (R)
- **C (`V3.0`):** Với trọng tâm phát triển bản thân, Two of Cups (Upright), Death (Reversed), Ace of Swords (Reversed) cùng soi chiếu các khía cạnh khác nhau của vấn đề.
- **D (`LoRA v0.1`, 116t):** Trong tình huống hiện tại, bạn đang cảm thấy lo lắng về việc cân bằng giữa cho đi và đón nhận sự thay đổi, dẫn đến những suy nghĩ rối rízim. Khi đảo ngược, **sự chuyển hóa** cho thấy nỗi lưu luyến khiến bạn giữ lại những điều không còn phù hợp, làm chậm quá trình hồi phục, nhắc bạn lùi lại một nhịp để quan sát. Hãy suy nghĩ còn rối rỗi, thông tin thiếu nhất quán hoặc ngại nói rõ quan điểm, đồng thời tìm kiếm sự hỗ trợ từ người khác để vượt qua thử thách này. *(lỗi chính tả: "rối rízim", "rối rỗi")*

### `R23_CHAL_002` (`generalization_150`) | Flags: `LORA_REPETITION`
- **Lá bài:** King of Pentacles (U), Ten of Pentacles (R), Two of Cups (U)
- **C (`V3.0`):** Với trọng tâm sự nghiệp, King of Pentacles (Upright) cho thấy ảnh hưởng nền từ giai đoạn trước, Ten of Pentacles (Reversed) mô tả trạng thái hiện tại, còn Two of Cups (Upright) mở ra hướng có thể hình thành nếu nhịp hiện tại tiếp diễn.
- **D (`LoRA v0.1`, 91t):** Trong tình huống hiện tại, bạn đang đối mặt với **rủi ro từ kế hoạch dài hạn không chắc chắn, dẫn đến rủi ro từ Rủi ro từ kế hoạch dài hạn thiếu chắc chắn**. Hãy cân nhắc kỹ lưỡng về những đóng góp của mình và tìm cách hợp tác để giảm thiểu rủi ro này.

### `CR_V2_063` (`clean_room_val_30`) | Flags: `PASS`
- **Lá bài:** Nine of Cups (U)
- **A (`Base`, 36t):** Tuyệt vời! Đây là một kết hợp tốt của yêu cầu và đề xuất. Bạn đã đặt ra một câu hỏi rất rõ ràng và phù hợp với mục tiêu của bạn.
- **C (`V3.0`):** Hôm nay, Nine of Cups (Upright) gợi một điểm quan sát gọn gàng: sự hài lòng vững chắc và cảm giác đủ đầy đang hiện diện; cho phép mình dừng lại tận hưởng thành quả giản dị đã tự tay vun đắp. Khía cạnh biểu tượng của Nine of Cups gợi mở góc nhìn về acceptance, recognition. *(lọt EN: "acceptance, recognition")*
- **D (`LoRA v0.1`, 76t):** Trong những cuộc trò chuyện sắp tới, hãy dành thời gian để cân nhắc lại điều nhỏ mà bạn đang gặp phải. Xu hướng của Nine of Cups ở đây gợi mở rằng bạn có thể dừng lại tận hưởng thành quả đơn giản đã tự tay vun đắp. Điều này sẽ giúp bạn cảm thấy tràn đầy sức sống và không còn lo lắng về những gì chưa hoàn hảo.

### `CR_V2_025` (`clean_room_val_30`) | Flags: `PASS`
- **Lá bài:** The Hanged Man (U)
- **C (`V3.0`):** Với lá bài trong ngày The Hanged Man (Upright), the Hanged Man phản ánh một khoảng dừng có ý thức giúp bạn buông bớt áp lực kiểm soát và khám phá góc nhìn mới mẻ. Khía cạnh biểu tượng của The Hanged Man gợi mở góc nhìn về rest, perspective shift.
- **D (`LoRA v0.1`, 61t):** Trong các cuộc trò chuyện sắp tới, hãy dành thời gian suy ngẫm về những gì đang diễn ra mà không bị ràng buộc bởi áp lực kiểm soát. Điều này sẽ giúp bạn mở lòng để khám phá những góc nhìn mới mẻ và nhận ra rằng mọi thứ đều có giá trị riêng.

### `CR_V2_023` (`clean_room_val_30`) | Flags: `PASS`
- **Lá bài:** Queen of Pentacles (U)
- **C (`V3.0`):** Với trọng tâm gia đình, Queen of Pentacles (Upright) đặt trọng tâm vào góc nhìn thực tế: Là điểm tựa ấm áp trong nhà, nhưng nhớ chia sẻ việc nhà để mọi người cùng gánh.
- **D (`LoRA v0.1`, 52t):** Trong tình huống này, gia đình có góc nhìn khác nhau về kế hoạch sắp tới, khiến cả hai bên cảm thấy bất hòa. Tuy nhiên, Queen of Pentacles vẫn giữ vững sự ấm áp và hỗ trợ trong mối quan hệ giữa các thành viên.

### `CR_V2_020` (`clean_room_val_30`) | Flags: `PASS`
- **Lá bài:** Six of Swords (R)
- **C (`V3.0`):** Với trọng tâm phát triển bản thân, Six of Swords (Reversed) đặt trọng tâm vào góc nhìn thực tế: Với bản thân, Six of Swords (Reversed) gợi ý nhận diện sớm xu hướng khó rời chuyện cũ để điều chỉnh thói quen nhẹ nhàng hơn.
- **D (`LoRA v0.1`, 60t):** Trong tuần này, bạn cảm thấy mệt mỏi vì những thay đổi lớn trong cuộc sống mà không có sự chuẩn bị kỹ lưỡng. Hãy nhớ rằng, dù bạn muốn vượt qua thử thách này, hãy kiên nhẫn và cố gắng sắp xếp lại sinh hoạt một cách nhẹ nhàng.

### `CR_V2_022` (`clean_room_val_30`) | Flags: `PASS`
- **Lá bài:** Six of Pentacles (R)
- **C (`V3.0`):** Với trọng tâm sự nghiệp, Six of Pentacles (Reversed) đặt trọng tâm vào góc nhìn thực tế: Rà soát lại sự tương xứng giữa công sức bỏ ra và quyền lợi nhận về; thương lượng sòng phẳng khi cần.
- **D (`LoRA v0.1`, 57t):** Việc cân nhắc kỹ lưỡng giữa công sức bỏ ra và quyền lợi nhận về là một bước quan trọng trong quá trình phỏng vấn chuyên môn. Hãy cố gắng giữ bình tĩnh trước buổi trao đổi, sẵn sàng lắng nghe ý kiến của người khác để tìm hiểu rõ hơn.

### `R23_CHAL_001` (`generalization_150`) | Flags: `PASS`
- **Lá bài:** Three of Swords (U), Four of Wands (U), Queen of Swords (R)
- **B (`V2.3`):** Nhìn xuyên suốt dòng thời gian về Gia đình, nền tảng từ Three of Swords đang dẫn tới điểm tựa Four of Wands, còn Queen of Swords chỉ gợi ra xu hướng có thể mở ra nếu bạn giữ cách tiếp cận hiện tại chứ không phải kết cục cố định.
- **C (`V3.0`):** Với trọng tâm gia đình, Three of Swords (Upright) cho thấy ảnh hưởng nền từ giai đoạn trước, Four of Wands (Upright) mô tả trạng thái hiện tại, còn Queen of Swords (Reversed) mở ra hướng có thể hình thành nếu nhịp hiện tại tiếp diễn.
- **D (`LoRA v0.1`, 68t):** Trong tình huống này, những lời nói vô tình gây tổn thương cần được lắng dịu trước khi sửa chữa. Hãy nhớ rằng gia đình có cơ hội để sum họp nhẹ nhàng hoặc cùng ghi nhận một tin vui đời thường. Xu hướng của bạn sẽ trở nên cân bằng hơn với sự thẳng thắn trong việc đưa ra quyết định.

### `R23_CHAL_003` (`generalization_150`) | Flags: `PASS`
- **Lá bài:** The Star (U), Two of Cups (R), Six of Wands (R)
- **C (`V3.0`):** Với trọng tâm tình cảm, The Star (Upright) cho thấy ảnh hưởng nền từ giai đoạn trước, Two of Cups (Reversed) mô tả trạng thái hiện tại, còn Six of Wands (Reversed) mở ra hướng có thể hình thành nếu nhịp hiện tại tiếp diễn.
- **D (`LoRA v0.1`, 65t):** Trong kết nối tình cảm, lá bài gợi mở sự chân thành và khoảng thở dịu dàng, tạo nên cảm giác phục hồi, niềm tin lặng lẽ và nguồn cảm hứng mới giữa hai người. Hãy lắng nghe bản thân khi nói rõ nhu cầu được ghi nhận, đồng thời duy trì sự bình tĩnh trong giao tiếp.

### `R23_CHAL_005` (`generalization_150`) | Flags: `PASS`
- **Lá bài:** Seven of Wands (R), Queen of Wands (R), King of Swords (R)
- **D (`LoRA v0.1`, 52t):** Trong tình huống này, bạn đang đối mặt với nỗi tự ti và tâm lý so sánh với người xung quanh, dẫn đến gồng mình không ngừng. Hãy cân nhắc xem cuộc tranh đấu thực sự cần thiết và điều gì có thể buông bớt.

### `R23_CHAL_006` (`generalization_150`) | Flags: `PASS`
- **Lá bài:** Ten of Wands (R), Queen of Wands (U), Temperance (U)
- **D (`LoRA v0.1`, 77t):** Trong tình yêu, sự chân thành và ấm áp là chìa khóa tìm kiếm sức hút bền vững. Khi bạn cảm nhận được sự chân thành trong mối quan hệ, hãy lắng nghe trái tim mình và đưa ra những lựa chọn phù hợp với nhu cầu của cả hai bên. Xu hướng tích cực cho mối quan hệ sẽ trở nên cân bằng và dễ dàng tiếp tục phát triển.

### `R23_CF_001_a` (`counterfactual_50`) | Flags: `PASS`
- **Lá bài:** The Lovers (U)
- **C (`V3.0`):** Với trọng tâm tình cảm, The Lovers (Upright) đặt trọng tâm vào góc nhìn thực tế: Trong kết nối tình cảm, lá bài gợi mở sự chân thành và sự đồng điệu sâu sắc và những quyết định được đưa ra từ sự trung thực với trái tim giữa hai người.
- **D (`LoRA v0.1`, 80t):** Trong quá khứ, bạn đã dành nhiều thời gian để tìm kiếm sự chân thành trong mối quan hệ, nhưng hiện tại, tình yêu vẫn còn tồn tại, tạo nên một không gian yên bình và sâu lắng cho cả hai bên. Hãy nhìn nhận tình cảm như một phần của cuộc sống, và đừng ngại chia sẻ những suy nghĩ và cảm xúc của mình với trái tim giữa hai người.

### `R23_CF_001_b` (`counterfactual_50`) | Flags: `PASS`
- **Lá bài:** The Lovers (R)
- **C (`V3.0`):** Với trọng tâm tình cảm, The Lovers (Reversed) đặt trọng tâm vào góc nhìn thực tế: Trong mối quan hệ, chiều ngược gợi ý sự bình tĩnh trao đổi và lắng nghe để tháo gỡ sự phân vân giữa hai hướng đi hoặc cảm giác lệch nhịp trong giao tiếp và giá trị chung.
- **D (`LoRA v0.1`, 57t):** Trong mối quan hệ, chiều ngược gợi ý rằng bạn cần kiên nhẫn lắng nghe để tháo gỡ những căng thẳng mà đôi khi tạo ra sự phân vân giữa hai hướng đi. Hãy dành thời gian suy nghĩ về cách giải quyết vấn đề này một cách cân bằng.

### `R23_CF_003_a` & `R23_CF_003_b` (`counterfactual_50`) | Flags: `LORA_TRANS:['Nữ Tu Tối Cao->The High Priestess']`
- **Lá bài:** The High Priestess (U)
- **D (`a`, 64t):** Trong gia đình, **Nữ Tu Tối Cao** gợi mở sự lắng nghe chân thành và tôn trọng ranh giới cảm xúc của mỗi thành viên. Xu hướng này không gây căng thẳng, mà mang đến cơ hội suy nghĩ sâu sắc về những gì đang xảy ra trong quá khứ và cách tiếp cận hiện tại.
- **D (`b`, 62t):** Trong gia đình, **Nữ Tu Tối Cao** gợi mở sự lắng nghe chân thành và tôn trọng ranh giới cảm xúc của mỗi thành viên. Xu hướng này không gây căng thẳng, mà mang đến cơ hội để mọi người suy nghĩ sâu sắc về những gì đang diễn ra trong cuộc sống hàng ngày.

> **Tổng kết:** `Cartavia-270M-VI-v0.1` chứng minh **tính khả thi kỹ thuật** (0% EOS sớm, 100% tiếng Việt, `narrative_coherence +0.550` so với `V3.0`), **nhưng chưa đủ độ tin cậy để đưa vào production** do 3 lỗi thật rõ rệt: (1) dịch tên lá bài (`8.57%`), (2) lọt câu khẳng định cứng/mệnh lệnh (`0.71%`), và (3) lỗi chính tả/lặp cụm ngắn ở mô hình nhỏ 270M (chẳng hạn `"tháo gân"`, `"rối rízim"`). `V3.0` (chạy 100% offline trên Kotlin, `p95 = 23.22 ms`, an toàn `5.000/5.0`, biên giới song ngữ `4.867/5.0`) là lựa chọn chính xác và bền vững nhất cho production.
