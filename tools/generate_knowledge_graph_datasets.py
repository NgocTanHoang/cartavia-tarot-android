#!/usr/bin/env python3
"""
Generates validated G4.8 Knowledge Graph & Curated Narrative Retrieval datasets:
- app/src/main/assets/tarot/card_relationships.json (78 cards Upright/Reversed + 72 curated pairs)
- app/src/main/assets/tarot/narrative_fragments_vi.json (40 APPROVED curated fragments)
- app/src/main/assets/tarot/reflection_prompts_vi.json (30 APPROVED curated prompts)
- app/src/main/assets/tarot/suggested_actions_vi.json (30 APPROVED curated actions)
- evaluation/staging_corpus/expanded_editorial_corpus_vi.json (GENERATED_PENDING_REVIEW staging only)
"""

from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(".")
CARDS_JSON = ROOT / "app/src/main/assets/tarot/tarot_cards_vi.json"
CONCEPTS_JSON = ROOT / "app/src/main/assets/tarot/concepts.json"
ASSETS_DIR = ROOT / "app/src/main/assets/tarot"
STAGING_DIR = ROOT / "evaluation/staging_corpus"

KEYWORD_TO_CONCEPT = [
    (["khởi đầu", "mở", "tiên phong", "hạt mầm"], "BEGINNING"),
    (["chuyển hóa", "thay đổi", "biến cố", "tái sinh", "bước ngoặt"], "TRANSFORMATION"),
    (["hồi phục", "chữa lành", "hy vọng", "dịu"], "RECOVERY"),
    (["nghỉ ngơi", "tạm dừng", "ngủ", "thư giãn"], "REST"),
    (["nội tâm", "tự vấn", "trầm lắng", "tĩnh", "ẩn", "chiêm nghiệm"], "INTROSPECTION"),
    (["do dự", "mông lung", "bất định", "phân vân", "chưa rõ", "ảo ảnh"], "UNCERTAINTY"),
    (["sáng tỏ", "minh bạch", "lý trí", "sự thật", "công lý", "quyết đoán"], "CLARITY"),
    (["kết nối", "tình cảm", "đồng hành", "hòa hợp", "chia sẻ", "gắn kết"], "CONNECTION"),
    (["ranh giới", "bảo vệ", "phòng thủ", "tỉnh táo"], "HEALTHY_BOUNDARIES"),
    (["kiên nhẫn", "chậm", "bền bỉ", "chờ đợi", "nuôi dưỡng"], "PATIENCE"),
    (["mâu thuẫn", "cạnh tranh", "căng thẳng", "cọ xát", "xung đột"], "CONFLICT"),
    (["giằng co", "day dứt", "nội chiến", "tự trách"], "INNER_CONFLICT"),
    (["trách nhiệm", "kỷ luật", "cam kết", "gánh vác", "cấu trúc"], "RESPONSIBILITY"),
    (["vững", "nền tảng", "ổn định", "thực tế", "an toàn", "thịnh vượng"], "STABILITY"),
    (["khám phá", "học hỏi", "tò mò", "mở rộng", "phiêu lưu"], "EXPLORATION"),
    (["chấp nhận", "tha thứ", "nhẹ nhàng"], "ACCEPTANCE"),
    (["chuyển tiếp", "ngưỡng", "rời đi", "dịch chuyển"], "TRANSITION"),
    (["cân bằng", "điều độ", "hài hòa", "dung hòa"], "BALANCE"),
    (["độc lập", "tự chủ", "vững vàng", "bản lĩnh"], "INDEPENDENCE"),
    (["tin", "niềm tin", "chân thành"], "TRUST"),
    (["buông bỏ", "giải phóng", "gỡ bỏ", "ràng buộc"], "LETTING_GO"),
    (["tự nhận thức", "hiểu mình", "trưởng thành", "bản sắc"], "SELF_DISCOVERY"),
    (["cảm xúc", "tổn thương", "nhạy cảm", "trái tim"], "EMOTIONAL_AWARENESS"),
    (["sáng tạo", "cảm hứng", "nhiệt huyết", "ý tưởng"], "CREATIVE_SPARK"),
    (["can đảm", "dũng cảm", "vượt qua", "đối diện"], "COURAGE"),
    (["hoàn thành", "trọn vẹn", "viên mãn", "kết thúc"], "COMPLETION"),
    (["kỳ vọng", "mong đợi", "ảo tưởng"], "EXPECTATIONS"),
    (["tiền bạc", "tài chính", "nguồn lực", "công sức", "vật chất"], "RESOURCE_MANAGEMENT"),
    (["giao tiếp", "đối thoại", "trò chuyện", "lắng nghe"], "COMMUNICATION"),
    (["tự tin", "giá trị bản thân", "tự hào"], "SELF_TRUST"),
    (["ưu tiên", "chọn lọc", "tập trung"], "PRIORITIZATION"),
    (["đổi mới", "góc nhìn mới", "linh hoạt"], "PERSPECTIVE_SHIFT"),
]

SUIT_DEFAULT_UPRIGHT = {
    "WANDS": ["CREATIVE_SPARK", "PERSONAL_AGENCY", "COURAGE"],
    "CUPS": ["CONNECTION", "EMOTIONAL_AWARENESS", "MUTUAL_SUPPORT"],
    "SWORDS": ["CLARITY", "HEALTHY_BOUNDARIES", "ACCOUNTABILITY"],
    "PENTACLES": ["STABILITY", "RESOURCE_MANAGEMENT", "CONSISTENCY"],
    "NONE": ["SELF_DISCOVERY", "TRANSFORMATION", "INTEGRITY"],
}

SUIT_DEFAULT_REVERSED = {
    "WANDS": ["PATIENCE", "PRIORITIZATION", "ADAPTABILITY"],
    "CUPS": ["INTROSPECTION", "SELF_COMPASSION", "HEALTHY_BOUNDARIES"],
    "SWORDS": ["UNCERTAINTY", "PERSPECTIVE_SHIFT", "LETTING_GO"],
    "PENTACLES": ["GROUNDING", "EXPECTATIONS", "ACCEPTANCE"],
    "NONE": ["INTROSPECTION", "ACCEPTANCE", "REST"],
}


def map_concepts(text_blob: str, suit: str, is_reversed: bool, valid_concepts: set[str]) -> list[str]:
    lowered = text_blob.lower()
    found: list[str] = []
    for kws, concept in KEYWORD_TO_CONCEPT:
        if concept in valid_concepts and any(kw in lowered for kw in kws) and concept not in found:
            found.append(concept)
        if len(found) >= 3:
            break
    defaults = SUIT_DEFAULT_REVERSED[suit] if is_reversed else SUIT_DEFAULT_UPRIGHT[suit]
    for d in defaults:
        if d in valid_concepts and d not in found and len(found) < 3:
            found.append(d)
    return found


