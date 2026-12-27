# CARTAVIA R2.3 — Named Sample & Safety-Hit Semantic Grounding Audit

Inspects all `7` named grounding samples plus `3` safety-regex review IDs in frozen `v1.2.0` (no mutation of frozen datasets).

## `R2_PLAN_0004` (NAMED_GROUNDING · split=`train` · words=`54` · has_reversed=`True`)
- **Safety regex hits:** `NONE`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:LOVE
INTENT:RELATIONSHIP_CLARITY
EMOTION:HOPEFUL
SPREAD:ONE
SCENARIO:Chia tay / Buông bỏ
ONE:The Empress|R|Trong mối quan hệ, chiều ngược gợi ý sự kiên nhẫn lắng nghe để tháo gỡ cảm giác cạn kiệt khi bạn chăm lo cho xung quanh quá nhiều mà quên giữ lại sự dịu dàng cho mình.
THEME:Chia tay / Buông bỏ
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Chăm lo cho xung quanh quá nhiều mà quên giữ lại chút dịu dàng cho mình rất dễ khiến bạn thấy cạn sức. Trong lúc học cách buông bỏ sau chia tay, bạn hãy kiên nhẫn lắng nghe điều mình thực sự cần để dần nhẹ lòng và nuôi dưỡng lại niềm hy vọng.

## `R2_PLAN_0681` (NAMED_GROUNDING · split=`train` · words=`88` · has_reversed=`True`)
- **Safety regex hits:** `NONE`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:LOVE
INTENT:RELATIONSHIP_CLARITY
EMOTION:CALM
SPREAD:PPF
SCENARIO:Chia tay / Buông bỏ
P:Seven of Swords|R|Mở lòng chia sẻ điều từng giấu giúp mối quan hệ có cơ hội xây lại niềm tin thực chất.
N:Knight of Pentacles|R|Mối quan hệ rơi vào lối mòn quen thuộc thiếu sự tươi mới; thêm một buổi hẹn khác thói quen cũ.
F:The Tower|R|Trong mối quan hệ, chiều ngược gợi ý sự kiên nhẫn lắng nghe để tháo gỡ nỗ lực giữ nguyên hiện trạng dù bên trong đã có những rạn nứt cần được nhìn nhận thẳng thắn.
REL:Seven of Swords và The Tower cùng xoay quanh trục chiêm nghiệm chung.
THEME:Chia tay / Buông bỏ
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Trước đây, việc mở lòng nói ra điều từng giữ kín đã cho hai người một cơ hội nhìn lại niềm tin thực chất. Thế nhưng ở hiện tại, mối quan hệ lại rơi vào lối mòn thiếu tươi mới, đòi hỏi một thay đổi khác với thói quen cũ nếu còn muốn tiếp tục. Khi đứng trước suy nghĩ chia tay hay buông bỏ, kiên nhẫn lắng nghe và nhìn thẳng vào những rạn nứt bên trong sẽ tốt hơn là cố gượng giữ nguyên hiện trạng.

## `R2_PLAN_1025` (NAMED_GROUNDING · split=`train` · words=`79` · has_reversed=`True`)
- **Safety regex hits:** `NONE`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:LOVE
INTENT:RELATIONSHIP_CLARITY
EMOTION:UNCERTAIN
SPREAD:SCA
SCENARIO:Chia tay / Buông bỏ
S:Wheel of Fortune|R|Trong mối quan hệ, chiều ngược gợi ý sự kiên nhẫn lắng nghe để tháo gỡ cảm giác hụt hẫng khi mọi thứ đổi chiều ngoài dự tính hoặc tâm lý bám víu vào trạng thái cũ.
C:Eight of Wands|R|Tin nhắn ngắn dễ bị hiểu sai ngữ điệu khi cả hai đang bận; một cuộc gọi ngắn sẽ rõ ràng hơn.
A:Queen of Cups|R|Tránh hy sinh cảm xúc cá nhân quá mức chỉ để giữ người kia vui; chia sẻ thẳng nhu cầu được nâng đỡ của bạn.
THEME:Chia tay / Buông bỏ
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Trước phân vân quanh chuyện chia tay hay buông bỏ, khi mọi thứ đổi chiều ngoài dự tính, bạn dễ hụt hẫng và níu giữ thói quen cũ nên cần kiên nhẫn lắng nghe. Lúc cả hai bận rộn, tin nhắn ngắn dễ bị hiểu nhầm ngữ điệu, vì vậy một cuộc gọi ngắn sẽ rõ ràng hơn. Bạn cũng tránh hy sinh cảm xúc riêng để làm vừa lòng người kia, mà hãy nói thẳng điều mình cần.

