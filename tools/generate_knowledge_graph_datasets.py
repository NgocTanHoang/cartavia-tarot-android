#!/usr/bin/env python3
"""
Generates validated G4.4 Knowledge Graph & Narrative Retrieval datasets:
- app/src/main/assets/tarot/card_relationships.json (all 78 cards, Upright & Reversed)
- app/src/main/assets/tarot/narrative_fragments_vi.json
- app/src/main/assets/tarot/reflection_prompts_vi.json
- app/src/main/assets/tarot/suggested_actions_vi.json
"""

from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(".")
CARDS_JSON = ROOT / "app/src/main/assets/tarot/tarot_cards_vi.json"
ASSETS_DIR = ROOT / "app/src/main/assets/tarot"

KEYWORD_TO_CONCEPT = [
    (["khởi đầu", "mở", "tiên phong", "hạt mầm"], "BEGINNING"),
    (["chuyển hóa", "thay đổi", "biến cố", "tái sinh", "bước ngoặt"], "TRANSFORMATION"),
    (["hồi phục", "chữa lành", "hy vọng", "nghỉ ngơi", "dịu"], "RECOVERY"),
    (["nội tâm", "tự vấn", "trầm lắng", "tĩnh", "ẩn", "chiêm nghiệm"], "INTROSPECTION"),
    (["do dự", "mông lung", "bất định", "phân vân", "chưa rõ", "ảo ảnh"], "UNCERTAINTY"),
    (["sáng tỏ", "minh bạch", "lý trí", "sự thật", "công lý", "quyết đoán"], "CLARITY"),
    (["kết nối", "tình cảm", "đồng hành", "hòa hợp", "chia sẻ", "gắn kết"], "CONNECTION"),
    (["ranh giới", "bảo vệ", "phòng thủ", "tỉnh táo"], "BOUNDARIES"),
    (["kiên nhẫn", "chậm", "bền bỉ", "chờ đợi", "nuôi dưỡng"], "PATIENCE"),
    (["mâu thuẫn", "cạnh tranh", "căng thẳng", "cọ xát", "xung đột"], "CONFLICT"),
    (["trách nhiệm", "kỷ luật", "cam kết", "gánh vác", "cấu trúc"], "RESPONSIBILITY"),
    (["vững", "nền tảng", "ổn định", "thực tế", "an toàn", "thịnh vượng"], "STABILITY"),
    (["khám phá", "học hỏi", "tò mò", "mở rộng", "phiêu lưu"], "EXPLORATION"),
    (["chấp nhận", "buông", "tha thứ", "nhẹ nhàng"], "ACCEPTANCE"),
    (["chuyển tiếp", "ngưỡng", "rời đi", "dịch chuyển"], "TRANSITION"),
    (["cân bằng", "điều độ", "hài hòa", "dung hòa"], "BALANCE"),
    (["độc lập", "tự chủ", "vững vàng", "bản lĩnh"], "INDEPENDENCE"),
    (["tin", "niềm tin", "chân thành"], "TRUST"),
    (["buông bỏ", "giải phóng", "gỡ bỏ", "ràng buộc"], "LETTING_GO"),
    (["tự nhận thức", "hiểu mình", "trưởng thành", "bản sắc"], "SELF_DISCOVERY"),
]

SUIT_DEFAULT_UPRIGHT = {
    "WANDS": ["BEGINNING", "EXPLORATION"],
    "CUPS": ["CONNECTION", "RECOVERY"],
    "SWORDS": ["CLARITY", "BOUNDARIES"],
    "PENTACLES": ["STABILITY", "PATIENCE"],
    "NONE": ["SELF_DISCOVERY", "TRANSFORMATION"],
}

SUIT_DEFAULT_REVERSED = {
    "WANDS": ["PATIENCE", "BALANCE"],
    "CUPS": ["INTROSPECTION", "BOUNDARIES"],
    "SWORDS": ["UNCERTAINTY", "LETTING_GO"],
    "PENTACLES": ["STABILITY", "ACCEPTANCE"],
    "NONE": ["INTROSPECTION", "ACCEPTANCE"],
}