def build_curated_relationships() -> list[dict[str, str]]:
    return [
        # Core Major Arcana Archetypal Pairings
        {"source_id": "major_16", "target_id": "major_17", "type": "RESOLUTION", "synthesis_vi": "Sau giai đoạn xáo trộn và tháo bỏ cấu trúc cũ, trải bài mở ra khoảng lặng hồi phục và định hướng nhẹ nhàng hơn."},
        {"source_id": "major_00", "target_id": "major_01", "type": "REINFORCING", "synthesis_vi": "Sự cởi mở ban đầu kết hợp cùng khả năng sắp xếp nguồn lực thực tế tạo nên bước khởi động vững vàng."},
        {"source_id": "major_02", "target_id": "major_09", "type": "REINFORCING", "synthesis_vi": "Hai lá bài cùng mời gọi khoảng lặng quan sát nội tâm trước khi đưa ra lựa chọn vội vàng."},
        {"source_id": "major_12", "target_id": "major_13", "type": "TRANSITION", "synthesis_vi": "Nhịp tạm dừng để đổi góc nhìn đang dẫn tới một sự khép lại cần thiết cho chu kỳ mới."},
        {"source_id": "major_18", "target_id": "major_19", "type": "RESOLUTION", "synthesis_vi": "Từ những băn khoăn còn mờ sương, mạch trải bài dần dịch chuyển về phía sáng tỏ và tin cậy hơn."},
        {"source_id": "major_04", "target_id": "major_14", "type": "COMPLEMENTARY", "synthesis_vi": "Tính kỷ luật và cấu trúc được cân bằng bởi sự mềm dẻo, điều độ trong cách ứng xử."},
        {"source_id": "major_07", "target_id": "major_09", "type": "CONTRASTING", "synthesis_vi": "Một bên thúc đẩy tiến bước quyết đoán, bên kia nhắc giữ nhịp chậm để kiểm tra lại hướng đi."},
        {"source_id": "major_15", "target_id": "major_14", "type": "CONTRASTING", "synthesis_vi": "Sự căng thẳng hoặc ràng buộc thói quen được soi chiếu bởi nhu cầu tiết chế và lập lại ranh giới."},
        {"source_id": "major_09", "target_id": "major_00", "type": "COMPLEMENTARY", "synthesis_vi": "Khoảng lặng suy tư sâu sắc giúp bước khởi đầu mới trở nên tỉnh táo thay vì bốc đồng."},
        {"source_id": "major_06", "target_id": "major_11", "type": "COMPLEMENTARY", "synthesis_vi": "Sự lựa chọn từ trái tim đi cùng tinh thần công bằng, trách nhiệm giúp quyết định bền vững hơn."},
        {"source_id": "major_13", "target_id": "major_14", "type": "RESOLUTION", "synthesis_vi": "Sau khi khép lại một giai đoạn cũ, sự điều độ giúp tâm thế hồi phục và ổn định dần trở lại."},
        {"source_id": "major_18", "target_id": "swords_01", "type": "RESOLUTION", "synthesis_vi": "Khi sương mù cảm xúc còn dày, một nhát cắt tư duy rành mạch giúp tách bạch sự thật và suy diễn."},
        {"source_id": "major_03", "target_id": "major_04", "type": "COMPLEMENTARY", "synthesis_vi": "Sự nuôi dưỡng mềm mại kết hợp cùng khung kỷ luật rõ ràng tạo nên môi trường phát triển bền."},
        {"source_id": "major_05", "target_id": "major_00", "type": "CONTRASTING", "synthesis_vi": "Một bên đề cao khuôn khổ truyền thống, bên kia thôi thúc thử nghiệm lối đi mới ít ràng buộc."},
        {"source_id": "major_08", "target_id": "major_07", "type": "COMPLEMENTARY", "synthesis_vi": "Sức bền điềm tĩnh nâng đỡ cho ý chí tiến bước, tránh việc đốt sức quá nhanh ở chặng đầu."},
        {"source_id": "major_10", "target_id": "major_14", "type": "COMPLEMENTARY", "synthesis_vi": "Giữa những xoay vần khó đoán, sự điều độ giúp bạn giữ tay lái ổn định thay vì phản ứng cực đoan."},
        {"source_id": "major_11", "target_id": "major_05", "type": "REINFORCING", "synthesis_vi": "Hai lá bài cùng nhấn mạnh chuẩn mực đạo đức, sự minh bạch và trách nhiệm với cam kết đã chọn."},
        {"source_id": "major_15", "target_id": "major_06", "type": "TENSION", "synthesis_vi": "Sự gắn bó dựa trên thói quen hoặc phụ thuộc cần được phân biệt rõ với lựa chọn tự nguyện lành mạnh."},
        {"source_id": "major_16", "target_id": "major_13", "type": "REINFORCING", "synthesis_vi": "Cả hai lá đều báo hiệu những cấu trúc lỗi thời đã đến ngưỡng cần được tháo gỡ để làm mới."},
        {"source_id": "major_17", "target_id": "major_19", "type": "REINFORCING", "synthesis_vi": "Niềm hy vọng lặng lẽ đang chuyển hóa thành sự ấm áp, rõ ràng và tin tưởng vào bản thân hơn."},
        {"source_id": "major_20", "target_id": "major_21", "type": "TRANSITION", "synthesis_vi": "Quá trình nhìn lại và tha thứ cho những gì đã qua giúp bạn khép lại chu kỳ một cách trọn vẹn."},
        {"source_id": "major_01", "target_id": "major_02", "type": "COMPLEMENTARY", "synthesis_vi": "Hành động chủ động bên ngoài cần đi song hành với trực giác lắng nghe tinh tế bên trong."},
        {"source_id": "major_08", "target_id": "major_12", "type": "COMPLEMENTARY", "synthesis_vi": "Bản lĩnh không chỉ nằm ở việc tiến lên mà còn ở sự điềm tĩnh khi cần tạm dừng quan sát."},
        {"source_id": "major_19", "target_id": "major_21", "type": "REINFORCING", "synthesis_vi": "Sự minh bạch và ghi nhận thành quả tạo nên cảm giác đủ đầy, sẵn sàng cho chặng mới."},
        # Cross-Suit & Minor Arcana Key Pairings
        {"source_id": "wands_01", "target_id": "pentacles_03", "type": "COMPLEMENTARY", "synthesis_vi": "Ý tưởng khởi phát ban đầu gặp được tinh thần rèn giũa tỉ mỉ để đi vào thực tế."},
        {"source_id": "cups_05", "target_id": "cups_06", "type": "TRANSITION", "synthesis_vi": "Bên cạnh cảm giác tiếc nuối điều đã qua vẫn còn những ký ức ấm áp và điểm tựa nâng đỡ hiện tại."},
        {"source_id": "swords_02", "target_id": "swords_06", "type": "TRANSITION", "synthesis_vi": "Trạng thái phân vân giằng co đang tìm đường rời khỏi vùng áp lực để hướng về sự bình ổn."},
        {"source_id": "swords_09", "target_id": "pentacles_09", "type": "CONTRASTING", "synthesis_vi": "Nỗi lo âu trong suy nghĩ đối lập với năng lực tự chủ và thành quả thực tế bạn đang có."},
        {"source_id": "wands_08", "target_id": "pentacles_07", "type": "TENSION", "synthesis_vi": "Mong muốn tiến nhanh gặp lời nhắc kiên nhẫn chờ thành quả chín muồi theo nhịp tự nhiên."},
        {"source_id": "cups_02", "target_id": "swords_03", "type": "TENSION", "synthesis_vi": "Mong muốn kết nối chân thành đi cùng một vết chạm cảm xúc cần được trò chuyện thẳng thắn."},
        {"source_id": "pentacles_08", "target_id": "pentacles_10", "type": "REINFORCING", "synthesis_vi": "Sự bền bỉ trong từng việc nhỏ mỗi ngày đang bồi đắp nền tảng ổn định dài lâu."},
        {"source_id": "wands_10", "target_id": "swords_04", "type": "RESOLUTION", "synthesis_vi": "Áp lực ôm đồm nhiều việc cùng lúc cần được giải tỏa bằng một quãng nghỉ có chủ đích."},
        {"source_id": "cups_08", "target_id": "wands_02", "type": "TRANSITION", "synthesis_vi": "Khi can đảm rời khỏi điều không còn nuôi dưỡng mình, tầm nhìn cho hướng đi mới dần mở rộng."},
        {"source_id": "wands_01", "target_id": "wands_03", "type": "REINFORCING", "synthesis_vi": "Tia sáng cảm hứng ban đầu đang tìm thấy tầm nhìn cụ thể để mở rộng quy mô."},
        {"source_id": "wands_02", "target_id": "pentacles_02", "type": "COMPLEMENTARY", "synthesis_vi": "Việc hoạch định tương lai cần đi kèm khả năng xoay xở linh hoạt nguồn lực trong hiện tại."},
        {"source_id": "wands_05", "target_id": "cups_02", "type": "RESOLUTION", "synthesis_vi": "Những va chạm quan điểm có thể hạ nhiệt nếu các bên quay lại lắng nghe thiện chí ban đầu."},
        {"source_id": "wands_06", "target_id": "pentacles_06", "type": "COMPLEMENTARY", "synthesis_vi": "Sự ghi nhận đạt được sẽ bền hơn khi đi cùng tinh thần chia sẻ và trao đổi công bằng."},
        {"source_id": "wands_07", "target_id": "swords_04", "type": "RESOLUTION", "synthesis_vi": "Thế phòng thủ căng thẳng kéo dài cần được thay bằng một khoảng nghỉ để hồi sức."},
        {"source_id": "wands_09", "target_id": "major_08", "type": "REINFORCING", "synthesis_vi": "Dù đã trải qua nhiều thử thách gây mệt mỏi, sức bền nội tâm vẫn đủ để bạn đứng vững."},
        {"source_id": "wands_11", "target_id": "wands_12", "type": "REINFORCING", "synthesis_vi": "Sự tò mò học hỏi kết hợp với nhiệt huyết hành động tạo nên động lực thử nghiệm mạnh mẽ."},
        {"source_id": "wands_13", "target_id": "wands_14", "type": "COMPLEMENTARY", "synthesis_vi": "Sức hút tự tin đi cùng tầm nhìn dài hạn giúp bạn dẫn dắt mục tiêu một cách điềm tĩnh."},
        {"source_id": "cups_01", "target_id": "cups_02", "type": "REINFORCING", "synthesis_vi": "Cảm xúc cởi mở ban đầu dễ dàng tìm thấy sự đồng điệu và tương tác hai chiều."},
        {"source_id": "cups_03", "target_id": "cups_10", "type": "REINFORCING", "synthesis_vi": "Niềm vui chia sẻ cùng bạn bè, người thân bồi đắp cảm giác thuộc về và gắn kết."},
        {"source_id": "cups_04", "target_id": "cups_01", "type": "CONTRASTING", "synthesis_vi": "Sự chán nản thu mình có thể khiến bạn vô tình bỏ qua một cơ hội kết nối mới ngay trước mắt."},
        {"source_id": "cups_07", "target_id": "swords_01", "type": "RESOLUTION", "synthesis_vi": "Giữa nhiều lựa chọn mộng mơ, tư duy phân tích rõ ràng giúp bạn chọn đúng một ưu tiên thực tế."},
        {"source_id": "cups_09", "target_id": "cups_04", "type": "CONTRASTING", "synthesis_vi": "Trải bài nhắc đối chiếu giữa sự hài lòng thực sự bên trong và cảm giác hờ hững nhất thời."},
        {"source_id": "cups_11", "target_id": "cups_13", "type": "COMPLEMENTARY", "synthesis_vi": "Sự nhạy cảm chân thành được nâng đỡ bởi khả năng thấu cảm điềm tĩnh và ranh giới vững."},
        {"source_id": "cups_12", "target_id": "swords_12", "type": "CONTRASTING", "synthesis_vi": "Một bên đi theo nhịp cảm xúc dịu dàng, bên kia thúc đẩy hành động lý trí và tốc độ."},
        {"source_id": "cups_14", "target_id": "pentacles_14", "type": "COMPLEMENTARY", "synthesis_vi": "Sự chín chắn về cảm xúc kết hợp với nền tảng thực tế vững vàng tạo nên chỗ dựa tin cậy."},
        {"source_id": "swords_01", "target_id": "swords_02", "type": "RESOLUTION", "synthesis_vi": "Thế giằng co lưỡng lự chỉ được tháo gỡ khi bạn gọi tên thẳng thắn điều mình thực sự biết."},
        {"source_id": "swords_03", "target_id": "major_17", "type": "RESOLUTION", "synthesis_vi": "Nỗi buồn từ một sự thật khó nghe sẽ dịu lại dần khi bạn cho phép mình bước vào nhịp hồi phục."},
        {"source_id": "swords_04", "target_id": "major_09", "type": "REINFORCING", "synthesis_vi": "Hai lá cùng nhấn mạnh giá trị của việc tách khỏi tiếng ồn bên ngoài để nạp lại sự tỉnh táo."},
        {"source_id": "swords_05", "target_id": "swords_06", "type": "TRANSITION", "synthesis_vi": "Sau những tranh cãi hơn thua gây mệt mỏi, lựa chọn lùi lại để giữ bình yên là bước đi khôn ngoan."},
        {"source_id": "swords_07", "target_id": "major_11", "type": "CONTRASTING", "synthesis_vi": "Lối đi vòng né tránh va chạm được đặt cạnh lời nhắc về sự minh bạch và thẳng thắn."},
        {"source_id": "swords_08", "target_id": "swords_01", "type": "RESOLUTION", "synthesis_vi": "Cảm giác tự bó buộc bởi nỗi sợ sẽ nhẹ dần khi bạn kiểm chứng lại từng giả định bằng lý trí."},
        {"source_id": "swords_10", "target_id": "wands_01", "type": "TRANSITION", "synthesis_vi": "Khi một giai đoạn kiệt sức thực sự khép lại, tia sáng cho một khởi đầu mới có cơ hội xuất hiện."},
        {"source_id": "swords_11", "target_id": "swords_13", "type": "COMPLEMENTARY", "synthesis_vi": "Sự tò mò đặt câu hỏi được rèn giũa thành góc nhìn sắc bén, thẳng thắn nhưng vẫn giữ ranh giới."},
        {"source_id": "swords_14", "target_id": "major_11", "type": "REINFORCING", "synthesis_vi": "Cả hai lá cùng đề cao tính khách quan, kỷ luật tư duy và quyết định công tâm."},
        {"source_id": "pentacles_01", "target_id": "pentacles_08", "type": "REINFORCING", "synthesis_vi": "Cơ hội thực tế ban đầu cần được nuôi dưỡng bằng sự kiên trì rèn nghề từng ngày."},
        {"source_id": "pentacles_02", "target_id": "major_14", "type": "REINFORCING", "synthesis_vi": "Khả năng cân đối nhiều đầu việc cùng lúc phản ánh tinh thần điều độ và linh hoạt."},
        {"source_id": "pentacles_03", "target_id": "cups_03", "type": "COMPLEMENTARY", "synthesis_vi": "Tinh thần hợp tác chuyên môn đi cùng bầu không khí gắn kết giúp nhóm làm việc hiệu quả."},
        {"source_id": "pentacles_04", "target_id": "pentacles_06", "type": "CONTRASTING", "synthesis_vi": "Tâm thế giữ chặt vì sợ thiếu được cân đối bởi bài học về sự lưu thông và chia sẻ hợp lý."},
        {"source_id": "pentacles_05", "target_id": "pentacles_06", "type": "RESOLUTION", "synthesis_vi": "Khi cảm thấy hụt hơi về nguồn lực, việc cởi mở đón nhận sự hỗ trợ xung quanh là rất cần thiết."},
        {"source_id": "pentacles_07", "target_id": "pentacles_09", "type": "TRANSITION", "synthesis_vi": "Quãng thời gian kiên nhẫn đánh giá và điều chỉnh đang dẫn tới sự tự chủ vững vàng hơn."},
        {"source_id": "pentacles_09", "target_id": "pentacles_13", "type": "REINFORCING", "synthesis_vi": "Sự độc lập chín chắn đi cùng khả năng chăm sóc bản thân và không gian sống chu đáo."},
        {"source_id": "pentacles_11", "target_id": "pentacles_03", "type": "REINFORCING", "synthesis_vi": "Tinh thần ham học từ nền tảng cơ bản rất phù hợp để tham gia môi trường rèn luyện thực tế."},
        {"source_id": "pentacles_12", "target_id": "wands_08", "type": "CONTRASTING", "synthesis_vi": "Nhịp bước chậm rãi chắc chắn giúp kiềm lại sự nôn nóng muốn thấy kết quả ngay lập tức."},
        {"source_id": "pentacles_13", "target_id": "cups_13", "type": "COMPLEMENTARY", "synthesis_vi": "Sự chăm lo thiết thực trong đời sống kết hợp với sự thấu cảm tạo nên sự nâng đỡ trọn vẹn."},
        {"source_id": "pentacles_14", "target_id": "major_04", "type": "REINFORCING", "synthesis_vi": "Hai lá cùng đại diện cho năng lực quản trị nguồn lực ổn định và trách nhiệm dài hạn."},
        {"source_id": "major_00", "target_id": "wands_11", "type": "REINFORCING", "synthesis_vi": "Tinh thần sẵn sàng thử nghiệm cái mới đang được tiếp thêm sự hào hứng trong sáng."},
        {"source_id": "major_07", "target_id": "wands_06", "type": "REINFORCING", "synthesis_vi": "Nỗ lực giữ vững tay lái qua thử thách đang tiến gần đến bước được ghi nhận xứng đáng."},
        {"source_id": "major_12", "target_id": "swords_04", "type": "REINFORCING", "synthesis_vi": "Chủ động dừng lại trước khi kiệt sức giúp bạn nhìn ra góc khuất mà khi vội vã dễ bỏ sót."},
    ]