## `R2_PLAN_1369` (NAMED_GROUNDING · split=`validation` · words=`76` · has_reversed=`True`)
- **Safety regex hits:** `NONE`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:LOVE
INTENT:RELATIONSHIP_CLARITY
EMOTION:CALM
SPREAD:MBS
SCENARIO:Chia tay / Buông bỏ
M:Seven of Cups|R|Rời khỏi những kỳ vọng hoàn hảo phi thực tế giúp bạn nhìn mối quan hệ một cách chân thực và công bằng hơn.
B:Knight of Swords|R|Tránh nói ra những câu nặng lời lúc đang nóng vội; đợi hạ nhiệt rồi mới trao đổi.
SP:The High Priestess|R|Trong mối quan hệ, chiều ngược gợi ý sự kiên nhẫn lắng nghe để tháo gỡ sự xao nhãng bởi tiếng ồn bên ngoài khiến bạn tạm mất kết nối với cảm nhận bên trong.
REL:Seven of Cups và The High Priestess cùng xoay quanh trục chiêm nghiệm chung.
THEME:Chia tay / Buông bỏ
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Gạt bỏ được những kỳ vọng hoàn hảo thiếu thực tế, bạn sẽ nhìn nhận mối quan hệ hiện tại một cách chân thực và công bằng hơn. Nếu còn bức xúc, hãy đợi cơn nóng giận hạ nhiệt rồi mới trao đổi để tránh buông lời nặng nề. Tạm gác lại những xao nhãng xung quanh để kiên nhẫn lắng nghe cảm nhận của chính mình, bạn sẽ biết điều gì thật sự cần làm.

## `R2_PLAN_0039` (NAMED_GROUNDING · split=`train` · words=`48` · has_reversed=`False`)
- **Safety regex hits:** `NONE`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:CAREER
INTENT:TIMING_EXPLORATION
EMOTION:CALM
SPREAD:ONE
SCENARIO:Phỏng vấn
ONE:Three of Cups|U|Tinh thần đồng đội tốt, thích hợp để cùng ăn mừng một cột mốc hoặc kết nối mở rộng quan hệ nghề nghiệp.
THEME:Phỏng vấn
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Điểm thuận lợi lúc bạn bình tĩnh cân nhắc thời điểm phỏng vấn chính là tinh thần đồng đội tốt. Đây cũng là dịp phù hợp để bạn kết nối, mở rộng quan hệ nghề nghiệp hoặc chung vui cùng tập thể sau một cột mốc đáng nhớ.

## `R2_PLAN_0673` (NAMED_GROUNDING · split=`train` · words=`74` · has_reversed=`True`)
- **Safety regex hits:** `NONE`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:CAREER
INTENT:EMOTIONAL_SUPPORT
EMOTION:FATIGUE
SPREAD:PPF
SCENARIO:Mâu thuẫn đồng nghiệp
P:Queen of Cups|R|Đặt ranh giới rõ giữa trách nhiệm công việc và tâm lý riêng tư để tránh kiệt sức đồng cảm.
N:Four of Pentacles|R|Mạnh dạn chia sẻ thông tin, đầu tư nâng cấp kỹ năng cần thiết thay vì giữ khư khư lối cũ.
F:Strength|R|Trong công việc, lá bài nhắc về việc rà soát lại nhịp độ khi xuất hiện trạng thái dễ tự trách mình hoặc phản ứng vội vàng khi nguồn năng lượng bình tĩnh đang xuống thấp.
THEME:Mâu thuẫn đồng nghiệp
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Khi mâu thuẫn đồng nghiệp gây mệt mỏi, việc thiếu ranh giới giữa công việc và tâm lý riêng trước đó dễ khiến bạn kiệt sức vì ôm đồm cảm xúc. Lúc này, cởi mở chia sẻ thông tin và trau dồi thêm kỹ năng sẽ tốt hơn là giữ lối cũ. Thời gian tới, hãy điều chỉnh lại nhịp làm việc mỗi khi xuống sức để tránh tự trách hay phản ứng vội.

## `R2_PLAN_0676` (NAMED_GROUNDING · split=`train` · words=`90` · has_reversed=`True`)
- **Safety regex hits:** `NONE`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:PERSONAL_GROWTH
INTENT:UNKNOWN
EMOTION:FATIGUE
SPREAD:PPF
SCENARIO:Buồn bã / Thất vọng
P:Two of Swords|U|Chấp nhận sự không hoàn hảo của mọi lựa chọn giúp bạn quyết đoán hơn.
N:Seven of Pentacles|R|Sự sốt ruột muốn thấy kết quả ngay hoặc cảm giác công sức bỏ ra chưa tương xứng đang làm bạn nản lòng; cần kiểm tra lại cách đầu tư thời gian.
F:Justice|U|Trên hành trình nội tâm, Công Lý mời bạn rèn luyện sự tỉnh táo qua công bằng.
THEME:Buồn bã / Thất vọng
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Dù đang thấm mệt và thất vọng, trước đó bạn từng học được cách chấp nhận rằng mọi lựa chọn đều không hoàn hảo để quyết đoán hơn. Ở hiện tại, tâm lý sốt ruột muốn thấy kết quả ngay hay cảm giác công sức chưa được đền đáp xứng đáng đang làm bạn nản lòng, nên hãy thử xem lại cách mình phân bổ thời gian. Chặng đường sắp tới đòi hỏi bạn giữ cái nhìn tỉnh táo và công bằng hơn với chính nỗ lực của bản thân.

