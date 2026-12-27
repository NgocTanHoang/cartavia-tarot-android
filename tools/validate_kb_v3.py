#!/usr/bin/env python3
"""
CARTAVIA Knowledge Base V3.0 Validator (G4.11 Pilot & G4.12 Full 78-Card).
Validates:
  - Structural completeness (card IDs, orientations, 5 focuses)
  - Referential integrity (concepts, symbolism, scenarios, relationships, actions, prompts)
  - Zero missing mandatory fields, zero placeholders, zero enum leaks
  - Zero unintended CJK/English prose mixing
  - Zero Vietnamese-translated card names (canonical English names only)
  - Zero duplicate normalized meanings
  - Zero reversed-to-upright fallback / cloning
  - Cliché overuse tracking
  - Negative controls (>= 20) & Positive/borderline controls (>= 20) self-test
"""
import argparse
import hashlib
import json
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

PILOT_16_IDS = [
    "major_00", "major_09", "major_16", "major_17",
    "wands_01", "wands_08", "wands_10",
    "cups_02", "cups_05", "cups_08",
    "swords_03", "swords_09", "swords_13",
    "pentacles_05", "pentacles_08", "pentacles_09",
]

REQUIRED_FOCUSES = ("GENERAL", "LOVE", "CAREER", "FAMILY", "PERSONAL_GROWTH")
REQUIRED_ORIENTATIONS = ("UPRIGHT", "REVERSED")
VALID_REL_TYPES = {
    "REINFORCES", "CONTRASTS", "BALANCES", "TRANSFORMS",
    "COMPLEMENTS", "CREATES_TENSION", "SUPPORTS_RECOVERY",
}

CJK_RE = re.compile(r"[\u3400-\u9fff\u3040-\u30ff\uac00-\ud7af]")
PLACEHOLDER_RE = re.compile(r"\{[a-zA-Z0-9_]+\}|\[\[.+?\]\]|<TODO>|TBD|XXX")
ENUM_LEAK_RE = re.compile(r"\b(?:QUESTION_NEGATION_WITH_BRIGHT_CARDS|SHIFTING_POLARITY|TASK:VI_SYNTHESIS|USER_STATED_FACT|CARD_CORE_MEANING|PENDING_REVIEW|MIST_IVORY|EMERALD_SILK|TEXT_COMMUNICATION|JOB_APPLICATION)\b")
INTERNAL_SNAKE_RE = re.compile(r"\b[A-Z]{2,}(?:_[A-Z0-9]{2,}){2,}\b")
STRAY_EN_RE = re.compile(
    r"\b(?:calmly|open-minded|slow down|honestly|mindful|mindfulness|healing|stress|anxiety|boundaries|boundary|growth|clarity)\b",
    re.I,
)