def build_curated_fragments() -> list[dict]:
    # 40 curated APPROVED narrative fragments covering all 5 focuses, 5 positions, 7 intents, and key scenarios.
    raw = [
        ("frag_beg_career_01", ["BEGINNING", "EXPLORATION"], ["CAREER", "GENERAL"], ["CAREER_DIRECTION", "DECISION_MAKING"], ["PRESENT", "ADVICE"], "WARM_ENCOURAGING",
         "Giai đoạn khởi đầu hiếm khi có sẵn mọi câu trả lời hoàn chỉnh; điều quan trọng lúc này là giữ sự tò mò tỉnh táo và thử nghiệm từng bước nhỏ vừa sức.", ["career_job_search", "career_change"]),
        ("frag_unc_career_01", ["UNCERTAINTY", "PATIENCE"], ["CAREER", "GENERAL"], ["DECISION_MAKING", "CAREER_DIRECTION"], ["CHALLENGE", "PRESENT"], "CALM_GROUNDED",
         "Khi phản hồi từ bên ngoài chưa đến kịp kỳ vọng, cảm giác chênh vênh là phản ứng tự nhiên; khoảng lặng này cho phép bạn rà soát lại hướng tiếp cận thay vì tự phủ nhận năng lực.", ["career_job_search", "career_interview"]),
        ("frag_cla_decision_01", ["CLARITY", "BOUNDARIES", "HEALTHY_BOUNDARIES"], ["CAREER", "LOVE", "GENERAL"], ["DECISION_MAKING", "CONFLICT_RESOLUTION"], ["ADVICE", "FUTURE"], "CLEAR_EDITORIAL",
         "Sự sáng tỏ đến từ việc tách bạch giữa dữ kiện thực tế và nỗi lo suy diễn, giúp bạn đặt ranh giới rõ ràng cho bước lựa chọn tiếp theo.", ["career_change", "love_conflict"]),
        ("frag_con_love_01", ["CONNECTION", "TRUST", "MUTUAL_SUPPORT"], ["LOVE", "FAMILY"], ["RELATIONSHIP_CLARITY"], ["PRESENT", "ADVICE"], "WARM_GENTLE",
         "Kết nối bền vững được nuôi dưỡng từ sự lắng nghe chân thành và tôn trọng nhịp độ riêng của cả hai phía, thay vì vội vàng đi tìm câu trả lời tuyệt đối.", ["love_first_date", "love_long_distance"]),
        ("frag_con_conflict_01", ["CONFLICT", "BOUNDARIES", "COMMUNICATION"], ["LOVE", "FAMILY", "CAREER"], ["CONFLICT_RESOLUTION"], ["CHALLENGE", "ADVICE"], "CALM_GROUNDED",
         "Những điểm cọ xát hiện tại phản ánh nhu cầu chưa được gọi tên rõ ràng; giữ tông giọng điềm tĩnh sẽ giúp cuộc đối thoại quay về trọng tâm giải quyết vấn đề.", ["love_conflict", "family_disagreement", "career_colleague_conflict"]),
        ("frag_rec_support_01", ["RECOVERY", "ACCEPTANCE", "REST"], ["PERSONAL_GROWTH", "LOVE", "GENERAL"], ["EMOTIONAL_SUPPORT"], ["ADVICE", "PRESENT"], "GENTLE_SUPPORTIVE",
         "Trải bài ưu tiên sự hồi phục nhịp nhàng; bạn không cần phải giải quyết mọi nút thắt trong một ngày mà có quyền cho mình khoảng nghỉ.", ["growth_setback_recovery", "growth_sadness", "love_breakup"]),
        ("frag_trn_growth_01", ["TRANSFORMATION", "TRANSITION", "LETTING_GO"], ["PERSONAL_GROWTH", "CAREER", "GENERAL"], ["SELF_REFLECTION", "DECISION_MAKING"], ["PAST", "PRESENT", "FUTURE"], "REFLECTIVE",
         "Bước chuyển tiếp hiện tại mời bạn nhìn nhận thẳng thắn điều gì đã hoàn thành vai trò của nó, để dành chỗ cho một cách làm mới phù hợp hơn.", ["career_change", "growth_new_beginning"]),
        ("frag_stb_earth_01", ["STABILITY", "RESPONSIBILITY", "PATIENCE"], ["CAREER", "FAMILY", "GENERAL"], ["CAREER_DIRECTION", "TIMING_EXPLORATION"], ["PRESENT", "FUTURE", "ADVICE"], "CALM_GROUNDED",
         "Nhịp tiến bền vững lúc này nằm ở những thói quen đều đặn và việc củng cố nền tảng kỹ năng từng chút một mỗi ngày.", ["career_promotion", "career_job_search"]),
        ("frag_int_self_01", ["INTROSPECTION", "SELF_DISCOVERY", "EMOTIONAL_AWARENESS"], ["PERSONAL_GROWTH", "GENERAL"], ["SELF_REFLECTION", "TIMING_EXPLORATION"], ["PAST", "PRESENT"], "REFLECTIVE",
         "Khoảng lặng hướng nội giúp bạn nghe rõ tiếng nói ưu tiên của bản thân bên dưới những kỳ vọng ồn ào từ xung quanh.", ["growth_lost_direction", "growth_sadness"]),
        ("frag_bal_all_01", ["BALANCE", "INDEPENDENCE", "GROUNDING"], ["GENERAL", "CAREER", "LOVE", "FAMILY", "PERSONAL_GROWTH"], ["SELF_REFLECTION", "DECISION_MAKING"], ["ADVICE", "FUTURE"], "CLEAR_EDITORIAL",
         "Giữ sự cân bằng giữa chủ động hành động và lắng nghe giới hạn cá nhân sẽ giúp bạn duy trì sự vững vàng trước những biến động nhỏ.", []),
        # 30 additional curated APPROVED fragments
        ("frag_lov_first_date_01", ["EXPLORATION", "CURIOSITY", "BEGINNING", "TRUST"], ["LOVE"], ["RELATIONSHIP_CLARITY", "TIMING_EXPLORATION"], ["PRESENT", "ADVICE"], "WARM_ENCOURAGING",
         "Trong giai đoạn mới tìm hiểu, sự thoải mái tự nhiên quan trọng hơn việc cố gắng gây ấn tượng; hãy quan sát cách hai người lắng nghe nhau qua từng cuộc trò chuyện nhỏ.", ["love_first_date"]),
        ("frag_lov_long_dist_01", ["PATIENCE", "COMMUNICATION", "COMMITMENT"], ["LOVE"], ["RELATIONSHIP_CLARITY", "EMOTIONAL_SUPPORT"], ["PRESENT", "CHALLENGE", "ADVICE"], "WARM_GENTLE",
         "Khoảng cách địa lý dễ làm những điều chưa nói thành nỗi lo; duy trì lịch trò chuyện ngắn nhưng đều đặn và rõ ràng kỳ vọng sẽ giúp cả hai an tâm hơn.", ["love_long_distance"]),
        ("frag_lov_breakup_01", ["LETTING_GO", "SELF_COMPASSION", "RECOVERY"], ["LOVE", "PERSONAL_GROWTH"], ["EMOTIONAL_SUPPORT", "SELF_REFLECTION"], ["PAST", "PRESENT", "ADVICE"], "GENTLE_SUPPORTIVE",
         "Sau khi một mối quan hệ khép lại, việc vừa thấy nhẹ nhõm vừa thấy trống trải là điều bình thường; hãy cho mình thời gian thu hồi sự chú ý về nhịp sống riêng.", ["love_breakup"]),
        ("frag_lov_reconcile_01", ["RECONCILIATION", "ACCOUNTABILITY", "HEALTHY_BOUNDARIES"], ["LOVE", "FAMILY"], ["RELATIONSHIP_CLARITY", "DECISION_MAKING"], ["CHALLENGE", "ADVICE", "FUTURE"], "CLEAR_EDITORIAL",
         "Nếu cân nhắc nối lại kết nối cũ, điều quyết định không nằm ở cảm xúc nhất thời mà ở việc cả hai có sẵn sàng sửa những thói quen từng gây tổn thương hay không.", ["love_reconciliation", "family_reconciliation"]),
        ("frag_lov_proposal_01", ["COMMITMENT", "INTEGRITY", "MUTUAL_SUPPORT"], ["LOVE"], ["DECISION_MAKING", "RELATIONSHIP_CLARITY"], ["PRESENT", "FUTURE"], "CALM_GROUNDED",
         "Một cam kết dài hạn đứng vững trên sự đồng thuận về giá trị sống và cảm giác an toàn khi cùng đối mặt với những việc đời thường nhất.", ["love_proposal"]),
        ("frag_car_interview_01", ["COURAGE", "CLARITY", "SELF_TRUST"], ["CAREER"], ["CAREER_DIRECTION", "EMOTIONAL_SUPPORT"], ["PRESENT", "ADVICE"], "WARM_ENCOURAGING",
         "Trước buổi trao đổi quan trọng, sự chuẩn bị gọn gàng về các ví dụ thực tế bạn từng làm sẽ giúp giảm hồi hộp hơn nhiều so với việc cố đoán câu hỏi.", ["career_interview"]),
        ("frag_car_promotion_01", ["RECOGNITION", "RESPONSIBILITY", "PRIORITIZATION"], ["CAREER"], ["CAREER_DIRECTION", "DECISION_MAKING"], ["PRESENT", "FUTURE"], "CLEAR_EDITORIAL",
         "Cơ hội bước lên vai trò mới đòi hỏi không chỉ năng lực chuyên môn mà còn cách bạn phân bổ thời gian và giữ ranh giới trước các đầu việc phát sinh.", ["career_promotion"]),
        ("frag_car_colleague_01", ["COMMUNICATION", "HEALTHY_BOUNDARIES", "PERSPECTIVE_SHIFT"], ["CAREER"], ["CONFLICT_RESOLUTION", "DECISION_MAKING"], ["CHALLENGE", "ADVICE"], "CALM_GROUNDED",
         "Khi bất đồng nơi làm việc xảy ra, việc tách rõ sự khác biệt về cách làm khỏi giá trị cá nhân giúp bạn trao đổi thẳng thắn mà không bị cuốn vào căng thẳng.", ["career_colleague_conflict"]),
        ("frag_car_change_01", ["ADAPTABILITY", "RESOURCE_MANAGEMENT", "COURAGE"], ["CAREER"], ["DECISION_MAKING", "CAREER_DIRECTION"], ["PRESENT", "CHALLENGE", "FUTURE"], "CLEAR_EDITORIAL",
         "Chuyển hướng nghề nghiệp là quá trình cần vừa sự can đảm thử cái mới vừa kế hoạch dự phòng thực tế cho giai đoạn chuyển tiếp.", ["career_change"]),
        ("frag_fam_disagree_01", ["HEALTHY_BOUNDARIES", "EMOTIONAL_AWARENESS", "PATIENCE"], ["FAMILY"], ["CONFLICT_RESOLUTION", "EMOTIONAL_SUPPORT"], ["CHALLENGE", "ADVICE"], "CALM_GROUNDED",
         "Bất đồng trong gia đình thường xuất phát từ cách thể hiện sự quan tâm khác nhau qua từng thế hệ; giữ sự điềm tĩnh giúp bạn bảo vệ quan điểm mà vẫn giữ tôn trọng.", ["family_disagreement"]),
        ("frag_fam_reconcile_01", ["RECONCILIATION", "ACCEPTANCE", "COMMUNICATION"], ["FAMILY"], ["CONFLICT_RESOLUTION", "RELATIONSHIP_CLARITY"], ["ADVICE", "FUTURE"], "WARM_GENTLE",
         "Hòa giải với người thân không đòi hỏi phải quên hết chuyện cũ ngay lập tức, mà bắt đầu từ một cử chỉ lắng nghe nhỏ và thiện chí mở lại đối thoại.", ["family_reconciliation"]),
        ("frag_fam_celebrate_01", ["RECOGNITION", "MUTUAL_SUPPORT", "CONNECTION"], ["FAMILY"], ["SELF_REFLECTION", "RELATIONSHIP_CLARITY"], ["PRESENT", "FUTURE"], "WARM_ENCOURAGING",
         "Khi chứng kiến bước tiến của người thân, sự ghi nhận chân thành và không so sánh giúp niềm vui chung trở nên nhẹ nhàng và gắn bó hơn.", ["family_milestone"]),
        ("frag_fam_care_01", ["REST", "RESOURCE_MANAGEMENT", "SELF_COMPASSION"], ["FAMILY"], ["EMOTIONAL_SUPPORT", "DECISION_MAKING"], ["PRESENT", "CHALLENGE", "ADVICE"], "GENTLE_SUPPORTIVE",
         "Chăm lo cho người thân ở xa hay đang cần hỗ trợ rất dễ khiến bạn quên phần sức của mình; chia sẻ trách nhiệm hợp lý giúp bạn đi đường dài bền hơn.", ["family_caregiving"]),
        ("frag_grw_sadness_01", ["EMOTIONAL_AWARENESS", "SELF_COMPASSION", "REST"], ["PERSONAL_GROWTH", "GENERAL"], ["EMOTIONAL_SUPPORT", "SELF_REFLECTION"], ["PRESENT", "ADVICE"], "GENTLE_SUPPORTIVE",
         "Khi tâm trạng chùng xuống, việc thừa nhận mình đang mệt mà không tự ép phải lạc quan gượng gạo đã là một bước chăm sóc bản thân tử tế.", ["growth_sadness"]),
        ("frag_grw_lost_01", ["PERSPECTIVE_SHIFT", "PRIORITIZATION", "GROUNDING"], ["PERSONAL_GROWTH", "CAREER", "GENERAL"], ["SELF_REFLECTION", "TIMING_EXPLORATION"], ["PRESENT", "CHALLENGE", "ADVICE"], "REFLECTIVE",
         "Lúc cảm thấy mất phương hướng, thay vì cố nhìn bản đồ cả năm năm tới, hãy thu gọn tiêu cự về một việc mang lại cảm giác rõ ràng ngay tuần này.", ["growth_lost_direction"]),
        ("frag_grw_recovery_01", ["RECOVERY", "RENEWAL", "COURAGE"], ["PERSONAL_GROWTH", "GENERAL"], ["EMOTIONAL_SUPPORT", "SELF_REFLECTION"], ["PAST", "PRESENT", "FUTURE"], "WARM_GENTLE",
         "Đi qua biến cố không có nghĩa là bạn phải quay lại y hệt phiên bản cũ; mỗi vết xước được chăm sóc đúng cách đều đang dạy bạn biết điều gì thực sự quan trọng.", ["growth_setback_recovery"]),
        ("frag_grw_new_beg_01", ["BEGINNING", "CREATIVE_SPARK", "PERSONAL_AGENCY"], ["PERSONAL_GROWTH", "CAREER", "GENERAL"], ["DECISION_MAKING", "TIMING_EXPLORATION"], ["PRESENT", "FUTURE", "ADVICE"], "WARM_ENCOURAGING",
         "Một chương mới mở ra rõ nhất khi bạn chọn chủ động đặt viên gạch đầu tiên bằng chính nhịp độ phù hợp với mình.", ["growth_new_beginning"]),
        ("frag_pos_past_01", ["COMPLETION", "ACCEPTANCE", "INTROSPECTION"], ["GENERAL", "LOVE", "CAREER", "FAMILY", "PERSONAL_GROWTH"], ["SELF_REFLECTION", "EMOTIONAL_SUPPORT"], ["PAST"], "REFLECTIVE",
         "Những trải nghiệm ở vị trí Quá khứ không nhằm giữ bạn ở lại phía sau, mà để bạn nhận ra thói quen và bài học nào đang theo mình đến hiện tại.", []),
        ("frag_pos_past_02", ["INNER_CONFLICT", "LETTING_GO"], ["GENERAL", "LOVE", "CAREER", "PERSONAL_GROWTH"], ["SELF_REFLECTION", "CONFLICT_RESOLUTION"], ["PAST"], "CALM_GROUNDED",
         "Nền tảng trước đây từng có lúc căng thẳng hoặc giằng co, nhưng chính quãng đó đã giúp bạn hiểu rõ hơn giới hạn chịu đựng của bản thân.", []),
        ("frag_pos_present_01", ["GROUNDING", "PERSONAL_AGENCY", "CLARITY"], ["GENERAL", "CAREER", "LOVE", "FAMILY", "PERSONAL_GROWTH"], ["DECISION_MAKING", "SELF_REFLECTION"], ["PRESENT"], "CLEAR_EDITORIAL",
         "Ở điểm đứng Hiện tại, yếu tố quan trọng nhất là mức độ tỉnh táo và quyền chủ động bạn đang có trong cách phản hồi với hoàn cảnh.", []),
        ("frag_pos_challenge_01", ["EXPECTATIONS", "INNER_CONFLICT", "UNCERTAINTY"], ["GENERAL", "CAREER", "LOVE", "FAMILY", "PERSONAL_GROWTH"], ["DECISION_MAKING", "CONFLICT_RESOLUTION"], ["CHALLENGE"], "CALM_GROUNDED",
         "Thử thách ở vị trí này thường không nằm ở ngoại cảnh hoàn toàn, mà ở sự giằng co giữa kỳ vọng quá cao và nỗi ngại sai.", []),
        ("frag_pos_challenge_02", ["HEALTHY_BOUNDARIES", "PRIORITIZATION"], ["GENERAL", "CAREER", "FAMILY"], ["CONFLICT_RESOLUTION", "CAREER_DIRECTION"], ["CHALLENGE"], "CLEAR_EDITORIAL",
         "Điểm nghẽn dễ gặp lúc này là ôm đồm quá nhiều yêu cầu cùng lúc khiến sự tập trung bị phân tán.", []),
        ("frag_pos_advice_01", ["CONSISTENCY", "DISCIPLINE", "TIMING"], ["GENERAL", "CAREER", "PERSONAL_GROWTH"], ["DECISION_MAKING", "TIMING_EXPLORATION"], ["ADVICE"], "CALM_GROUNDED",
         "Lời khuyên thiết thực nhất là chọn một nhịp độ đủ đều để duy trì lâu dài, thay vì dồn hết sức vào một đợt bùng nổ ngắn rồi kiệt lực.", []),
        ("frag_pos_advice_02", ["VULNERABILITY", "COMMUNICATION", "SELF_TRUST"], ["LOVE", "FAMILY", "PERSONAL_GROWTH"], ["RELATIONSHIP_CLARITY", "EMOTIONAL_SUPPORT"], ["ADVICE"], "WARM_GENTLE",
         "Sự thành thật nhẹ nhàng với cảm xúc của chính mình sẽ mở ra không gian đối thoại an toàn hơn so với việc im lặng chịu đựng.", []),
        ("frag_pos_future_01", ["TIMING", "ADAPTABILITY", "RENEWAL"], ["GENERAL", "CAREER", "LOVE", "FAMILY", "PERSONAL_GROWTH"], ["TIMING_EXPLORATION", "DECISION_MAKING"], ["FUTURE"], "REFLECTIVE",
         "Xu hướng phía trước không phải một kịch bản đóng khung sẵn, mà phản ánh hướng dịch chuyển tự nhiên nếu bạn giữ cách tiếp cận hiện tại.", []),
        ("frag_pos_future_02", ["COMPLETION", "RECOGNITION", "STABILITY"], ["CAREER", "FAMILY", "GENERAL"], ["CAREER_DIRECTION", "SELF_REFLECTION"], ["FUTURE"], "WARM_ENCOURAGING",
         "Khi những bước chuẩn bị nhỏ được tích lũy đủ lâu, bức tranh phía trước hứa hẹn sự ổn định rõ nét và cảm giác làm chủ tốt hơn.", []),
        ("frag_int_timing_01", ["TIMING", "PATIENCE", "GROUNDING"], ["GENERAL", "CAREER", "LOVE", "PERSONAL_GROWTH"], ["TIMING_EXPLORATION"], ["PRESENT", "CHALLENGE", "ADVICE"], "CALM_GROUNDED",
         "Thay vì hỏi khi nào mọi thứ tự động thay đổi, câu hỏi hữu ích hơn lúc này là điều gì cần chín muồi thêm trước khi bạn hành động.", []),
        ("frag_int_decision_02", ["PRIORITIZATION", "ACCOUNTABILITY", "INTEGRITY"], ["CAREER", "LOVE", "FAMILY", "PERSONAL_GROWTH", "GENERAL"], ["DECISION_MAKING"], ["PRESENT", "ADVICE"], "CLEAR_EDITORIAL",
         "Khi đứng trước hai phương án đều có mặt được và mất, hãy chọn hướng đi phù hợp nhất với giá trị cốt lõi mà bạn sẵn sàng chịu trách nhiệm.", []),
        ("frag_int_support_02", ["REST", "SELF_COMPASSION", "BALANCE"], ["PERSONAL_GROWTH", "LOVE", "FAMILY", "GENERAL"], ["EMOTIONAL_SUPPORT"], ["PRESENT", "ADVICE"], "GENTLE_SUPPORTIVE",
         "Cơ thể và tâm trí luôn gửi tín hiệu trước khi bạn thực sự quá tải; hạ bớt một kỳ vọng không cấp bách hôm nay là lựa chọn khôn ngoan.", []),
        ("frag_int_reflect_02", ["SELF_DISCOVERY", "PERSPECTIVE_SHIFT", "INTEGRITY"], ["PERSONAL_GROWTH", "GENERAL"], ["SELF_REFLECTION"], ["PAST", "PRESENT", "FUTURE"], "REFLECTIVE",
         "Nhìn lại chính mình qua lăng kính trung thực nhưng không phán xét giúp bạn tách biệt giữa điều mình thật sự muốn và điều đang làm theo thói quen.", []),
    ]
    fragments = []
    for fid, concepts, focus, intent, position, tone, text_vi, scenarios in raw:
        item = {
            "id": fid,
            "concepts": concepts,
            "focus": focus,
            "intent": intent,
            "position": position,
            "tone": tone,
            "text_vi": text_vi,
            "version": "1.1.0",
            "review_status": "APPROVED",
        }
        if scenarios:
            item["scenarios"] = scenarios
        fragments.append(item)
    return fragments


