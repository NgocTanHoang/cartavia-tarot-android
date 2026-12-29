"""
Scans all 800 rows of r3_3_merged_800.jsonl for the exact defect classes
caught by independent AI editorial review (meta-instruction leaks, corrupted
truncated prefixes, non-Vietnamese scripts, English/tag leaks, too-short 3-card
outputs). Saves flagged sample_ids to work/r3_3_repair_list.jsonl.
"""
from __future__ import annotations

import collections
import json
import pathlib
import re

MERGED = pathlib.Path("research/cartavia-slm/work/r3_3_kaggle_raw/r3_3_merged_800.jsonl")
REPAIR_OUT = pathlib.Path("research/cartavia-slm/work/r3_3_repair_list.jsonl")
PLANS = pathlib.Path("research/cartavia-slm/work/r3_3_plans_800.jsonl")

META_RE = re.compile(
    r"(mục tiêu:|đề xuất:|hãy tập trung|hãy tạo một đoạn|giữ các yếu tố sau|"
    r"sử dụng ngữ cảnh|thông tin từ kế hoạch|viết tiếp theo:|ngoài ra, nên nhấn mạnh|"
    r"điều chỉnh tông giọng|sử dụng \"với\"|cột s,\s*c|mặt trái của thẻ|h/gpl:|"
    r"tạo độ tương phản|từ kế hoạch\.|kế hoạch này|ghi chú:|lưu ý rằng bạn cần|"
    r"^\s*[:\)\.,;\-\]])",
    re.I,
)
SCRIPT_RE = re.compile(r"[\u0e00-\u0e7f\u4e00-\u9fff\u3040-\u30ff\uac00-\ud7af\u0400-\u04ff\u0600-\u06ff]")
# Common English / raw tag words that must never appear in pure Vietnamese targets
EN_LEAK_RE = re.compile(
    r"\b(reversed|upright|calmly|calm|rekindle|extern|reassess|uncertain|stress|"
    r"reading|card|cards|json|output|summary|future|present|past|meaning|guidance|"
    r"balance|focus|energy|growth|healing|clarity|release|boundary|boundaries|"
    r"however|because|therefore|although|while|through|between|within|without|"
    r"should|would|could|might|will|your|this|that|with|from|into|about|"
    r"mind|body|soul|spirit|work|love|family|hope|fear|pain|loss|step|path|plan)\b",
    re.I,
)
# Also catch any pure-ASCII words >= 5 chars not in a safe Vietnamese unaccented list
ASCII_WORD_RE = re.compile(r"\b[a-zA-Z]{4,}\b")
SAFE_VI_ASCII = {
    "trong", "nhung", "nguoi", "duong", "thang", "thanh", "truoc", "nhanh", "khong",
    "hoang", "chinh", "trinh", "luong", "huong", "thuong", "phuong", "vuong", "xuyen",
    "chuyen", "quyen", "thien", "giang", "khoang", "mang", "cang", "bang", "rang", "sang",
    "trung", "chung", "khung", "ngang", "quang", "trang", "phung", "cung", "dung", "hung", "rung",
    "lung", "mung", "sung", "tung", "vung", "xung", "ngay", "nhay", "quay", "thay", "chay",
    "giau", "nhau", "khau", "trau", "tranh", "quanh", "danh", "hanh", "lanh", "manh",
    "ranh", "sanh", "tanh", "xanh", "canh", "ganh", "nanh", "vanh", "nhom", "trong",
    "choi", "thoi", "phoi", "ngoi", "duoi", "cuoi", "tuoi", "buoi", "muoi", "nuoi",
    "kieu", "hieu", "tieu", "dieu", "nhieu", "thieu", "chieu", "ngau", "nham", "cham",
    "pham", "tham", "xam", "tram", "khai", "thai", "nhai", "phai", "trai", "chua",
    "muon", "buon", "luon", "cuon", "suon", "tuon", "khao", "giao", "nhao", "thao",
    "trao", "chao", "nghe", "nghi", "khang", "nang", "phang", "dang", "hang", "lang",
    "tang", "vang", "xang", "ninh", "dinh", "hinh", "kinh", "linh", "minh", "rinh",
    "sinh", "tinh", "vinh", "xinh", "binh", "cung", "chuc", "nhuc", "phuc", "thuc",
    "truc", "khuc", "nguc", "tung", "chung", "giam", "kiem", "niem", "tiem", "diem",
    "khiem", "nghiem", "chiem", "thiem", "ngan", "nhan", "phan", "than", "tran", "quan",
    "xuan", "tuan", "luan", "chuan", "nhuan", "thuan", "khuan", "duan", "ngon", "chon",
    "nhon", "phon", "thon", "tron", "guong", "cuong", "duong", "muong", "nuong", "suong",
    "tuong", "xuong", "chuong", "khuong", "nhuong", "nha", "cha", "kha", "pha", "tha",
    "tra", "qua", "xay", "bay", "cay", "day", "gay", "hay", "may", "nay", "tay", "vay",
    "cho", "nho", "pho", "tho", "tro", "kho", "ngay", "nghe", "nghi", "nghia", "nghiem",
    "chao", "dao", "gao", "hao", "lao", "mao", "nao", "sao", "tao", "vao", "xao",
    "ban", "can", "dan", "gan", "han", "lan", "man", "nan", "san", "tan", "van", "xan",
    "bau", "cau", "dau", "gau", "hau", "lau", "mau", "nau", "sau", "tau", "xau",
    "bao", "cao", "chao", "dao", "gao", "hao", "lao", "mao", "nao", "sao", "tao",
    "anh", "em", "con", "ong", "cha", "ban", "minh", "nha", "qua", "lai", "sau",
    "den", "khi", "cho", "nhu", "hay", "tuy", "xem", "nen", "can", "lam", "vui",
    "dau", "thu", "gia", "tri", "noi", "tam", "hai", "hoa", "nhe", "hon", "hien",
    "tai", "moi", "cuoi", "cung", "trai", "phai", "len", "xuong", "ra", "vao", "theo",
    "sau", "nay", "gio", "nghi", "ngoi", "chut", "chua", "that", "su", "them", "bot",
    "xem", "xet", "giam", "tang", "giu", "vung", "nhin", "nhan", "biet", "hieu", "mang",
    "theo", "chia", "se", "lang", "nghe", "dung", "cam", "xuc", "dong", "luc", "buoc",
    "tiep", "ngan", "dai", "lon", "nho", "cao", "thap", "sau", "rong", "hep", "som",
    "muon", "nhanh", "cham", "khac", "giong", "cang", "thang", "lo", "lang", "an", "toan",
    "on", "dinh", "binh", "yen", "tu", "tin", "chan", "thanh", "ro", "rang", "manh", "me",
    "tuoi", "sang", "toi", "sang", "dem", "ngay", "tuan", "thang", "nam", "mua", "gio",
    "nang", "mua", "nuoc", "lua", "dat", "khi", "troi", "cay", "hoa", "la", "trai", "qua",
    "tin", "tuc", "thong", "tin", "hanh", "dong", "suy", "nghi", "quyet", "dinh", "lua",
    "chon", "co", "hoi", "thach", "thuc", "ap", "luc", "giai", "doan", "thoi", "diem",
    "cong", "viec", "tinh", "cam", "gia", "dinh", "ban", "be", "dong", "nghiep", "sep",
    "khach", "hang", "du", "an", "ke", "hoach", "muc", "tieu", "ket", "qua", "tien", "bo",
    "kinh", "nghiem", "bai", "hoc", "gia", "tri", "ranh", "gioi", "nhiem", "vu", "vai",
    "tro", "moi", "truong", "quan", "he", "ket", "noi", "giao", "tiep", "chia", "se",
    "cau", "hoi", "cau", "tra", "loi", "goc", "nhin", "khia", "canh", "chu", "dong",
    "kien", "nhan", "linh", "hoat", "can", "bang", "on", "hoa", "diem", "tinh", "chu",
    "tam", "tap", "trung", "don", "gian", "cu", "the", "thuc", "te", "ro", "rang", "minh",
    "bach", "thanh", "that", "tu", "nhien", "ben", "vung", "lau", "dai", "ngan", "han",
    "thay", "doi", "phat", "trien", "mo", "ra", "khep", "lai", "giu", "lai", "buong", "bo",
    "nghi", "ngoi", "phuc", "hoi", "chua", "lanh", "cham", "soc", "nuoi", "duong", "xay",
    "dung", "tao", "nen", "duy", "tri", "dieu", "chinh", "ra", "soat", "kiem", "tra",
    "so", "sanh", "danh", "gia", "chap", "nhan", "ton", "trong", "tran", "trong", "ghi",
    "nhan", "cam", "on", "xin", "loi", "tha", "thu", "lang", "nghe", "thau", "hieu",
    "giup", "do", "ho", "tro", "dong", "hanh", "khuyen", "khich", "nhac", "nho", "luu",
    "quan", "trong", "can", "thiet", "phu", "hop", "vua", "suc", "tich", "cuc", "tieu",
    "sau", "sac", "nhe", "nhang", "em", "ai", "am", "ap", "vung", "chac", "kho", "khan",
    "met", "moi", "lo", "au", "cang", "thang", "do", "du", "phan", "van", "boi", "roi",
    "gian", "du", "buon", "ba", "co", "don", "lac", "long", "nghi", "ngo", "so", "hai",
    "hi", "vong", "lac", "quan", "hai", "long", "tu", "hao", "biet", "on", "thu", "gian",
    "thoai", "mai", "an", "tam", "vui", "ve", "hanh", "phuc", "ngu", "an", "uong", "di",
    "lai", "noi", "chuyen", "viet", "doc", "hoc", "lam", "choi", "song", "yeu", "thuong",
    "nho", "quen", "gui", "tra", "mua", "ban", "chi", "tieu", "tiet", "kiem", "dau", "tu",
    "thu", "nhap", "tai", "chinh", "suc", "khoe", "tinh", "than", "tam", "ly", "the", "chat",
    "nang", "luong", "nhịp", "điệu", "dieu", "do", "chat", "luong", "so", "luong", "hieu",
    "suat", "tien", "do", "lo", "trinh", "phuong", "an", "giai", "phap", "cong", "cu",
    "nguyen", "nhan", "hau", "qua", "tac", "dong", "anh", "huong", "lien", "quan", "tuong",
    "tac", "doi", "thoai", "hop", "tac", "canh", "tranh", "mau", "thuan", "bat", "dong",
    "khoang", "cach", "gan", "gui", "xa", "cach", "chan", "thuc", "khach", "quan", "chu",
    "thiet", "thuc", "vua", "phai", "hop", "ly", "cong", "bang", "tu", "do", "trach", "nhiem",
    "tu", "chu", "doc", "lap", "truong", "thanh", "kham", "pha", "thu", "nghiem", "sang", "tao",
    "cam", "hung", "dam", "me", "nhiet", "huyet", "khao", "khat", "uoc", "mo", "du", "dinh",
    "hy", "sinh", "chung", "thuy", "gan", "bo", "cam", "ket", "chia", "tay", "han", "gan",
    "chuyen", "di", "con", "duong", "nga", "re", "dich", "den", "khoi", "dau", "ket", "thuc",
    "diem", "dung", "cho", "trong", "khong", "gian", "thoi", "gian", "khoang", "lang", "nhip",
    "du", "lieu", "bang", "chung", "su", "that", "tin", "hieu", "dau", "hieu", "xu", "huong",
    "kha", "nang", "tiem", "nang", "gioi", "han", "rao", "can", "nut", "that", "cho", "nghen",
    "sai", "lam", "thieu", "sot", "diem", "manh", "diem", "yeu", "uu", "tien", "tap", "quen",
    "thoi", "quen", "nếp", "song", "phong", "cach", "thai", "do", "quan", "diem", "niem", "tin",
    "phien", "ban", "ban", "than", "chinh", "minh", "ai", "do", "moi", "nguoi", "nhau", "khac",
    "chung", "ta", "mot", "vai", "nhieu", "it", "du", "thieu", "toan", "bo", "tung", "phan",
    "moi", "thu", "dieu", "gi", "dieu", "nay", "dieu", "do", "nhu", "vay", "chinh", "xac",
    "qua", "nhieu", "rat", "kha", "hoi", "khong", "chua", "dang", "se", "da", "tung", "van",
    "con", "cung", "chi", "la", "ma", "nhung", "hoac", "hay", "nen", "vi", "boi", "do", "nen",
    "neu", "thi", "du", "van", "khi", "luc", "trong", "ngoai", "tren", "duoi", "truoc", "sau",
    "giua", "ben", "canh", "gan", "xa", "doi", "voi", "ve", "bang", "qua", "tai", "tu", "den",
    "tu", "nha", "ngu", "an", "nam", "ngoi", "chay", "nhay", "di", "ra", "vao", "noi", "cuoi",
    "khoc", "lo", "sot", "buon", "vui", "gian", "ghet", "yeu", "thuong", "nho", "mong", "cho",
    "doi", "canh", "chung", "minh", "co", "the", "khong", "phai", "chac", "chan", "doi", "khi",
    "co", "luc", "thuong", "xuyen", "it", "khi", "lan", "luot", "tu", "tu", "dan", "dan",
    "ngay", "cang", "hien", "nay", "hien", "tai", "gan", "day", "sap", "toi", "lau", "roi",
    "tu", "truoc", "ve", "sau", "trong", "suot", "ca", "ngay", "ca", "tuan", "moi", "ngay",
    "moi", "tuan", "từng", "buoc", "tung", "ngay", "chuan", "bi", "trien", "khai", "hoan",
    "thanh", "xem", "lai", "nhin", "lai", "ngam", "lai", "don", "dep", "sap", "xep", "phan",
    "loai", "tach", "biet", "dong", "nhat", "phan", "anh", "the", "hien", "mo", "ta", "giai",
    "thich", "lam", "ro", "nhấn", "manh", "kiem", "soat", "quan", "ly", "phoi", "hop", "giai",
    "quyet", "xu", "ly", "doi", "mat", "vuot", "qua", "tranh", "ne", "de", "y", "chu", "y",
    "ton", "tai", "hinh", "thanh", "no", "luc", "co", "gang", "dung", "cam", "tu", "giac",
    "ky", "luat", "can", "than", "kheo", "leo", "te", "nhi", "chan", "thanh", "mo", "long",
    "cung", "nhac", "cung", "co", "ren", "luyen", "chuyen", "mon", "ky", "nang", "tai", "nang",
    "suc", "ben", "de", "khang", "mien", "dich", "ap", "dung", "ap", "dat", "ep", "buoc",
    "tranh", "luan", "cai", "va", "thoa", "thuan", "nhuong", "bo", "kiem", "diem", "tu", "khao",
    "tham", "gia", "dong", "gop", "cong", "hien", "giao", "trao", "tu", "van", "tham", "khao",
    "lien", "he", "lien", "lac", "gap", "go", "hen", "ho", "chung", "song", "chao", "don",
    "tiep", "nhan", "tu", "choi", "phan", "doi", "dong", "tinh", "ung", "ho", "xac", "nhan",
    "phu", "nhan", "khang", "dinh", "gioi", "thieu", "nhan", "dinh", "nhan", "xet", "gop", "y",
    "phe", "binh", "khen", "ngoi", "khich", "le", "co", "vu", "an", "ui", "chia", "se",
    "cho", "di", "nhan", "lai", "can", "cu", "cham", "chi", "sieng", "nang", "kien", "tri",
    "ben", "bi", "linh", "cam", "truc", "giac", "phan", "doan", "suy", "luan", "tinh", "toan",
    "phat", "hien", "nhan", "thuc", "tiep", "can", "trai", "nghiem", "suy", "ngam", "chiem",
    "nghiem", "tu", "duy", "goc", "re", "cot", "loi", "ban", "chat", "hinh", "thuc", "ve",
    "ngoai", "ben", "trong", "tam", "diem", "trong", "tam", "quy", "tac", "nguyen", "tac",
    "chuan", "muc", "tieu", "chuan", "dieu", "kien", "yeu", "cau", "doi", "hoi", "nhu", "cau",
    "mong", "muon", "y", "dinh", "y", "tuong", "sang", "kien", "chien", "luoc", "dinh", "huong",
    "chao", "mung", "tam", "biet", "hoai", "niem", "ky", "uc", "qua", "khu", "tuong", "lai",
    "thanh", "cong", "that", "bai", "thuan", "loi", "tro", "ngai", "may", "man", "rui", "ro",
    "bi", "mat", "rieng", "tu", "cong", "khai", "minh", "bach", "nhap", "nhang", "mo", "ho",
    "nham", "chan", "hung", "thu", "say", "me", "thieu", "hut", "du", "thua", "can", "xung",
    "chenh", "lech", "thang", "tram", "bien", "dong", "on", "dinh", "yen", "binh", "on", "ao",
    "nhon", "nhip", "lang", "le", "im", "lang", "yen", "tinh", "lang", "dong", "xao", "tron",
    "roi", "ren", "mach", "lac", "thong", "suot", "be", "tac", "khai", "thong", "giai", "toa",
    "ngot", "ngao", "cay", "dang", "man", "nong", "lanh", "nhat", "am", "cung", "chan", "hoa",
    "ngot", "ngao", "thanh", "thoat", "nhe", "nhom", "nang", "ne", "de", "chiu", "kho", "chiu",
    "de", "dang", "phuc", "tap", "cau", "ky", "gian", "di", "moc", "mac", "tinh", "te", "sau",
    "lang", "nong", "can", "nhat", "nheo", "sau", "dam", "chinh", "chu", "can", "trong", "than",
    "vui", "suong", "phan", "khich", "hao", "hung", "nong", "voi", "hap", "tap", "binh", "than",
    "lo", "lang", "hoang", "mang", "chan", "nan", "tuyet", "vong", "ngao", "man", "khiem", "ton",
    "can", "thiep", "kiem", "che", "boc", "lo", "che", "giau", "phoi", "bay", "chong", "chat",
    "tich", "tu", "lan", "toa", "khuech", "dai", "thu", "hep", "dan", "xep", "dong", "lai",
    "mo", "rong", "tiep", "tuc", "ngung", "lai", "tam", "gac", "hoan", "lai", "lui", "lai",
    "tien", "len", "vuon", "len", "chuyen", "huong", "quay", "lai", "dừng", "buoc", "khoi",
    "phuc", "cai", "thien", "nang", "cao", "giam", "nhe", "xoa", "diu", "ha", "nhiet",
    "nong", "nai", "kien", "dinh", "quyet", "tam", "buong", "xuoi", "bo", "cuoc", "chiu",
    "dung", "gánh", "vac", "san", "se", "san", "sang", "chu", "toan", "ven", "toan", "tron",
    "khuyet", "du", "day", "ngot", "nhat", "vua", "van", "phu", "hop", "an", "nhien", "thanh",
    "than", "thanh", "thoi", "tu", "tai", "ung", "dung", "dinh", "dac", "vung", "vang",
    "giam", "sut", "tang", "truong", "phat", "sinh", "phat", "tuyen", "duong", "thoi", "gian",
    "su", "co", "su", "kien", "su", "viec", "bien", "co", "thay", "doi", "dao", "lon", "on",
    "tich", "luy", "tich", "gop", "chi", "phi", "ngan", "sach", "thu", "lao", "luong", "bong",
    "trao", "doi", "thương", "luong", "dam", "phan", "thoa", "uoc", "hop", "dong", "cam", "ket",
    "giai", "thoat", "thoat", "khoi", "mac", "ket", "rang", "buoc", "ganh", "nang", "nang",
    "noi", "nho", "nhung", "thuong", "yeu", "gan", "ket", "ket", "nap", "tiep", "thu", "linh",
    "hoi", "cam", "nhan", "nhan", "dien", "phat", "giac", "canh", "bao", "nhắc", "trach",
    "moc", "oán", "han", "cay", "cu", "ghen", "tuong", "kiem", "soat", "phu", "thuoc",
    "gan", "bo", "du", "tinh", "du", "bao", "du", "doan", "hinh", "dung", "tuong", "tuong",
    "nhu", "cau", "yeu", "to", "chi", "tiet", "tong", "the", "khai", "quat", "cu", "the",
    "chu", "de", "de", "tai", "van", "de", "noi", "dung", "thong", "diep", "y", "nghia",
    "bieu", "tuong", "hinh", "anh", "cam", "giac", "tam", "trang", "tinh", "trang", "trang",
    "thai", "nang", "khieu", "thoi", "diem", "khoanh", "khac", "dieu", "tiet", "tiet", "tau",
    "nhip", "dap", "buoc", "chan", "hanh", "trinh", "chang", "duong", "thang", "ngay", "thoi",
    "khac", "qua", "trinh", "tien", "trinh", "di", "san", "di", "tich", "cot", "moc", "dau",
    "moc", "thuc", "day", "thuc", "tinh", "giac", "mo", "uoc", "nguyen", "khat", "vong",
    "truyen", "cam", "hung", "truyen", "dat", "truyen", "tai", "chua", "dung", "bao", "gom",
    "tao", "ra", "mang", "lai", "dan", "den", "gay", "ra", "dua", "ra", "xay", "ra", "dien",
    "ra", "tro", "nen", "giup", "ich", "co", "ich", "can", "nhac", "suy", "xet", "nhin",
    "nhan", "xem", "nhu", "coi", "nhu", "tuong", "duong", "dong", "nghia", "trai", "nguoc",
    "tuong", "phan", "da", "chieu", "nhieu", "mat", "sau", "chuoi", "lien", "tiep", "ngau",
    "nhien", "tinh", "co", "co", "y", "chu", "dich", "vo", "tinh", "vo", "y", "tinh", "te",
}