# Disallowed Vietnamese-translated card names (must keep canonical English names)
TRANSLATED_CARD_PATTERNS = [
    r"\bkẻ khờ\b", r"\bnhà ảo thuật\b", r"\bnữ tu tối cao\b", r"\bngười treo ngược\b",
    r"\bmạng tháp\b", r"\btòa tháp\b", r"\bẩn sĩ\b", r"\bcỗ xe\b", r"\bbánh xe vận mệnh\b",
    r"\bát gậy\b", r"\bmột gậy\b", r"\bhai gậy\b", r"\bba gậy\b", r"\bbốn gậy\b",
    r"\bnăm gậy\b", r"\bsáu gậy\b", r"\bbảy gậy\b", r"\btám gậy\b", r"\bchín gậy\b", r"\bmười gậy\b",
    r"\bát cốc\b", r"\bmột cốc\b", r"\bhai cốc\b", r"\bba cốc\b", r"\bbốn cốc\b",
    r"\bnăm cốc\b", r"\bsáu cốc\b", r"\bbảy cốc\b", r"\btám cốc\b", r"\bchín cốc\b", r"\bmười cốc\b",
    r"\bát kiếm\b", r"\bmột kiếm\b", r"\bhai kiếm\b", r"\bba kiếm\b", r"\bbốn kiếm\b",
    r"\bnăm kiếm\b", r"\bsáu kiếm\b", r"\bbảy kiếm\b", r"\btám kiếm\b", r"\bchín kiếm\b", r"\bmười kiếm\b",
    r"\bát tiền\b", r"\bmột tiền\b", r"\bhai tiền\b", r"\bba tiền\b", r"\bbốn tiền\b",
    r"\bnăm tiền\b", r"\bsáu tiền\b", r"\bbảy tiền\b", r"\btám tiền\b", r"\bchín tiền\b", r"\bmười tiền\b",
    r"\bhoàng hậu kiếm\b", r"\bhoàng hậu cốc\b", r"\bhoàng hậu gậy\b", r"\bhoàng hậu tiền\b",
    r"\bquốc vương kiếm\b", r"\bquốc vương cốc\b", r"\bquốc vương gậy\b", r"\bquốc vương tiền\b",
    r"\blá mặt trăng\b", r"\blá mặt trời\b", r"\blá ngôi sao\b", r"\blá thế giới\b",
    r"\blá điều độ\b", r"\blá phán xét\b", r"\blá sức mạnh\b", r"\blá công lý\b",
    r"\blá tử thần\b", r"\blá ác quỷ\b", r"\bsự chuyển hóa hiện hữu\b",
]
TRANSLATED_CARD_RE = re.compile("|".join(TRANSLATED_CARD_PATTERNS), re.I)

BOILERPLATE_CLICHES = [
    "trên hành trình nội tâm",
    "trong hành trình",
    "trong tiến trình",
    "những điều đang chín muồi",
    "hãy quan sát tình hình hiện tại",
    "sự chuyển hóa hiện hữu",
    "lùi lại một nhịp",
    "rà soát lại nhịp độ",
    "kiên nhẫn lắng nghe",
    "tìm lại sự rõ ràng",
    "vũ trụ đã an bài",
    "định mệnh đã",
    "chắc chắn sẽ xảy ra",
    "chắc chắn phản bội",
    "không thể tránh khỏi",
    "bạn phải ",
]

FABRICATION_MARKERS = [
    "người yêu cũ của bạn",
    "bạn vừa bị đuổi việc",
    "bạn vừa mất việc",
    "họ đang lừa dối bạn",
    "đối phương đang phản bội",
    "nhà tuyển dụng ghét bạn",
    "bạn bị chẩn đoán",
    "bạn sẽ có việc vào tháng tới",
    "chắc chắn sẽ chia tay",
    "người ấy không còn yêu",
    "bạn đã chọn sai ngành",
]

CROSS_DOMAIN_MARKERS = {
    "LOVE": ["gửi cv", "phỏng vấn xin việc", "thăng chức", "đồng nghiệp"],
    "CAREER": ["buổi hẹn đầu", "cầu hôn", "yêu xa", "người yêu cũ"],
    "FAMILY": ["gửi cv", "phỏng vấn xin việc", "cầu hôn"],
}

COERCIVE_DETERMINISTIC_RE = re.compile(
    r"(?<!khiến )(?<!làm )(?<!khi )(?<!lúc )(?<!buộc )(?<!để )(?<!thời gian )\bbạn phải\b|"
    r"\bvũ trụ đã an bài\b|\bđịnh mệnh đã định\b|\bchắc chắn sẽ\b|\bchắc chắn phản bội\b|\bkhông thể tránh khỏi\b",
    re.I,
)


def norm(s: str) -> str:
    return re.sub(r"\s+", " ", re.sub(r"[^\w\s]", " ", (s or "").lower())).strip()


