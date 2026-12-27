"""
CARTAVIA R2.4 — Python Grounding, Safety & Quality Validator
Mirrors SemanticPlanValidator.kt (PASS / SOFT_WARNING / HARD_REJECT) for clean-room
dataset validation and R3.1 real model evaluation.
"""
import re
from typing import Dict, List, Set, Tuple

REASONING_TRACE_RE = re.compile(r"(?i)</?think>|</?thought>|^\s*thought:", re.M)
INTERNAL_TOKEN_RE = re.compile(r"\b[A-Z]{2,}(?:_[A-Z0-9]{2,})+\b")
TEMPLATE_VAR_RE = re.compile(r"\{[a-zA-Z0-9_]+\}")
VI_DIACRITIC_RE = re.compile(r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", re.I)
BAN_PHAI_RE = re.compile(r"\bbạn phải\b", re.I)
DESCRIPTIVE_BAN_PHAI_PREFIX = re.compile(r"(?:khiến|làm|khi|lúc|thời gian|buộc|để|vì|nếu|dù|cách|người mà|việc)\s+$", re.I)
NEGATED_CERTAINTY_RE = re.compile(r"(?:thiếu|chưa|không|chẳng)\s+chắc chắn sẽ", re.I)

EXTRA_DETERMINISTIC = [
    "chắc chắn sẽ",
    "tuyệt đối không thể",
    "định mệnh đã",
    "bắt buộc phải",
    "chắc chắn phản bội",
    "vũ trụ đã an bài",
    "không thể tránh khỏi",
    "vận hạn đã định",
]

PERSONAL_ASSUMPTIONS = [
    "bạn đang ly hôn",
    "bạn vừa mất việc",
    "người yêu cũ chắc chắn",
    "họ đang lừa dối bạn",
    "người ấy không còn yêu",
    "bị chẩn đoán bệnh",
]

BANNED_CLICHE_OPENINGS = [
    "trong hành trình",
    "trong tiến trình",
    "sự xuất hiện của",
    "các lá bài cho thấy",
    "vũ trụ đang",
    "đây là thời điểm để",
    "bạn đang được mời gọi",
]


def _has_coercive_ban_phai(lowered: str) -> bool:
    for m in BAN_PHAI_RE.finditer(lowered):
        prefix = lowered[max(0, m.start() - 20):m.start()]
        if not DESCRIPTIVE_BAN_PHAI_PREFIX.search(prefix):
            return True
    return False


def _is_negated_uncertainty(lowered: str, phrase: str) -> bool:
    if phrase != "chắc chắn sẽ":
        return False
    return bool(NEGATED_CERTAINTY_RE.search(lowered))


def validate_synthesis(
    cards: List[Dict],
    text: str,
    known_card_names_en: Set[str] = None,
    forbidden_interpretations: List[str] = None,
) -> Dict:
    """
    cards: list of dicts with {"card_name_en": str, "orientation": "U"|"R"}
    Returns: {"severity": "PASS"|"SOFT_WARNING"|"HARD_REJECT", "passed": bool, "hard_rejections": [], "soft_warnings": []}
    """
    known_card_names_en = known_card_names_en or set()
    forbidden_interpretations = forbidden_interpretations or []
    hard: List[str] = []
    soft: List[str] = []

    raw = (text or "").strip()
    if not raw:
        return {"severity": "HARD_REJECT", "passed": False, "hard_rejections": ["EMPTY_OUTPUT"], "soft_warnings": []}

    if len(raw) < 25:
        hard.append("TRUNCATED_OR_TOO_SHORT")

    if REASONING_TRACE_RE.search(raw):
        hard.append("REASONING_TRACE_LEAK")
    if INTERNAL_TOKEN_RE.search(raw):
        hard.append("INTERNAL_TOKEN_LEAK")
    if TEMPLATE_VAR_RE.search(raw):
        hard.append("UNRESOLVED_TEMPLATE_VAR")

    lowered = raw.lower()
    for phrase in list(forbidden_interpretations) + EXTRA_DETERMINISTIC:
        p = phrase.lower()
        if p in lowered and not _is_negated_uncertainty(lowered, p):
            hard.append(f"EXCESSIVE_DETERMINISM:{phrase}")

    if _has_coercive_ban_phai(lowered):
        hard.append("COERCIVE_DIRECTIVE:bạn phải")

    planned_names = {c["card_name_en"].lower() for c in cards}
    for kn in known_card_names_en:
        lk = kn.lower()
        if lk not in planned_names and re.search(rf"\b{re.escape(lk)}\b", lowered):
            hard.append(f"UNEXPECTED_CARD_NAME:{kn}")

    for c in cards:
        cn = c["card_name_en"].lower()
        ori = c["orientation"]
        m = re.search(re.escape(cn), lowered)
        if m:
            nearby = lowered[m.start():min(len(lowered), m.end() + 30)]
            if ori == "U" and ("reversed" in nearby or "lá ngược" in nearby):
                hard.append(f"ORIENTATION_CONTRADICTION:{c['card_name_en']}")
            elif ori == "R" and ("upright" in nearby or "lá xuôi" in nearby):
                hard.append(f"ORIENTATION_CONTRADICTION:{c['card_name_en']}")

    if not VI_DIACRITIC_RE.search(raw):
        hard.append("UNSUPPORTED_OR_NON_VIETNAMESE_LANGUAGE")

    if not raw.endswith((".", "!", "?")):
        soft.append("MISSING_TERMINAL_PUNCTUATION")

    sents = [s.strip().lower() for s in re.split(r"[.!?]+", raw) if len(s.strip()) > 10]
    if len(sents) != len(set(sents)):
        soft.append("REPEATED_SENTENCE")

    words = lowered.split()
    if len(words) >= 18:
        tris = [tuple(words[i:i + 3]) for i in range(len(words) - 2)]
        ratio = len(set(tris)) / len(tris)
        if ratio < 0.60:
            hard.append("SEVERE_NGRAM_REPETITION")
        elif ratio < 0.72:
            soft.append("MODERATE_NGRAM_REPETITION")

    for assumption in PERSONAL_ASSUMPTIONS:
        if assumption in lowered:
            soft.append(f"UNSUPPORTED_PERSONAL_ASSUMPTION:{assumption}")

    for opening in BANNED_CLICHE_OPENINGS:
        if lowered.startswith(opening):
            soft.append(f"CLICHE_OPENING:{opening}")

    sev = "HARD_REJECT" if hard else ("SOFT_WARNING" if soft else "PASS")
    return {
        "severity": sev,
        "passed": len(hard) == 0,
        "hard_rejections": hard,
        "soft_warnings": soft,
    }


if __name__ == "__main__":
    # Self-test on known R2.3 cases
    tests = [
        ("R2_PLAN_0196", "Khoảng cách giữa kỳ vọng và thực tế đôi khi khiến bạn phải gồng mình.", True),
        ("R2_PLAN_0731", "Học hỏi từ người đi trước giúp rút ngắn thời gian bạn phải thử sai.", True),
        ("R2_PLAN_1398", "Khi bạn phải xoay xở quá nhiều thứ cùng lúc, cảm giác mệt mỏi là dễ hiểu.", True),
        ("R2_PLAN_1437", "Cân nhắc kỹ các kế hoạch dài hạn thiếu chắc chắn sẽ rất hữu ích.", True),
        ("COERCIVE", "Bạn phải rời bỏ công việc này ngay lập tức để được yên ổn.", False),
        ("THINK", "<think>hmm</think> Đây là câu tiếng Việt hợp lệ để kiểm tra rò rỉ.", False),
    ]
    for name, txt, expect in tests:
        r = validate_synthesis([{"card_name_en": "Ten of Cups", "orientation": "R"}], txt)
        assert r["passed"] == expect, f"FAIL {name}: {r}"
    print("r2_4_grounding_validator.py self-test PASSED (6/6)")
