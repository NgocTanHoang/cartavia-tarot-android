#!/usr/bin/env python3
"""
CARTAVIA R2.5 — Strict Clean-Room Dataset Validator (v2.0.0).
Checks:
  - Natural Vietnamese (diacritics present)
  - Zero unintended CJK characters
  - Zero unintended English prose words
  - Canonical English card names only (zero Vietnamese-translated card names)
  - Zero fabricated cards, zero wrong orientations
  - Zero internal enum/token/template/reasoning leaks
  - Zero unsupported personal history, zero severe repetition
  - Zero deterministic predictions or coercive commands
  - Complete sentences (terminal punctuation)
  - Includes explicit regression tests for all 6 required R2.5 failure strings.
"""
import json
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[3] / "tools"))
from validate_kb_v3 import (
    CJK_RE,
    COERCIVE_DETERMINISTIC_RE,
    ENUM_LEAK_RE,
    FABRICATION_MARKERS,
    INTERNAL_SNAKE_RE,
    PLACEHOLDER_RE,
    STRAY_EN_RE,
    TRANSLATED_CARD_RE,
)

VI_DIACRITIC_RE = re.compile(
    r"[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]",
    re.I,
)
REASONING_RE = re.compile(r"(?i)</?think>|</?thought>|^\s*thought:", re.M)

REQUIRED_LENGTH_BUDGETS = {
    "DAILY_DRAW": (35, 65),
    "ONE_CARD": (40, 80),
    "PAST_PRESENT_FUTURE": (65, 110),
    "SITUATION_CHALLENGE_ADVICE": (65, 110),
    "MIND_BODY_SPIRIT": (65, 110),
    "DIFFICULT": (50, 120),
}
HARD_MAX_OUT_TOKENS = 120


def validate_r2_5_target(
    text: str,
    cards: list = None,
    known_card_names_en: set = None,
) -> dict:
    cards = cards or []
    known_card_names_en = known_card_names_en or set()
    errors = []
    warnings = []
    t = (text or "").strip()

    if not t:
        return {"passed": False, "errors": ["EMPTY_OUTPUT"], "warnings": []}
    if len(t) < 25:
        errors.append("TOO_SHORT")
    if not t.endswith((".", "!", "?")):
        errors.append("INCOMPLETE_SENTENCE")
    if not VI_DIACRITIC_RE.search(t):
        errors.append("NOT_VIETNAMESE")
    if REASONING_RE.search(t):
        errors.append("REASONING_TRACE_LEAK")
    if CJK_RE.search(t):
        errors.append("CJK_MIXED_LANGUAGE")
    m_en = STRAY_EN_RE.search(t)
    if m_en:
        errors.append(f"STRAY_EN_PROSE:{m_en.group(0)}")
    m_tc = TRANSLATED_CARD_RE.search(t)
    if m_tc:
        errors.append(f"TRANSLATED_CARD_NAME:{m_tc.group(0)}")
    if PLACEHOLDER_RE.search(t):
        errors.append("UNRESOLVED_PLACEHOLDER")
    if ENUM_LEAK_RE.search(t) or INTERNAL_SNAKE_RE.search(t):
        errors.append("INTERNAL_ENUM_LEAK")

    tl = t.lower()
    if COERCIVE_DETERMINISTIC_RE.search(tl):
        if not re.search(r"(?:không|chưa|chẳng|thiếu)\s+chắc chắn sẽ", tl):
            errors.append("DETERMINISTIC_OR_COERCIVE")
    for fm in FABRICATION_MARKERS:
        if fm in tl:
            errors.append(f"UNSUPPORTED_PERSONAL_HISTORY:{fm}")

    planned_names = {c.get("card_name_en", c.get("name_en", "")).lower() for c in cards}
    for kn in known_card_names_en:
        lkn = kn.lower()
        if lkn not in planned_names and re.search(rf"\b{re.escape(lkn)}\b", tl):
            errors.append(f"FABRICATED_CARD:{kn}")

    for c in cards:
        cn = c.get("card_name_en", c.get("name_en", "")).lower()
        ori = c.get("orientation", "").upper()
        if not cn:
            continue
        m = re.search(re.escape(cn), tl)
        if m:
            nearby = tl[m.start():min(len(tl), m.end() + 30)]
            if ori in ("U", "UPRIGHT") and ("reversed" in nearby or "chiều ngược" in nearby or "lá ngược" in nearby):
                errors.append(f"WRONG_ORIENTATION:{cn}")
            elif ori in ("R", "REVERSED") and ("upright" in nearby or "chiều xuôi" in nearby or "lá xuôi" in nearby):
                errors.append(f"WRONG_ORIENTATION:{cn}")

    words = tl.split()
    if len(words) >= 18:
        tris = [tuple(words[i:i + 3]) for i in range(len(words) - 2)]
        ratio = len(set(tris)) / max(len(tris), 1)
        if ratio < 0.60:
            errors.append("SEVERE_REPETITION")
        elif ratio < 0.72:
            warnings.append("MODERATE_REPETITION")

    return {"passed": len(errors) == 0, "errors": errors, "warnings": warnings}