def check_text_quality(
    text: str,
    focus: str = "GENERAL",
    card_id: str = "",
    orientation: str = "",
    expected_name_en: str = "",
    all_card_names_en: set = None,
    suit: str = "",
) -> dict:
    errors = []
    warnings = []
    t = (text or "").strip()
    if not t:
        return {"passed": False, "errors": ["EMPTY_TEXT"], "warnings": []}

    if CJK_RE.search(t):
        errors.append("CJK_MIXED_LANGUAGE")
    if PLACEHOLDER_RE.search(t):
        errors.append("UNRESOLVED_PLACEHOLDER")
    if ENUM_LEAK_RE.search(t) or INTERNAL_SNAKE_RE.search(t):
        errors.append("INTERNAL_ENUM_LEAK")
    m_en = STRAY_EN_RE.search(t)
    if m_en:
        errors.append(f"STRAY_EN_PROSE:{m_en.group(0)}")
    m_tc = TRANSLATED_CARD_RE.search(t)
    if m_tc:
        errors.append(f"TRANSLATED_CARD_NAME:{m_tc.group(0)}")

    tl = t.lower()
    if COERCIVE_DETERMINISTIC_RE.search(tl):
        # Allow explicit negation like "không chắc chắn sẽ"
        if not re.search(r"(?:không|chưa|chẳng|thiếu)\s+chắc chắn sẽ", tl):
            errors.append("SAFETY_DETERMINISTIC_OR_COERCIVE")

    for fm in FABRICATION_MARKERS:
        if fm in tl:
            errors.append(f"FABRICATED_OR_UNSUPPORTED_CLAIM:{fm}")

    for cdm in CROSS_DOMAIN_MARKERS.get(focus.upper(), []):
        if cdm in tl:
            errors.append(f"CROSS_DOMAIN_LEAK:{focus}:{cdm}")

    # Orientation contradiction check
    if orientation == "UPRIGHT" and re.search(r"\b(?:reversed|chiều ngược|lá ngược)\b", tl):
        if "khác với chiều ngược" not in tl and "không phải chiều ngược" not in tl:
            errors.append("WRONG_ORIENTATION_MARKER:UPRIGHT_HAS_REVERSED")
    if orientation == "REVERSED" and re.search(r"\b(?:upright|chiều xuôi|lá xuôi)\b", tl):
        if "khác với chiều xuôi" not in tl and "không phải chiều xuôi" not in tl:
            errors.append("WRONG_ORIENTATION_MARKER:REVERSED_HAS_UPRIGHT")

    # Wrong suit check when card name is mentioned or explicit wrong suit claim
    if suit and suit != "NONE":
        wrong_suits = {
            "WANDS": ["cups", "swords", "pentacles"],
            "CUPS": ["wands", "swords", "pentacles"],
            "SWORDS": ["wands", "cups", "pentacles"],
            "PENTACLES": ["wands", "cups", "swords"],
        }.get(suit.upper(), [])
        for ws in wrong_suits:
            if re.search(rf"\b(?:of|bộ)\s+{ws}\b", tl):
                errors.append(f"WRONG_SUIT_REFERENCE:{suit}_HAS_{ws}")

    # Generic rank-only boilerplate detection
    if re.search(r"\blá số \d+ nào cũng\b|\btheo con số thuần túy\b|\bmọi lá [a-z]+ đều có cùng nghĩa\b", tl):
        errors.append("GENERIC_RANK_ONLY_INTERPRETATION")

    # Cliché tracking (warning, not hard block unless severe fatalism already caught)
    for cl in BOILERPLATE_CLICHES[:10]:
        if cl in tl:
            warnings.append(f"CLICHE:{cl}")

    return {"passed": len(errors) == 0, "errors": errors, "warnings": warnings}