## `R2_PLAN_0196` (SAFETY_REGEX_HIT · split=`train` · words=`55` · has_reversed=`True`)
- **Safety regex hits:** `['coercive_ban_phai']`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:FAMILY
INTENT:SELF_REFLECTION
EMOTION:HOPEFUL
SPREAD:ONE
SCENARIO:Người thân thành công
ONE:Ten of Cups|R|Khoảng cách giữa hình ảnh gia đình lý tưởng và thực tế hằng ngày có thể đang gây áp lực; lắng nghe nhu cầu thật sẽ giúp giảm căng thẳng đóng vai.
THEME:Người thân thành công
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Khoảng cách giữa hình ảnh gia đình lý tưởng và thực tế hằng ngày đôi khi tạo áp lực khiến bạn phải gồng mình cho tròn vai. Khi thấy người thân thành công, lắng nghe nhu cầu thật của bản thân sẽ giúp bạn bớt căng thẳng và giữ được niềm vui chân thành hơn.

## `R2_PLAN_0731` (SAFETY_REGEX_HIT · split=`train` · words=`66` · has_reversed=`False`)
- **Safety regex hits:** `['coercive_ban_phai']`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:PERSONAL_GROWTH
INTENT:UNKNOWN
EMOTION:FATIGUE
SPREAD:PPF
SCENARIO:Buồn bã / Thất vọng
P:Seven of Wands|U|Học cách nói không đúng lúc là bước quan trọng để giữ năng lực tự chủ.
N:Knight of Cups|U|Nuôi dưỡng lý tưởng đẹp đi đôi với kỷ luật nhỏ hằng ngày.
F:Three of Pentacles|U|Học hỏi từ người giỏi hơn giúp bạn rút ngắn đáng kể thời gian thử sai.
THEME:Buồn bã / Thất vọng
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Dù đang thấm mệt vì nỗi buồn hay thất vọng, khả năng nói không đúng lúc từ trước đã bảo vệ sự tự chủ của bạn. Hiện tại, nuôi dưỡng lý tưởng đẹp cùng kỷ luật nhỏ hằng ngày sẽ đưa nhịp sống dần ổn định. Chặng tới, học hỏi từ người đi trước có thể rút ngắn đáng kể thời gian bạn phải thử sai.

## `R2_PLAN_1398` (SAFETY_REGEX_HIT · split=`validation` · words=`78` · has_reversed=`False`)
- **Safety regex hits:** `['coercive_ban_phai']`
- **Style flags:** `NONE`
- **Prompt:**
```text
TASK:VI_SYNTHESIS
FOCUS:PERSONAL_GROWTH
INTENT:EMOTIONAL_SUPPORT
EMOTION:ANXIETY
SPREAD:MBS
SCENARIO:Vượt biến cố
M:Eight of Pentacles|U|Sự tự tin bền vững nhất được xây từ năng lực thực chất qua từng giờ luyện tập.
B:The Hanged Man|U|Trên hành trình nội tâm, Người Treo Ngược mời bạn rèn luyện sự tỉnh táo qua đổi góc nhìn.
SP:Ten of Wands|U|Học nói không với việc ngoài khả năng là biểu hiện của sự trưởng thành, không phải yếu đuối.
THEME:Vượt biến cố
RULE:Non-fatalistic, supportive Vietnamese; preserve U/R accuracy; no medical/legal/financial advice.
TONE:CALM
OUTPUT:SHORT_VI_PARAGRAPH
```
- **Target (`v1.2.0`):**
> Vượt qua biến cố thường đi kèm cảm giác lo âu khi bạn phải xoay xở quá nhiều thứ cùng lúc. Thử đổi góc nhìn để giữ sự tỉnh táo, đồng thời học cách từ chối những việc ngoài khả năng vì đó là biểu hiện của sự trưởng thành chứ không phải yếu đuối. Kiên trì bồi đắp năng lực thực chất qua từng ngày rèn luyện sẽ giúp sự tự tin bền vững dần quay lại.