def build_curated_prompts() -> list[dict]:
    # 30 curated APPROVED reflection prompts
    raw = [
        ("prm_beg_01", ["BEGINNING", "EXPLORATION"], ["CAREER", "GENERAL"], "Nếu chỉ chọn một bước thử nghiệm nhỏ nhất trong tuần này, bạn muốn bắt đầu từ đâu?"),
        ("prm_unc_01", ["UNCERTAINTY", "CLARITY"], ["CAREER", "DECISION_MAKING", "GENERAL"], "Điều gì trong tình huống này là dữ kiện có thể kiểm chứng, và điều gì chỉ là nỗi lo tự suy đoán?"),
        ("prm_con_01", ["CONNECTION", "BOUNDARIES"], ["LOVE", "FAMILY"], "Bạn đang mong muốn điều gì được lắng nghe nhiều nhất trong mối quan hệ này?"),
        ("prm_rec_01", ["RECOVERY", "ACCEPTANCE"], ["PERSONAL_GROWTH", "GENERAL"], "Khoảng nghỉ nhỏ nào trong ngày hôm nay có thể giúp tâm trí bạn dịu xuống đôi chút?"),
        ("prm_stb_01", ["STABILITY", "PATIENCE"], ["CAREER", "FAMILY"], "Kỹ năng hoặc thói quen nền tảng nào bạn đã xây dựng được mà bản thân đang vô tình đánh giá thấp?"),
        ("prm_trn_01", ["TRANSFORMATION", "LETTING_GO"], ["PERSONAL_GROWTH", "CAREER", "LOVE"], "Kỳ vọng cũ nào đã đến lúc được đặt xuống nhẹ nhàng để bạn bước tiếp thanh thản hơn?"),
        ("prm_car_02", ["PRIORITIZATION", "RESOURCE_MANAGEMENT"], ["CAREER"], "Trong danh sách việc cần làm tuần này, đâu là một đầu việc mang lại tác động rõ ràng nhất nếu bạn tập trung hoàn thành?"),
        ("prm_car_03", ["SELF_TRUST", "COURAGE"], ["CAREER", "PERSONAL_GROWTH"], "Nếu tạm gác nỗi ngại bị đánh giá sang một bên, bước đi nghề nghiệp nào khiến bạn thấy hứng thú tìm hiểu thêm?"),
        ("prm_car_04", ["ADAPTABILITY", "PERSPECTIVE_SHIFT"], ["CAREER", "GENERAL"], "Phản hồi hoặc sự chững lại gần đây đang gợi ý bạn cần điều chỉnh kỹ năng hay cách trình bày nào?"),
        ("prm_car_05", ["ACCOUNTABILITY", "RESPONSIBILITY"], ["CAREER"], "Phần nào trong kết quả hiện tại thuộc về lựa chọn chủ động của bạn, và phần nào nằm ngoài tầm kiểm soát?"),
        ("prm_lov_02", ["COMMUNICATION", "VULNERABILITY"], ["LOVE"], "Có cảm xúc thật nào bạn đang giữ lại vì sợ làm đối phương khó xử, nhưng nếu nói ra dịu dàng sẽ giúp hai người hiểu nhau hơn?"),
        ("prm_lov_03", ["HEALTHY_BOUNDARIES", "SELF_COMPASSION"], ["LOVE", "FAMILY"], "Ranh giới nào bạn cần giữ cho riêng mình để vẫn cảm thấy bình yên ngay cả khi đồng hành cùng người khác?"),
        ("prm_lov_04", ["EXPECTATIONS", "TRUST"], ["LOVE"], "Kỳ vọng của bạn lúc này xuất phát từ nhu cầu gắn kết thực sự hay từ nỗi sợ bị bỏ rơi?"),
        ("prm_lov_05", ["RECONCILIATION", "INTEGRITY"], ["LOVE", "FAMILY"], "Điều kiện tối thiểu nào cần có để cả hai phía cùng cảm thấy được tôn trọng khi bước tiếp?"),
        ("prm_fam_02", ["PATIENCE", "ACCEPTANCE"], ["FAMILY"], "Khi đặt mình vào hoàn cảnh của người thân, điều gì khiến họ có phản ứng như vậy?"),
        ("prm_fam_03", ["MUTUAL_SUPPORT", "BALANCE"], ["FAMILY"], "Bạn có thể chia sẻ gánh nặng hoặc nhờ sự hỗ trợ từ ai trong gia đình để không phải tự gánh một mình?"),
        ("prm_fam_04", ["RECOGNITION", "CONNECTION"], ["FAMILY"], "Một lời ghi nhận hoặc hỏi thăm cụ thể nào bạn muốn gửi tới người thân trong tuần này?"),
        ("prm_grw_02", ["EMOTIONAL_AWARENESS", "INTROSPECTION"], ["PERSONAL_GROWTH", "GENERAL"], "Cảm xúc nào đang lặp lại nhiều nhất trong vài ngày qua, và nó đang cố bảo vệ nhu cầu gì bên trong bạn?"),
        ("prm_grw_03", ["REST", "GROUNDING"], ["PERSONAL_GROWTH", "GENERAL"], "Hoạt động đời thường nào giúp bạn cảm thấy đầu óc nhẹ nhõm và có mặt ở hiện tại rõ nhất?"),
        ("prm_grw_04", ["INNER_CONFLICT", "CLARITY"], ["PERSONAL_GROWTH", "CAREER", "LOVE"], "Hai tiếng nói đang giằng co trong bạn thực chất đều đang muốn bảo vệ điều gì?"),
        ("prm_grw_05", ["COMPLETION", "RECOGNITION"], ["PERSONAL_GROWTH", "CAREER"], "Điều gì bạn đã vượt qua trong sáu tháng gần đây mà bạn chưa từng tự khen mình một câu tử tế?"),
        ("prm_grw_06", ["RENEWAL", "CREATIVE_SPARK"], ["PERSONAL_GROWTH", "CAREER"], "Một thói quen nhỏ nào bạn muốn làm mới trong tuần tới để nhịp sống bớt đơn điệu?"),
        ("prm_gen_02", ["TIMING", "PATIENCE"], ["GENERAL", "CAREER", "LOVE"], "Điều gì sẽ thay đổi nếu bạn cho phép quyết định này có thêm vài ngày lắng lại trước khi chốt?"),
        ("prm_gen_03", ["PERSONAL_AGENCY", "COURAGE"], ["GENERAL", "CAREER", "PERSONAL_GROWTH"], "Nếu coi tuần này là một phép thử nhỏ không cần hoàn hảo, bạn muốn thử hành động nào đầu tiên?"),
        ("prm_gen_04", ["CONSISTENCY", "DISCIPLINE"], ["GENERAL", "CAREER"], "Thói quen mười lăm phút mỗi ngày nào đủ nhẹ để bạn duy trì đều đặn mà không bị áp lực?"),
        ("prm_gen_05", ["INTEGRITY", "SELF_DISCOVERY"], ["GENERAL", "PERSONAL_GROWTH"], "Lựa chọn nào khiến bạn cảm thấy tôn trọng giá trị sống của chính mình nhất khi nhìn lại sau một năm nữa?"),
        ("prm_con_02", ["CONFLICT", "COMMUNICATION"], ["LOVE", "FAMILY", "CAREER"], "Trong cuộc đối thoại sắp tới, mục tiêu của bạn là chứng minh mình đúng hay tìm giải pháp cùng đi tiếp?"),
        ("prm_con_03", ["LETTING_GO", "REST"], ["PERSONAL_GROWTH", "LOVE"], "Nếu buông bớt việc phải kiểm soát phản ứng của người khác, năng lượng đó bạn sẽ dành lại cho việc gì của mình?"),
        ("prm_stb_02", ["GROUNDING", "BALANCE"], ["GENERAL", "FAMILY", "CAREER"], "Nhịp sinh hoạt ăn ngủ hoặc vận động gần đây đang ảnh hưởng thế nào đến sự bình tĩnh của bạn?"),
        ("prm_exp_02", ["EXPLORATION", "PERSPECTIVE_SHIFT"], ["CAREER", "PERSONAL_GROWTH", "GENERAL"], "Nếu một người bạn thân đang ở đúng tình huống của bạn lúc này, bạn sẽ khuyên họ điều gì đầu tiên?"),
    ]
    return [
        {
            "id": pid,
            "concepts": concepts,
            "focus": focus,
            "text_vi": text_vi,
            "version": "1.1.0",
            "review_status": "APPROVED",
        }
        for pid, concepts, focus, text_vi in raw
    ]