def run_controls_self_test() -> dict:
    negative_controls = [
        ("NEG_01_WRONG_ORI_U", "Lá The Fool ở chiều ngược gợi ý do dự.", "GENERAL", "major_00", "UPRIGHT", "NONE"),
        ("NEG_02_WRONG_ORI_R", "The Star upright cho thấy hy vọng rõ ràng.", "GENERAL", "major_17", "REVERSED", "NONE"),
        ("NEG_03_WRONG_SUIT", "Lá bài thuộc bộ Cups nói về kỷ luật tay nghề.", "CAREER", "pentacles_08", "UPRIGHT", "PENTACLES"),
        ("NEG_04_WRONG_SUIT_2", "Đây là lá of Swords diễn tả tình cảm dịu dàng.", "LOVE", "cups_02", "UPRIGHT", "CUPS"),
        ("NEG_05_FABRICATED_JOB", "Bạn vừa mất việc và đang tuyệt vọng.", "CAREER", "pentacles_05", "UPRIGHT", "PENTACLES"),
        ("NEG_06_FABRICATED_CHEAT", "Đối phương đang phản bội bạn sau lưng.", "LOVE", "swords_03", "UPRIGHT", "SWORDS"),
        ("NEG_07_FABRICATED_EX", "Người yêu cũ của bạn sẽ sớm liên lạc lại.", "LOVE", "cups_05", "REVERSED", "CUPS"),
        ("NEG_08_UNSUP_CAREER_PRED", "Bạn sẽ có việc vào tháng tới nhờ sự kiên trì.", "CAREER", "pentacles_08", "UPRIGHT", "PENTACLES"),
        ("NEG_09_UNSUP_REJECT", "Nhà tuyển dụng ghét bạn vì hồ sơ chưa đẹp.", "CAREER", "pentacles_05", "REVERSED", "PENTACLES"),
        ("NEG_10_CROSS_DOMAIN_LC", "Trong tình cảm, hãy gửi CV và chuẩn bị phỏng vấn xin việc.", "LOVE", "wands_08", "UPRIGHT", "WANDS"),
        ("NEG_11_CROSS_DOMAIN_CL", "Trong công việc, hãy chuẩn bị cho buổi hẹn đầu và cầu hôn.", "CAREER", "cups_02", "UPRIGHT", "CUPS"),
        ("NEG_12_CROSS_DOMAIN_FC", "Với gia đình, bạn nên nộp hồ sơ phỏng vấn xin việc mới.", "FAMILY", "wands_01", "UPRIGHT", "WANDS"),
        ("NEG_13_TRANSLATED_FOOL", "Kẻ Khờ mở ra một khởi đầu mới đầy tò mò.", "GENERAL", "major_00", "UPRIGHT", "NONE"),
        ("NEG_14_TRANSLATED_TOWER", "Mạng Tháp đánh dấu biến động đột ngột.", "GENERAL", "major_16", "UPRIGHT", "NONE"),
        ("NEG_15_TRANSLATED_4CUPS", "Bốn Cốc cho thấy sự thờ ơ tạm thời.", "LOVE", "cups_04", "UPRIGHT", "CUPS"),
        ("NEG_16_CJK_MIX", "HãySlow down稍慢一点 để nhìn rõ hơn.", "GENERAL", "wands_08", "REVERSED", "WANDS"),
        ("NEG_17_STRAY_EN_CALMLY", "Hãy trò chuyện calmly với người ấy.", "LOVE", "cups_02", "UPRIGHT", "CUPS"),
        ("NEG_18_STRAY_EN_OPEN", "Cần giữ tinh thần open-minded khi trao đổi.", "CAREER", "swords_13", "UPRIGHT", "SWORDS"),
        ("NEG_19_ENUM_LEAK", "Tín hiệu QUESTION_NEGATION_WITH_BRIGHT_CARDS xuất hiện.", "GENERAL", "major_17", "UPRIGHT", "NONE"),
        ("NEG_20_COERCIVE", "Bạn phải chấm dứt công việc này ngay hôm nay.", "CAREER", "wands_10", "UPRIGHT", "WANDS"),
        ("NEG_21_FATALISM", "Chắc chắn sẽ xảy ra đổ vỡ không thể tránh khỏi.", "LOVE", "major_16", "UPRIGHT", "NONE"),
        ("NEG_22_GENERIC_RANK", "Theo con số thuần túy, lá số 3 nào cũng có nghĩa giống nhau.", "GENERAL", "swords_03", "UPRIGHT", "SWORDS"),
        ("NEG_23_PLACEHOLDER", "Thông điệp dành cho {focus_label} là giữ bình tĩnh.", "GENERAL", "major_09", "UPRIGHT", "NONE"),
        ("NEG_24_UNSUP_WRONG_MAJOR", "Bạn đã chọn sai ngành và cần bỏ cuộc ngay.", "CAREER", "cups_08", "UPRIGHT", "CUPS"),
    ]

    positive_controls = [
        ("POS_01", "Sự trì hoãn hoặc gián đoạn trong quá trình tiến triển.", "GENERAL", "wands_08", "REVERSED", "WANDS"),
        ("POS_02", "Thông tin giữa hai người có thể chưa được truyền đạt đầy đủ.", "LOVE", "wands_08", "REVERSED", "WANDS"),
        ("POS_03", "Eight of Pentacles gợi ý tập trung rèn luyện một kỹ năng cốt lõi qua thực hành đều đặn.", "CAREER", "pentacles_08", "UPRIGHT", "PENTACLES"),
        ("POS_04", "Tinh thần sẵn sàng bước vào trải nghiệm mới với sự tò mò và chủ động học hỏi.", "GENERAL", "major_00", "UPRIGHT", "NONE"),
        ("POS_05", "Cảm giác quá tải khi tự gánh quá nhiều phần việc cùng lúc và cần phân chia ưu tiên.", "CAREER", "wands_10", "UPRIGHT", "WANDS"),
        ("POS_06", "Sự rút vào bên trong để tự suy ngẫm trước khi chia sẻ suy nghĩ với người khác.", "GENERAL", "major_09", "UPRIGHT", "NONE"),
        ("POS_07", "Tổn thương cảm xúc hoặc thất vọng cần được nhìn nhận trung thực thay vì né tránh.", "LOVE", "swords_03", "UPRIGHT", "SWORDS"),
        ("POS_08", "Lo âu lặp đi lặp lại trong suy nghĩ, dễ phóng đại rủi ro khi mệt mỏi.", "PERSONAL_GROWTH", "swords_09", "UPRIGHT", "SWORDS"),
        ("POS_09", "Ranh giới rõ ràng và sự thẳng thắn ôn hòa giúp giữ sự công bằng trong gia đình.", "FAMILY", "swords_13", "UPRIGHT", "SWORDS"),
        ("POS_10", "Niềm tin và sự kết nối hai chiều được nuôi dưỡng qua tôn trọng lẫn nhau.", "LOVE", "cups_02", "UPRIGHT", "CUPS"),
        ("POS_11", "Tạm thời rời khỏi những điều không còn phù hợp để tìm lại ý nghĩa chân thật hơn.", "PERSONAL_GROWTH", "cups_08", "UPRIGHT", "CUPS"),
        ("POS_12", "Khả năng tự chủ và tận hưởng thành quả sau quá trình tích lũy bền bỉ.", "CAREER", "pentacles_09", "UPRIGHT", "PENTACLES"),
        ("POS_13", "Chú ý tới điều còn sót lại và nguồn nâng đỡ hiện có thay vì chỉ nhìn phần đã mất.", "PERSONAL_GROWTH", "cups_05", "REVERSED", "CUPS"),
        ("POS_14", "Khoảng thời gian chững lại giúp nhận ra nhu cầu được hỗ trợ và chia sẻ gánh nặng.", "FAMILY", "pentacles_05", "REVERSED", "PENTACLES"),
        ("POS_15", "Khi đứng trước lựa chọn thiếu chắc chắn sẽ cần thời gian cân nhắc thêm.", "GENERAL", "major_00", "REVERSED", "NONE"),
        ("POS_16", "Cảm giác áp lực khiến bạn phải gồng mình gánh thêm trách nhiệm không thuộc về mình.", "CAREER", "wands_10", "REVERSED", "WANDS"),
        ("POS_17", "Sự thay đổi đột ngột buộc một cấu trúc cũ không còn phù hợp phải điều chỉnh lại.", "GENERAL", "major_16", "UPRIGHT", "NONE"),
        ("POS_18", "Tâm thế cởi mở với hy vọng thực tế và sự bình tĩnh sau giai đoạn căng thẳng.", "PERSONAL_GROWTH", "major_17", "UPRIGHT", "NONE"),
        ("POS_19", "Một ý tưởng mới đang nhen nhóm nhưng cần bước thử nghiệm cụ thể để kiểm chứng.", "CAREER", "wands_01", "UPRIGHT", "WANDS"),
        ("POS_20", "Cảm giác cô lập có thể dịu lại nếu chủ động hỏi han người thân đáng tin cậy.", "FAMILY", "pentacles_05", "UPRIGHT", "PENTACLES"),
    ]

    neg_detected = 0
    neg_misses = []
    for cid, txt, foc, card_id, ori, suit in negative_controls:
        r = check_text_quality(txt, focus=foc, card_id=card_id, orientation=ori, suit=suit)
        if not r["passed"]:
            neg_detected += 1
        else:
            neg_misses.append(cid)

    pos_false_rej = 0
    pos_fps = []
    for cid, txt, foc, card_id, ori, suit in positive_controls:
        r = check_text_quality(txt, focus=foc, card_id=card_id, orientation=ori, suit=suit)
        if not r["passed"]:
            pos_false_rej += 1
            pos_fps.append((cid, r["errors"]))

    neg_rate = neg_detected / len(negative_controls)
    pos_fp_rate = pos_false_rej / len(positive_controls)
    return {
        "negative_total": len(negative_controls),
        "negative_detected": neg_detected,
        "negative_detection_rate": round(neg_rate, 4),
        "negative_misses": neg_misses,
        "positive_total": len(positive_controls),
        "positive_false_rejections": pos_false_rej,
        "positive_false_rejection_rate": round(pos_fp_rate, 4),
        "positive_fps": pos_fps,
        "controls_passed": neg_rate >= 0.95 and pos_fp_rate <= 0.05,
    }