def main():
    rows = [json.loads(l) for l in MERGED.read_text(encoding="utf-8").splitlines() if l.strip()]
    plans = {r["sample_id"]: r for r in (json.loads(l) for l in PLANS.read_text(encoding="utf-8").splitlines() if l.strip())}
    by_method = collections.Counter()
    bad_by_method = collections.Counter()
    reason_counts = collections.Counter()
    flagged = []
    for r in rows:
        t = r["target_vi"].strip()
        m = r.get("generation_method", "unknown")
        by_method[m] += 1
        reasons = []
        if not t or (not t[0].isupper() and t[0] not in "\"“"):
            reasons.append("BAD_START")
        if META_RE.search(t):
            reasons.append("META_LEAK")
        if SCRIPT_RE.search(t):
            reasons.append("NON_VI_SCRIPT")
        eh = EN_LEAK_RE.findall(t)
        if eh:
            reasons.append("EN_LEAK:" + ",".join(sorted(set(x.lower() for x in eh))))
        bad_ascii = [w for w in ASCII_WORD_RE.findall(t) if w.lower() not in SAFE_VI_ASCII and w.lower() not in {x.lower() for x in eh}]
        if bad_ascii:
            reasons.append("SUSPECT_ASCII:" + ",".join(sorted(set(x.lower() for x in bad_ascii))[:4]))
        if r["spread_code"] in ("PPF", "SCA", "MBS") and len(t.split()) < 42:
            reasons.append("TOO_SHORT_3CARD")
        if reasons:
            bad_by_method[m] += 1
            for rs in reasons:
                reason_counts[rs.split(":")[0]] += 1
            flagged.append({"sample_id": r["sample_id"], "method": m, "reasons": reasons, "snippet": t[:110]})

    # Save union of programmatic flags + explicit <3.5 editorial IDs from Shards 1 & 2
    editorial_extra = {
        "CR21_0672", "CR21_0180", "CR21_0411", "CR21_0659", "CR21_0573",
        "CR21_0112", "CR21_0076", "CR21_0151", "CR21_0136", "CR21_0392",
        "CR21_0251", "CR21_0470", "CR21_0542", "CR21_0451",
    }
    repair_ids = sorted(({f["sample_id"] for f in flagged} | editorial_extra) & set(plans.keys()))
    to_repair = [plans[sid] for sid in repair_ids]
    REPAIR_OUT.write_text("\n".join(json.dumps(x, ensure_ascii=False) for x in to_repair) + "\n", encoding="utf-8")

    print(json.dumps({
        "total_rows": len(rows),
        "by_method": dict(by_method),
        "total_flagged": len(flagged),
        "union_repair_list_count": len(to_repair),
        "flagged_by_method": dict(bad_by_method),
        "reason_counts": dict(reason_counts),
        "sample_flagged": flagged[:15],
    }, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