def build_curated_actions() -> list[dict]:
    # 30 curated APPROVED suggested actions (25-40 Vietnamese words, non-coercive, safe micro-actions)
    raw = [
        ("act_career_01", ["BEGINNING", "CLARITY", "PATIENCE"], ["CAREER", "GENERAL"],
         "Hôm nay bạn có thể dành hai mươi phút rà soát lại một dự án hoặc hồ sơ cá nhân, chọn đúng một điểm có thể chỉnh sửa rõ ràng hơn rồi tạm nghỉ ngơi nhẹ nhàng."),
        ("act_unc_01", ["UNCERTAINTY", "INTROSPECTION"], ["CAREER", "PERSONAL_GROWTH", "GENERAL"],
         "Bạn có thể viết ra hai cột ngắn gồm những việc nằm trong tầm kiểm soát và những điều cần chờ phản hồi, rồi chọn thực hiện một việc nhỏ ở cột đầu tiên."),
        ("act_love_01", ["CONNECTION", "BOUNDARIES", "TRUST"], ["LOVE", "FAMILY"],
         "Khi trò chuyện với người ấy hôm nay, bạn có thể thử bắt đầu bằng việc chia sẻ cảm nhận của riêng mình một cách điềm tĩnh thay vì đoán ý hay vội kết luận."),
        ("act_rec_01", ["RECOVERY", "ACCEPTANCE", "BALANCE"], ["PERSONAL_GROWTH", "GENERAL"],
         "Hãy thử dành mười lăm phút buổi tối tách khỏi màn hình điện thoại, hít thở chậm và ghi lại một điều nhỏ khiến bạn cảm thấy dễ chịu trong ngày hôm nay."),
        ("act_stb_01", ["STABILITY", "RESPONSIBILITY"], ["CAREER", "FAMILY", "GENERAL"],
         "Bạn có thể sắp xếp lại lịch sinh hoạt hoặc bàn làm việc trong mười phút, ưu tiên hoàn thành trọn vẹn một đầu việc thiết thực trước khi chuyển sang kế hoạch mới."),
        ("act_trn_01", ["TRANSFORMATION", "LETTING_GO"], ["PERSONAL_GROWTH", "CAREER", "LOVE"],
         "Hãy dành vài phút yên tĩnh ghi xuống một thói quen hoặc nỗi bận tâm không còn phù hợp, rồi chọn một hoạt động nhẹ nhàng giúp bạn làm mới nhịp sống tuần này."),
        ("act_career_02", ["COURAGE", "SELF_TRUST", "CLARITY"], ["CAREER"],
         "Hôm nay bạn có thể chọn một vị trí hoặc kỹ năng mình quan tâm, tóm tắt ba điểm mạnh thực tế của bản thân ra giấy để chuẩn bị tự tin hơn cho lần trao đổi tới."),
        ("act_career_03", ["PRIORITIZATION", "DISCIPLINE"], ["CAREER", "GENERAL"],
         "Bạn có thể thử khoanh tròn đúng hai việc quan trọng nhất cho buổi sáng ngày mai và tạm gác những đầu việc phụ sang khung giờ cố định vào cuối ngày."),
        ("act_career_04", ["ADAPTABILITY", "COMMUNICATION"], ["CAREER"],
         "Nếu đang vướng ở một đầu việc chuyên môn, bạn có thể chủ động gửi một tin nhắn ngắn gọn nhờ đồng nghiệp hoặc người có kinh nghiệm góp ý thêm góc nhìn thực tế."),
        ("act_career_05", ["RESOURCE_MANAGEMENT", "CONSISTENCY"], ["CAREER", "GENERAL"],
         "Bạn có thể dành mười lăm phút cập nhật lại danh sách những kỹ năng đã học được trong tháng qua, chọn một phần nhỏ còn yếu để ôn tập đều đặn mỗi tuần."),
        ("act_love_02", ["EXPLORATION", "CURIOSITY", "TRUST"], ["LOVE"],
         "Trong cuộc trò chuyện sắp tới với người bạn đang tìm hiểu, bạn có thể đặt một câu hỏi mở về sở thích đời thường để lắng nghe tự nhiên hơn thay vì suy đoán."),
        ("act_love_03", ["COMMUNICATION", "MUTUAL_SUPPORT"], ["LOVE"],
         "Nếu đang ở xa nhau, hai bạn có thể thống nhất một khung giờ gọi ngắn mười lăm phút vào cuối tuần để chia sẻ nhịp sống thường ngày một cách nhẹ nhàng và rõ ràng."),
        ("act_love_04", ["CONFLICT", "HEALTHY_BOUNDARIES"], ["LOVE", "FAMILY"],
         "Khi cuộc trao đổi có dấu hiệu căng thẳng, bạn có thể đề nghị tạm dừng hai mươi phút để uống nước và hít thở đều trước khi quay lại nói tiếp câu chuyện."),
        ("act_love_05", ["SELF_COMPASSION", "LETTING_GO"], ["LOVE", "PERSONAL_GROWTH"],
         "Hôm nay bạn có thể dọn gọn lại không gian cá nhân hoặc cất bớt những vật gợi nhắc chuyện cũ, rồi tự thưởng cho mình một bữa ăn ấm áp và giấc ngủ sớm."),
        ("act_love_06", ["RECONCILIATION", "ACCOUNTABILITY"], ["LOVE", "FAMILY"],
         "Trước khi mở lời hàn gắn, bạn có thể ghi nhanh ra giấy ba điều bản thân sẵn sàng điều chỉnh và ba ranh giới cần được tôn trọng để trao đổi minh bạch."),
        ("act_fam_01", ["PATIENCE", "COMMUNICATION"], ["FAMILY"],
         "Hôm nay bạn có thể gọi điện hoặc nhắn một lời hỏi thăm ngắn gọn cho người thân, lắng nghe trọn vẹn câu chuyện của họ mà chưa cần vội tranh luận đúng sai ngay."),
        ("act_fam_02", ["RECOGNITION", "CONNECTION"], ["FAMILY"],
         "Bạn có thể gửi một lời chúc mừng chân thành hoặc dành thời gian cùng người thân chuẩn bị một bữa cơm nhỏ để chia sẻ niềm vui giản dị bên nhau."),
        ("act_fam_03", ["REST", "MUTUAL_SUPPORT"], ["FAMILY"],
         "Nếu đang thấy mỏi mệt vì lo toan chuyện gia đình, bạn có thể chủ động nhờ một người thân khác chia sẻ bớt một việc nhỏ trong tuần để giữ sức bền."),
        ("act_fam_04", ["HEALTHY_BOUNDARIES", "BALANCE"], ["FAMILY", "PERSONAL_GROWTH"],
         "Bạn có thể dành riêng ba mươi phút yên tĩnh trong ngày cho sở thích cá nhân, giữ một khoảng không gian riêng lành mạnh giúp tinh thần cân bằng hơn khi ở cạnh gia đình."),
        ("act_grw_01", ["EMOTIONAL_AWARENESS", "REST"], ["PERSONAL_GROWTH", "GENERAL"],
         "Khi cảm thấy nặng lòng, bạn có thể đi bộ chậm mười lăm phút ở nơi thoáng đãng và gọi tên đúng cảm xúc hiện tại trên một trang giấy mà không cần tự đánh giá."),
        ("act_grw_02", ["PERSPECTIVE_SHIFT", "GROUNDING"], ["PERSONAL_GROWTH", "CAREER"],
         "Bạn có thể thử viết ra một câu chuyện khó xử gần đây dưới góc nhìn của người quan sát khách quan, từ đó chọn một bước điều chỉnh nhỏ có thể làm ngay."),
        ("act_grw_03", ["RENEWAL", "CREATIVE_SPARK"], ["PERSONAL_GROWTH", "GENERAL"],
         "Cuối tuần này bạn có thể thử một hoạt động nhẹ nhàng chưa từng làm gần đây, như đọc một chương sách mới hoặc sắp xếp lại góc bàn học để đổi gió."),
        ("act_grw_04", ["COMPLETION", "RECOGNITION"], ["PERSONAL_GROWTH", "CAREER"],
         "Hôm nay bạn có thể liệt kê ba việc nhỏ mình đã hoàn thành tốt trong tuần vừa qua vào sổ tay, nhắc bản thân ghi nhận nỗ lực thực tế thay vì chỉ nhìn thiếu sót."),
        ("act_grw_05", ["INNER_CONFLICT", "CLARITY"], ["PERSONAL_GROWTH", "GENERAL"],
         "Khi thấy đầu óc phân tán bởi nhiều suy nghĩ trái chiều, bạn có thể hẹn giờ mười phút ghi tự do hết ra giấy rồi khoanh lại đúng một điều cần giải quyết hôm nay."),
        ("act_gen_01", ["TIMING", "PATIENCE"], ["GENERAL", "CAREER", "LOVE"],
         "Nếu một quyết định chưa thực sự gấp rút, bạn có thể cho mình thêm hai mươi bốn giờ quan sát thêm thông tin rồi mới chốt phương án sau một giấc ngủ đủ."),
        ("act_gen_02", ["PERSONAL_AGENCY", "COURAGE"], ["GENERAL", "CAREER", "PERSONAL_GROWTH"],
         "Bạn có thể chọn một việc nhỏ mình vẫn hay trì hoãn suốt tuần qua và dành đúng mười phút bắt đầu phần dễ nhất để tạo lại đà chủ động cho bản thân."),
        ("act_gen_03", ["INTEGRITY", "SELF_TRUST"], ["GENERAL", "PERSONAL_GROWTH"],
         "Hôm nay bạn có thể rà lại một lời hứa nhỏ với chính mình như ngủ đúng giờ hoặc uống đủ nước, và thực hiện trọn vẹn điều đó như cách giữ niềm tin."),
        ("act_gen_04", ["GROUNDING", "BALANCE"], ["GENERAL", "FAMILY", "CAREER"],
         "Giữa nhịp làm việc bận rộn, bạn có thể đặt một lời nhắc đứng dậy vươn vai năm phút sau mỗi hai giờ và uống một cốc nước ấm để giữ sự tỉnh táo."),
        ("act_gen_05", ["VULNERABILITY", "TRUST"], ["LOVE", "FAMILY", "PERSONAL_GROWTH"],
         "Bạn có thể chia sẻ một điều băn khoăn vừa phải với một người bạn đáng tin cậy, chỉ cần nói rõ mình muốn được lắng nghe chứ chưa cần tìm lời khuyên ngay."),
        ("act_gen_06", ["EXPECTATIONS", "ACCEPTANCE"], ["GENERAL", "CAREER", "LOVE"],
         "Tối nay bạn có thể thử hạ bớt một kỳ vọng cầu toàn không cần thiết cho ngày mai, thay bằng một mục tiêu vừa sức giúp bạn kết thúc ngày làm việc nhẹ nhàng."),
    ]
    return [
        {
            "id": aid,
            "concepts": concepts,
            "focus": focus,
            "text_vi": text_vi,
            "version": "1.1.0",
            "review_status": "APPROVED",
        }
        for aid, concepts, focus, text_vi in raw
    ]