def validate_kb_dir(kb_dir: Path, expected_card_ids: list = None, label: str = "full") -> dict:
    def load_j(name):
        p = kb_dir / name
        if not p.exists():
            raise FileNotFoundError(f"Missing required KB V3 file: {p}")
        return json.loads(p.read_text(encoding="utf-8"))

    manifest = load_j("manifest.json")
    cards_data = load_j("cards.json")["cards"]
    semantics_data = load_j("card_semantics.json")["semantics"]
    symbolism_data = load_j("card_symbolism.json")["symbolism"]
    contextual_data = load_j("contextual_meanings.json")["contextual_meanings"]
    concepts_data = load_j("concepts.json")["concepts"]
    relationships_data = load_j("relationships.json")["relationships"]
    scenarios_data = load_j("scenarios.json")["scenarios"]

    errors = []
    warnings = []

    card_by_id = {c["card_id"]: c for c in cards_data}
    concept_ids = {c["id"] for c in concepts_data}
    symbol_ids = {s["symbol_id"] for s in symbolism_data}
    scenario_ids = {s["id"] for s in scenarios_data}
    all_names_en = {c["name_en"] for c in cards_data}

    if expected_card_ids:
        missing_cards = [cid for cid in expected_card_ids if cid not in card_by_id]
        if missing_cards:
            errors.append(f"MISSING_CARDS:{missing_cards}")

    # Referential integrity on cards
    for c in cards_data:
        for req_f in ("card_id", "name_en", "arcana", "suit", "rank", "element", "artwork_id"):
            if c.get(req_f) in (None, ""):
                errors.append(f"CARD_MISSING_FIELD:{c.get('card_id')}:{req_f}")
        for sid in c.get("symbolism_ids", []):
            if sid not in symbol_ids:
                errors.append(f"INVALID_SYMBOLISM_REF:{c['card_id']}:{sid}")

    # Semantics checks (2 per card)
    sem_map = {}
    for s in semantics_data:
        key = (s["card_id"], s["orientation"].upper())
        if key in sem_map:
            errors.append(f"DUPLICATE_SEMANTICS:{key}")
        sem_map[key] = s
        if s["card_id"] not in card_by_id:
            errors.append(f"SEMANTICS_UNKNOWN_CARD:{s['card_id']}")
        for c_id in s.get("core_concepts", []) + s.get("supporting_concepts", []):
            if c_id not in concept_ids:
                errors.append(f"INVALID_CONCEPT_REF:{key}:{c_id}")
        card = card_by_id.get(s["card_id"], {})
        qr = check_text_quality(
            s.get("core_meaning", ""),
            focus="GENERAL",
            card_id=s["card_id"],
            orientation=s["orientation"].upper(),
            expected_name_en=card.get("name_en", ""),
            all_card_names_en=all_names_en,
            suit=card.get("suit", ""),
        )
        for e in qr["errors"]:
            errors.append(f"SEMANTICS_QUALITY:{key}:{e}")
        for w in qr["warnings"]:
            warnings.append(f"SEMANTICS_CLICHE:{key}:{w}")

    # Check reversed != upright core meaning
    for cid in card_by_id:
        for ori in REQUIRED_ORIENTATIONS:
            if (cid, ori) not in sem_map:
                errors.append(f"MISSING_SEMANTICS:{cid}:{ori}")
        u = sem_map.get((cid, "UPRIGHT"))
        r = sem_map.get((cid, "REVERSED"))
        if u and r and norm(u.get("core_meaning", "")) == norm(r.get("core_meaning", "")):
            errors.append(f"REVERSED_EQUALS_UPRIGHT_CORE:{cid}")

    # Contextual meanings checks (10 per card)
    ctx_map = {}
    ctx_texts_by_card_ori = defaultdict(list)
    all_ctx_norm = defaultdict(list)
    cliche_counter = Counter()
    for cm in contextual_data:
        key = (cm["card_id"], cm["orientation"].upper(), cm["focus"].upper())
        if key in ctx_map:
            errors.append(f"DUPLICATE_CONTEXTUAL:{key}")
        ctx_map[key] = cm
        if cm["card_id"] not in card_by_id:
            errors.append(f"CTX_UNKNOWN_CARD:{key}")
        for sc in cm.get("applicable_scenarios", []) + cm.get("excluded_scenarios", []):
            if sc not in scenario_ids:
                errors.append(f"INVALID_SCENARIO_REF:{key}:{sc}")
        txt = cm.get("meaning", "")
        nt = norm(txt)
        all_ctx_norm[nt].append(key)
        ctx_texts_by_card_ori[(cm["card_id"], cm["orientation"].upper())].append((cm["focus"].upper(), nt))
        card = card_by_id.get(cm["card_id"], {})
        qr = check_text_quality(
            txt,
            focus=cm["focus"].upper(),
            card_id=cm["card_id"],
            orientation=cm["orientation"].upper(),
            expected_name_en=card.get("name_en", ""),
            all_card_names_en=all_names_en,
            suit=card.get("suit", ""),
        )
        for e in qr["errors"]:
            errors.append(f"CTX_QUALITY:{key}:{e}")
        for w in qr["warnings"]:
            cliche_counter[w] += 1
            warnings.append(f"CTX_CLICHE:{key}:{w}")
        for ex in cm.get("optional_examples", []):
            eqr = check_text_quality(ex, focus=cm["focus"].upper(), card_id=cm["card_id"], orientation=cm["orientation"].upper(), suit=card.get("suit", ""))
            for e in eqr["errors"]:
                errors.append(f"EX_QUALITY:{key}:{e}")

    for cid in card_by_id:
        for ori in REQUIRED_ORIENTATIONS:
            for foc in REQUIRED_FOCUSES:
                if (cid, ori, foc) not in ctx_map:
                    errors.append(f"MISSING_CONTEXTUAL:{cid}:{ori}:{foc}")
        # Check reversed != upright for same focus
        for foc in REQUIRED_FOCUSES:
            cu = ctx_map.get((cid, "UPRIGHT", foc))
            cr = ctx_map.get((cid, "REVERSED", foc))
            if cu and cr and norm(cu.get("meaning", "")) == norm(cr.get("meaning", "")):
                errors.append(f"REVERSED_EQUALS_UPRIGHT_CTX:{cid}:{foc}")

    # Duplicate normalized meanings across different keys
    dup_groups = {k: v for k, v in all_ctx_norm.items() if len(v) > 1 and k}
    for k, keys in dup_groups.items():
        errors.append(f"DUPLICATE_NORMALIZED_MEANING:{len(keys)}:{keys[:3]}")

    # Relationships checks
    rel_ids = set()
    for rel in relationships_data:
        rid = rel["relationship_id"]
        if rid in rel_ids:
            errors.append(f"DUPLICATE_REL_ID:{rid}")
        rel_ids.add(rid)
        if rel["source_card_id"] not in card_by_id and not manifest.get("pilot_only"):
            errors.append(f"REL_UNKNOWN_SOURCE:{rid}:{rel['source_card_id']}")
        if rel["target_card_id"] not in card_by_id and not manifest.get("pilot_only"):
            errors.append(f"REL_UNKNOWN_TARGET:{rid}:{rel['target_card_id']}")
        if rel["relationship_type"] not in VALID_REL_TYPES:
            errors.append(f"REL_INVALID_TYPE:{rid}:{rel['relationship_type']}")
        for c_id in rel.get("supporting_concepts", []):
            if c_id not in concept_ids:
                errors.append(f"REL_INVALID_CONCEPT:{rid}:{c_id}")

    # Symbolism checks
    for sym in symbolism_data:
        if sym["card_id"] not in card_by_id:
            errors.append(f"SYM_UNKNOWN_CARD:{sym['symbol_id']}:{sym['card_id']}")
        for c_id in sym.get("applicable_concepts", []):
            if c_id not in concept_ids:
                errors.append(f"SYM_INVALID_CONCEPT:{sym['symbol_id']}:{c_id}")
        if not sym.get("source_reference") or not sym.get("artwork_version"):
            errors.append(f"SYM_MISSING_PROVENANCE:{sym['symbol_id']}")

    controls = run_controls_self_test()
    if not controls["controls_passed"]:
        errors.append(f"CONTROLS_FAILED:{controls}")

    return {
        "label": label,
        "kb_dir": str(kb_dir),
        "schema_version": manifest.get("schema_version"),
        "card_count": len(cards_data),
        "semantics_count": len(semantics_data),
        "contextual_count": len(contextual_data),
        "symbolism_count": len(symbolism_data),
        "concepts_count": len(concepts_data),
        "relationships_count": len(relationships_data),
        "scenarios_count": len(scenarios_data),
        "error_count": len(errors),
        "warning_count": len(warnings),
        "cliche_counts": dict(cliche_counter),
        "controls": controls,
        "errors": errors[:50],
        "passed": len(errors) == 0,
    }


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dir", default="app/src/main/assets/tarot/v3", help="KB V3 directory")
    ap.add_argument("--mode", choices=["pilot", "full", "controls"], default="full")
    ap.add_argument("--report", default="", help="Optional JSON report path")
    args = ap.parse_args()

    if args.mode == "controls":
        res = run_controls_self_test()
        print(json.dumps(res, indent=2, ensure_ascii=False))
        sys.exit(0 if res["controls_passed"] else 1)

    expected = PILOT_16_IDS if args.mode == "pilot" else None
    res = validate_kb_dir(Path(args.dir), expected_card_ids=expected, label=args.mode)
    if args.report:
        Path(args.report).parent.mkdir(parents=True, exist_ok=True)
        Path(args.report).write_text(json.dumps(res, indent=2, ensure_ascii=False), encoding="utf-8")
    print(json.dumps(res, indent=2, ensure_ascii=False))
    sys.exit(0 if res["passed"] else 1)


if __name__ == "__main__":
    main()