def map_concepts(text_blob: str, suit: str, is_reversed: bool) -> list[str]:
    lowered = text_blob.lower()
    found: list[str] = []
    for kws, concept in KEYWORD_TO_CONCEPT:
        if any(kw in lowered for kw in kws) and concept not in found:
            found.append(concept)
        if len(found) >= 3:
            break
    defaults = SUIT_DEFAULT_REVERSED[suit] if is_reversed else SUIT_DEFAULT_UPRIGHT[suit]
    for d in defaults:
        if d not in found and len(found) < 3:
            found.append(d)
    return found


def main() -> None:
    cards = json.loads(CARDS_JSON.read_text(encoding="utf-8"))["cards"]
    valid_ids = {c["id"] for c in cards}

    card_concepts = []
    for c in cards:
        suit = c.get("suit", "NONE")
        up_blob = " ".join(c["keywords"]["upright"]) + " " + c["upright"]["general"]
        rev_blob = " ".join(c["keywords"]["reversed"]) + " " + c["reversed"]["general"]
        card_concepts.append({
            "card_id": c["id"],
            "upright_concepts": map_concepts(up_blob, suit, False),
            "reversed_concepts": map_concepts(rev_blob, suit, True),
            "element": c["element"],
        })

    curated_relationships = [
        {"source_id": "major_16", "target_id": "major_17", "type": "RESOLUTION", "synthesis_vi": "Sau giai đoạn xáo trộn và tháo bỏ cấu trúc cũ, trải bài mở ra khoảng lặng hồi phục và định hướng nhẹ nhàng hơn."},
        {"source_id": "major_00", "target_id": "major_01", "type": "REINFORCING", "synthesis_vi": "Sự cởi mở ban đầu kết hợp cùng khả năng sắp xếp nguồn lực thực tế tạo nên bước khởi động vững vàng."},
        {"source_id": "major_02", "target_id": "major_09", "type": "REINFORCING", "synthesis_vi": "Hai lá bài cùng mời gọi khoảng lặng quan sát nội tâm trước khi đưa ra lựa chọn vội vàng."},
        {"source_id": "major_12", "target_id": "major_13", "type": "TRANSITION", "synthesis_vi": "Nhịp tạm dừng để đổi góc nhìn đang dẫn tới một sự khép lại cần thiết cho chu kỳ mới."},
        {"source_id": "major_18", "target_id": "major_19", "type": "RESOLUTION", "synthesis_vi": "Từ những băn khoăn còn mờ sương, mạch trải bài dần dịch chuyển về phía sáng tỏ và tin cậy hơn."},
        {"source_id": "major_04", "target_id": "major_14", "type": "COMPLEMENTARY", "synthesis_vi": "Tính kỷ luật và cấu trúc được cân bằng bởi sự mềm dẻo, điều độ trong cách ứng xử."},
        {"source_id": "major_07", "target_id": "major_09", "type": "CONTRASTING", "synthesis_vi": "Một bên thúc đẩy tiến bước quyết đoán, bên kia nhắc giữ nhịp chậm để kiểm tra lại hướng đi."},
        {"source_id": "major_15", "target_id": "major_14", "type": "CONTRASTING", "synthesis_vi": "Sự căng thẳng hoặc ràng buộc thói quen được soi chiếu bởi nhu cầu tiết chế và lập lại ranh giới."},
        {"source_id": "wands_01", "target_id": "pentacles_03", "type": "COMPLEMENTARY", "synthesis_vi": "Ý tưởng khởi phát ban đầu gặp được tinh thần rèn giũa tỉ mỉ để đi vào thực tế."},
        {"source_id": "cups_05", "target_id": "cups_06", "type": "TRANSITION", "synthesis_vi": "Bên cạnh cảm giác tiếc nuối điều đã qua vẫn còn những ký ức ấm áp và điểm tựa nâng đỡ hiện tại."},
        {"source_id": "swords_02", "target_id": "swords_06", "type": "TRANSITION", "synthesis_vi": "Trạng thái phân vân giằng co đang tìm đường rời khỏi vùng áp lực để hướng về sự bình ổn."},
        {"source_id": "swords_09", "target_id": "pentacles_09", "type": "CONTRASTING", "synthesis_vi": "Nỗi lo âu trong suy nghĩ đối lập với năng lực tự chủ và thành quả thực tế bạn đang có."},
        {"source_id": "wands_08", "target_id": "pentacles_07", "type": "TENSION", "synthesis_vi": "Mong muốn tiến nhanh gặp lời nhắc kiên nhẫn chờ thành quả chín muồi theo nhịp tự nhiên."},
        {"source_id": "cups_02", "target_id": "swords_03", "type": "TENSION", "synthesis_vi": "Mong muốn kết nối chân thành đi cùng một vết chạm cảm xúc cần được trò chuyện thẳng thắn."},
        {"source_id": "pentacles_08", "target_id": "pentacles_10", "type": "REINFORCING", "synthesis_vi": "Sự bền bỉ trong từng việc nhỏ mỗi ngày đang bồi đắp nền tảng ổn định dài lâu."},
        {"source_id": "wands_10", "target_id": "swords_04", "type": "RESOLUTION", "synthesis_vi": "Áp lực ôm đồm nhiều việc cùng lúc cần được giải tỏa bằng một quãng nghỉ có chủ đích."},
    ]

    for rel in curated_relationships:
        assert rel["source_id"] in valid_ids and rel["target_id"] in valid_ids

    (ASSETS_DIR / "card_relationships.json").write_text(
        json.dumps(
            {
                "schema_version": "1.0.0",
                "card_concepts": card_concepts,
                "relationships": curated_relationships,
            },
            ensure_ascii=False,
            indent=2,
        ),
        encoding="utf-8",
    )

    fragments = [
        {"id": "frag_beg_career_01", "concepts": ["BEGINNING", "EXPLORATION"], "focus": ["CAREER", "GENERAL"], "intent": ["CAREER_DIRECTION", "DECISION_MAKING"], "position": ["PRESENT", "ADVICE"], "tone": "WARM_ENCOURAGING", "text_vi": "Giai đoạn khởi đầu hiếm khi có sẵn mọi câu trả lời hoàn chỉnh; điều quan trọng lúc này là giữ sự tò mò tỉnh táo và thử nghiệm từng bước nhỏ vừa sức.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_unc_career_01", "concepts": ["UNCERTAINTY", "PATIENCE"], "focus": ["CAREER", "GENERAL"], "intent": ["DECISION_MAKING", "CAREER_DIRECTION"], "position": ["CHALLENGE", "PRESENT"], "tone": "CALM_GROUNDED", "text_vi": "Khi phản hồi từ bên ngoài chưa đến kịp kỳ vọng, cảm giác chênh vênh là phản ứng tự nhiên; khoảng lặng này cho phép bạn rà soát lại hướng tiếp cận thay vì tự phủ nhận năng lực.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_cla_decision_01", "concepts": ["CLARITY", "BOUNDARIES"], "focus": ["CAREER", "LOVE", "GENERAL"], "intent": ["DECISION_MAKING", "CONFLICT_RESOLUTION"], "position": ["ADVICE", "FUTURE"], "tone": "CLEAR_EDITORIAL", "text_vi": "Sự sáng tỏ đến từ việc tách bạch giữa dữ kiện thực tế và nỗi lo suy diễn, giúp bạn đặt ranh giới rõ ràng cho bước lựa chọn tiếp theo.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_con_love_01", "concepts": ["CONNECTION", "TRUST"], "focus": ["LOVE", "FAMILY"], "intent": ["RELATIONSHIP_CLARITY"], "position": ["PRESENT", "ADVICE"], "tone": "WARM_GENTLE", "text_vi": "Kết nối bền vững được nuôi dưỡng từ sự lắng nghe chân thành và tôn trọng nhịp độ riêng của cả hai phía, thay vì vội vàng đi tìm câu trả lời tuyệt đối.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_con_conflict_01", "concepts": ["CONFLICT", "BOUNDARIES"], "focus": ["LOVE", "FAMILY", "CAREER"], "intent": ["CONFLICT_RESOLUTION"], "position": ["CHALLENGE", "ADVICE"], "tone": "CALM_GROUNDED", "text_vi": "Những điểm cọ xát hiện tại phản ánh nhu cầu chưa được gọi tên rõ ràng; giữ tông giọng điềm tĩnh sẽ giúp cuộc đối thoại quay về trọng tâm giải quyết vấn đề.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_rec_support_01", "concepts": ["RECOVERY", "ACCEPTANCE"], "focus": ["PERSONAL_GROWTH", "LOVE", "GENERAL"], "intent": ["EMOTIONAL_SUPPORT"], "position": ["ADVICE", "PRESENT"], "tone": "GENTLE_SUPPORTIVE", "text_vi": "Năng lượng của trải bài ưu tiên sự hồi phục nhịp nhàng; bạn không cần phải giải quyết mọi nút thắt trong một ngày mà có quyền cho mình khoảng nghỉ.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_trn_growth_01", "concepts": ["TRANSFORMATION", "TRANSITION", "LETTING_GO"], "focus": ["PERSONAL_GROWTH", "CAREER", "GENERAL"], "intent": ["SELF_REFLECTION", "DECISION_MAKING"], "position": ["PAST", "PRESENT", "FUTURE"], "tone": "REFLECTIVE", "text_vi": "Bước chuyển tiếp hiện tại mời bạn nhìn nhận thẳng thắn điều gì đã hoàn thành vai trò của nó, để dành chỗ cho một cách làm mới phù hợp hơn.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_stb_earth_01", "concepts": ["STABILITY", "RESPONSIBILITY", "PATIENCE"], "focus": ["CAREER", "FAMILY", "GENERAL"], "intent": ["CAREER_DIRECTION", "TIMING_EXPLORATION"], "position": ["PRESENT", "FUTURE", "ADVICE"], "tone": "CALM_GROUNDED", "text_vi": "Nhịp tiến bền vững lúc này nằm ở những thói quen đều đặn và việc củng cố nền tảng kỹ năng từng chút một mỗi ngày.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_int_self_01", "concepts": ["INTROSPECTION", "SELF_DISCOVERY"], "focus": ["PERSONAL_GROWTH", "GENERAL"], "intent": ["SELF_REFLECTION", "TIMING_EXPLORATION"], "position": ["PAST", "PRESENT"], "tone": "REFLECTIVE", "text_vi": "Khoảng lặng hướng nội giúp bạn nghe rõ tiếng nói ưu tiên của bản thân bên dưới những kỳ vọng ồn ào từ xung quanh.", "version": "1.0.0", "review_status": "APPROVED"},
        {"id": "frag_bal_all_01", "concepts": ["BALANCE", "INDEPENDENCE"], "focus": ["GENERAL", "CAREER", "LOVE", "FAMILY", "PERSONAL_GROWTH"], "intent": ["SELF_REFLECTION", "DECISION_MAKING"], "position": ["ADVICE", "FUTURE"], "tone": "CLEAR_EDITORIAL", "text_vi": "Giữ sự cân bằng giữa chủ động hành động và lắng nghe giới hạn cá nhân sẽ giúp bạn duy trì sự vững vàng trước những biến động nhỏ.", "version": "1.0.0", "review_status": "APPROVED"},
    ]
    (ASSETS_DIR / "narrative_fragments_vi.json").write_text(
        json.dumps({"schema_version": "1.0.0", "fragments": fragments}, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    prompts = [
        {"id": "prm_beg_01", "concepts": ["BEGINNING", "EXPLORATION"], "focus": ["CAREER", "GENERAL"], "text_vi": "Nếu chỉ chọn một bước thử nghiệm nhỏ nhất trong tuần này, bạn muốn bắt đầu từ đâu?"},
        {"id": "prm_unc_01", "concepts": ["UNCERTAINTY", "CLARITY"], "focus": ["CAREER", "DECISION_MAKING", "GENERAL"], "text_vi": "Điều gì trong tình huống này là dữ kiện có thể kiểm chứng, và điều gì chỉ là nỗi lo tự suy đoán?"},
        {"id": "prm_con_01", "concepts": ["CONNECTION", "BOUNDARIES"], "focus": ["LOVE", "FAMILY"], "text_vi": "Bạn đang mong muốn điều gì được lắng nghe nhiều nhất trong mối quan hệ này?"},
        {"id": "prm_rec_01", "concepts": ["RECOVERY", "ACCEPTANCE"], "focus": ["PERSONAL_GROWTH", "GENERAL"], "text_vi": "Khoảng nghỉ nhỏ nào trong ngày hôm nay có thể giúp tâm trí bạn dịu xuống đôi chút?"},
        {"id": "prm_stb_01", "concepts": ["STABILITY", "PATIENCE"], "focus": ["CAREER", "FAMILY"], "text_vi": "Kỹ năng hoặc thói quen nền tảng nào bạn đã xây dựng được mà bản thân đang vô tình đánh giá thấp?"},
        {"id": "prm_trn_01", "concepts": ["TRANSFORMATION", "LETTING_GO"], "focus": ["PERSONAL_GROWTH", "CAREER", "LOVE"], "text_vi": "Kỳ vọng cũ nào đã đến lúc được đặt xuống nhẹ nhàng để bạn bước tiếp thanh thản hơn?"},
    ]
    (ASSETS_DIR / "reflection_prompts_vi.json").write_text(
        json.dumps({"schema_version": "1.0.0", "prompts": prompts}, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )

    actions = [
        {"id": "act_career_01", "concepts": ["BEGINNING", "CLARITY", "PATIENCE"], "focus": ["CAREER", "GENERAL"], "text_vi": "Hôm nay bạn có thể dành hai mươi phút rà soát lại một dự án hoặc hồ sơ cá nhân, chọn đúng một điểm có thể chỉnh sửa rõ ràng hơn rồi tạm nghỉ ngơi nhẹ nhàng."},
        {"id": "act_unc_01", "concepts": ["UNCERTAINTY", "INTROSPECTION"], "focus": ["CAREER", "PERSONAL_GROWTH", "GENERAL"], "text_vi": "Bạn có thể viết ra hai cột ngắn gồm những việc nằm trong tầm kiểm soát và những điều cần chờ phản hồi, rồi chọn thực hiện một việc nhỏ ở cột đầu tiên."},
        {"id": "act_love_01", "concepts": ["CONNECTION", "BOUNDARIES", "TRUST"], "focus": ["LOVE", "FAMILY"], "text_vi": "Khi trò chuyện với người ấy hôm nay, bạn có thể thử bắt đầu bằng việc chia sẻ cảm nhận của riêng mình một cách điềm tĩnh thay vì đoán ý hay vội kết luận."},
        {"id": "act_rec_01", "concepts": ["RECOVERY", "ACCEPTANCE", "BALANCE"], "focus": ["PERSONAL_GROWTH", "GENERAL"], "text_vi": "Hãy thử dành mười lăm phút buổi tối tách khỏi màn hình điện thoại, hít thở chậm và ghi lại một điều nhỏ khiến bạn cảm thấy dễ chịu trong ngày hôm nay."},
        {"id": "act_stb_01", "concepts": ["STABILITY", "RESPONSIBILITY"], "focus": ["CAREER", "FAMILY", "GENERAL"], "text_vi": "Bạn có thể sắp xếp lại lịch sinh hoạt hoặc bàn làm việc trong mười phút, ưu tiên hoàn thành trọn vẹn một đầu việc thiết thực trước khi chuyển sang kế hoạch mới."},
        {"id": "act_trn_01", "concepts": ["TRANSFORMATION", "LETTING_GO"], "focus": ["PERSONAL_GROWTH", "CAREER", "LOVE"], "text_vi": "Hãy dành vài phút yên tĩnh ghi xuống một thói quen hoặc nỗi bận tâm không còn phù hợp, rồi chọn một hoạt động nhẹ nhàng giúp bạn làm mới nhịp sống tuần này."},
    ]
    (ASSETS_DIR / "suggested_actions_vi.json").write_text(
        json.dumps({"schema_version": "1.0.0", "actions": actions}, ensure_ascii=False, indent=2),
        encoding="utf-8",
    )
    print("Generated card_relationships.json (78 cards), narrative_fragments_vi.json, reflection_prompts_vi.json, suggested_actions_vi.json")


if __name__ == "__main__":
    main()