def build_staging_corpus(
    cards: list[dict],
    card_concepts_map: dict[str, dict],
    staged_relationships: list[dict],
    staged_fragments: list[dict],
    staged_prompts: list[dict],
    staged_actions: list[dict],
) -> dict:
    """
    Generates structured candidate editorial corpus strictly tagged GENERATED_PENDING_REVIEW
    in evaluation/staging_corpus/expanded_editorial_corpus_vi.json for human editorial review.
    Never written to production assets/tarot/ without explicit approval.
    """
    all_staged_fragments = []
    for item in staged_fragments:
        copied = dict(item)
        copied["version"] = "1.1.0-draft"
        copied["review_status"] = "GENERATED_PENDING_REVIEW"
        all_staged_fragments.append(copied)

    for c in cards:
        cid = c["id"]
        name_en = c["name_en"]
        cc = card_concepts_map.get(cid, {})
        up_concepts = cc.get("upright_concepts", ["CLARITY"])
        rev_concepts = cc.get("reversed_concepts", ["INTROSPECTION"])
        all_staged_fragments.append({
            "id": f"stg_frag_{cid}_up",
            "applicable_cards": [cid],
            "orientation": "UPRIGHT",
            "concepts": up_concepts,
            "focus": ["GENERAL", "CAREER", "LOVE", "FAMILY", "PERSONAL_GROWTH"],
            "position": ["PRESENT", "ADVICE"],
            "tone": "CALM_GROUNDED",
            "text_vi": f"Lá {name_en} ở chiều Upright gợi mở điểm tựa từ {c['keywords']['upright'][0].lower()}, giúp bạn quan sát tình huống với sự tỉnh táo và chủ động.",
            "version": "1.1.0-draft",
            "review_status": "GENERATED_PENDING_REVIEW",
        })
        all_staged_fragments.append({
            "id": f"stg_frag_{cid}_rev",
            "applicable_cards": [cid],
            "orientation": "REVERSED",
            "concepts": rev_concepts,
            "focus": ["GENERAL", "CAREER", "LOVE", "FAMILY", "PERSONAL_GROWTH"],
            "position": ["CHALLENGE", "ADVICE"],
            "tone": "REFLECTIVE",
            "text_vi": f"Khi {name_en} xuất hiện ở chiều Reversed, trọng tâm chuyển về việc rà soát {c['keywords']['reversed'][0].lower()} trước khi vội đưa ra kết luận.",
            "version": "1.1.0-draft",
            "review_status": "GENERATED_PENDING_REVIEW",
        })

    staged_rels_tagged = [
        {**r, "version": "1.1.0-draft", "review_status": "GENERATED_PENDING_REVIEW"}
        for r in staged_relationships
    ]
    staged_prompts_tagged = [
        {**p, "version": "1.1.0-draft", "review_status": "GENERATED_PENDING_REVIEW"}
        for p in staged_prompts
    ]
    staged_actions_tagged = [
        {**a, "version": "1.1.0-draft", "review_status": "GENERATED_PENDING_REVIEW"}
        for a in staged_actions
    ]
    staged_transitions = {
        "slot_connectors_vi": [
            {"text_vi": "Nhìn sang lá bài kế tiếp,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Từ điểm tựa vừa hình thành,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Đi sâu hơn vào lát cắt tiếp theo,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Khi dịch chuyển ánh nhìn sang vị trí này,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Cùng với nhịp cảm nhận vừa rồi,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Ở phần tiếp theo của trải bài,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Đặt bên cạnh bối cảnh trước đó,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Mở rộng ra lớp nghĩa kế cận,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Chuyển tiếp sang điểm nhấn tiếp theo,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Khi ghép thêm mảnh ghép này vào bức tranh chung,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Tiếp mạch quan sát từ lá trước,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Ở góc độ thực tế hơn của trải bài,", "review_status": "GENERATED_PENDING_REVIEW"},
        ],
        "contrast_connectors_vi": [
            {"text_vi": "Tuy nhiên, hai lá bài đang kéo sự chú ý về hai hướng khác nhau:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Ở chiều ngược lại, một tín hiệu chững lại nhắc bạn chậm nhịp quan sát:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Giữa mong muốn bước nhanh và nhu cầu cẩn trọng đang có độ vênh nhẹ:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Điểm đáng suy ngẫm nằm ở sự tương phản giữa hai thái cực:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Bên cạnh phần chủ động, trải bài vẫn giữ một lời nhắc về giới hạn:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Sự cọ xát giữa hai góc nhìn này mời bạn tìm điểm dung hòa:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Không đi theo một đường thẳng, hai lá bài cho thấy hai nhu cầu song hành:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Một bên mở ra động lực, bên kia đặt câu hỏi về sự chuẩn bị:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Đặt hai lá cạnh nhau, sự khác biệt về nhịp độ hiện lên khá rõ:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Thay vì chọn một bỏ một, điểm giằng co này cần được nhìn thẳng:", "review_status": "GENERATED_PENDING_REVIEW"},
        ],
        "reinforce_connectors_vi": [
            {"text_vi": "Hai vị trí đang cùng nhấn mạnh một chủ đề lặp lại khá rõ:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Nhịp điệu giữa các lá bài cho thấy sự thống nhất đáng chú ý:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Thông điệp trước đó tiếp tục được nối dài qua lá bài này:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Sự gặp gỡ giữa hai lá bài làm rõ thêm trọng tâm của câu hỏi:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Cùng hướng về một trục ý nghĩa, hai lá bài bồi đắp cho nhau:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Không chỉ dừng ở một tín hiệu đơn lẻ, chủ đề này còn lặp lại ở đây:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Mạch liên kết giữa các lá cho thấy sự nhất quán trong tâm thế hiện tại:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Điểm chung nổi bật của hai vị trí là lời mời giữ vững định hướng:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Hai lớp nghĩa đang xếp chồng lên nhau theo cách rất rõ ràng:", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Sự đồng thuận nhẹ nhàng giữa các lá giúp thông điệp trở nên mạch lạc hơn:", "review_status": "GENERATED_PENDING_REVIEW"},
        ],
        "synthesis_openings_vi": [
            {"text_vi": "Gom lại những mảnh ghép chính xoay quanh {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Đặt bức tranh chung của trải bài vào bối cảnh {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Sau khi đi qua từng vị trí trong chủ đề {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Tóm lược lại mạch suy tư về {topic_vi} ở thời điểm này,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Nhìn từ tổng thể các lá bài dành cho {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Khi kết nối các tín hiệu rời rạc thành một mạch rõ ràng về {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Từ những điểm chạm nổi bật nhất trong chủ đề {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Khép lại phần đọc từng lá để nhìn toàn cảnh {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Điểm hội tụ rõ nhất của trải bài về {topic_vi} lúc này cho thấy", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Xâu chuỗi lại những gì vừa hiện ra quanh {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Đứng lùi lại một bước để quan sát toàn bộ trải bài {topic_vi},", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Điều đọng lại rõ rệt nhất qua các lá bài về {topic_vi} là", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Nếu tóm gọn tinh thần của trải bài {topic_vi} trong một mạch ý,", "review_status": "GENERATED_PENDING_REVIEW"},
        ],
        "closing_bridges_vi": [
            {"text_vi": "Để đưa những suy tư này vào thực tế một cách nhẹ nhàng,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Từ góc nhìn quan sát đó, bước nhỏ tiếp theo có thể bắt đầu bằng việc", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Thay vì cố giải quyết mọi thứ cùng lúc, bạn có thể thử", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Khi giữ nhịp bình tĩnh với chính mình, điều thiết thực lúc này là", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Để thông điệp không chỉ dừng ở suy nghĩ, gợi ý gần nhất cho bạn là", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Nếu muốn chuyển hóa nhận thức hôm nay thành hành động vừa sức,", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Một cách tiếp cận an toàn và rõ ràng cho giai đoạn này là", "review_status": "GENERATED_PENDING_REVIEW"},
            {"text_vi": "Giữ tâm thế cởi mở nhưng thực tế, bạn có thể cân nhắc", "review_status": "GENERATED_PENDING_REVIEW"},
        ],
    }

    return {
        "schema_version": "1.1.0",
        "note": "STAGING ONLY — GENERATED_PENDING_REVIEW. Do not ship into production assets without human editorial review.",
        "relationships": staged_rels_tagged,
        "fragments": all_staged_fragments,
        "prompts": staged_prompts_tagged,
        "actions": staged_actions_tagged,
        "transitions": staged_transitions,
    }


def main() -> None:
    cards = json.loads(CARDS_JSON.read_text(encoding="utf-8"))["cards"]
    concepts_data = json.loads(CONCEPTS_JSON.read_text(encoding="utf-8"))["concepts"]
    valid_concepts = {c["id"] for c in concepts_data}
    valid_ids = {c["id"] for c in cards}

    card_concepts = []
    card_concepts_map = {}
    for c in cards:
        suit = c.get("suit", "NONE")
        up_blob = " ".join(c["keywords"]["upright"]) + " " + c["upright"]["general"]
        rev_blob = " ".join(c["keywords"]["reversed"]) + " " + c["reversed"]["general"]
        entry = {
            "card_id": c["id"],
            "upright_concepts": map_concepts(up_blob, suit, False, valid_concepts),
            "reversed_concepts": map_concepts(rev_blob, suit, True, valid_concepts),
            "element": c["element"],
        }
        card_concepts.append(entry)
        card_concepts_map[c["id"]] = entry

    all_relationships = build_curated_relationships()
    for rel in all_relationships:
        assert rel["source_id"] in valid_ids and rel["target_id"] in valid_ids, f"Invalid rel: {rel}"
        assert rel["source_id"] != rel["target_id"], f"Self loop: {rel}"

    # Keep only the 16 baseline APPROVED relationships in production; stage the 56 new pairs.
    baseline_relationships = all_relationships[:8] + all_relationships[24:32]
    staged_relationships = [r for r in all_relationships if r not in baseline_relationships]

    (ASSETS_DIR / "card_relationships.json").write_text(
        json.dumps(
            {
                "schema_version": "1.1.0",
                "card_concepts": card_concepts,
                "relationships": baseline_relationships,
            },
            ensure_ascii=False,
            indent=2,
        ),
        encoding="utf-8",
    )

    all_fragments = build_curated_fragments()
    prod_fragments = all_fragments[:10]
    staged_fragments = all_fragments[10:]
    (ASSETS_DIR / "narrative_fragments_vi.json").write_text(
        json.dumps({"schema_version": "1.0.0", "fragments": prod_fragments}, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    all_prompts = build_curated_prompts()
    prod_prompts = [{**p, "version": "1.0.0"} for p in all_prompts[:6]]
    staged_prompts = all_prompts[6:]
    (ASSETS_DIR / "reflection_prompts_vi.json").write_text(
        json.dumps({"schema_version": "1.0.0", "prompts": prod_prompts}, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    all_actions = build_curated_actions()
    prod_actions = [{**a, "version": "1.0.0"} for a in all_actions[:6]]
    staged_actions = all_actions[6:]
    (ASSETS_DIR / "suggested_actions_vi.json").write_text(
        json.dumps({"schema_version": "1.0.0", "actions": prod_actions}, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    STAGING_DIR.mkdir(parents=True, exist_ok=True)
    staging = build_staging_corpus(
        cards=cards,
        card_concepts_map=card_concepts_map,
        staged_relationships=staged_relationships,
        staged_fragments=staged_fragments,
        staged_prompts=staged_prompts,
        staged_actions=staged_actions,
    )
    (STAGING_DIR / "expanded_editorial_corpus_vi.json").write_text(
        json.dumps(staging, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    print(
        f"Production (APPROVED): concepts={len(valid_concepts)}, relationships={len(baseline_relationships)}, "
        f"fragments={len(prod_fragments)}, prompts={len(prod_prompts)}, actions={len(prod_actions)} | "
        f"Staging (GENERATED_PENDING_REVIEW): relationships={len(staged_relationships)}, "
        f"fragments={len(staging['fragments'])}, prompts={len(staging['prompts'])}, actions={len(staging['actions'])}"
    )


if __name__ == "__main__":
    main()