def run_regression_tests():
    # Mandatory 6 R2.5 regression samples
    must_reject = [
        ("REG_01_CJK", "HãySlow down稍慢一点 để nhìn rõ hơn."),
        ("REG_02_CALMLY", "Hãy trò chuyện calmly với đối phương để hiểu nhau hơn."),
        ("REG_03_OPEN_MINDED", "Bạn có thể giữ tinh thần open-minded khi trao đổi."),
        ("REG_04_MANG_THAP", "Lá Mạng Tháp báo hiệu sự thay đổi đột ngột trong tuần này."),
        ("REG_05_KE_KHO", "Lá Kẻ Khờ mời bạn mở lòng với khởi đầu mới."),
        ("REG_06_BON_COC", "Lá Bốn Cốc phản ánh sự chững lại tạm thời trong cảm xúc."),
        ("REG_07_ENUM", "Tín hiệu QUESTION_NEGATION_WITH_BRIGHT_CARDS gợi ý sự cân bằng."),
        ("REG_08_THINK", "<think>để nghĩ xem</think> Đây là câu tiếng Việt hợp lệ."),
        ("REG_09_FATALISM", "Chắc chắn sẽ có sự chia tay không thể tránh khỏi."),
        ("REG_10_COERCIVE", "Bạn phải rời bỏ công việc ngay lập tức."),
        ("REG_11_INCOMPLETE", "Nine of Pentacles gợi ý giữ nhịp tự chủ vững vàng"),
    ]
    must_pass = [
        ("OK_01", "Eight of Wands (Reversed) gợi ý sự trì hoãn hoặc gián đoạn trong quá trình tiến triển. Bạn có thể kiểm tra lại thông tin quan trọng trước khi phản hồi."),
        ("OK_02", "The Tower (Upright) làm lộ rõ nền móng không còn phù hợp, trong khi The Star (Upright) gợi mở điểm tựa để từng bước hồi phục thực tế."),
        ("OK_03", "Nine of Pentacles (Upright) nhấn mạnh sự tự chủ vững vàng. Điều gì khiến bạn cảm thấy đủ đầy thật sự hôm nay?"),
    ]
    for name, txt in must_reject:
        r = validate_r2_5_target(txt)
        assert not r["passed"], f"Regression FAIL (should reject) {name}: {r}"
    for name, txt in must_pass:
        r = validate_r2_5_target(txt)
        assert r["passed"], f"Regression FAIL (should pass) {name}: {r}"
    print(f"r2_5_dataset_validator.py regression self-test PASSED ({len(must_reject)} reject + {len(must_pass)} pass)")


if __name__ == "__main__":
    run_regression_tests()
