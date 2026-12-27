#!/usr/bin/env python3
"""
CARTAVIA Gate G4.10.1 — Physical Device Dual-Theme Screenshot Inventory.
Drives TECNO_CLA5 via ADB + UIAutomator XML inspection using purely fictional test data
(after pm clear com.cartavia.app) to capture all 12 screens in Dark & Light themes,
then builds contact_sheet_dark.png and contact_sheet_light.png under
evaluation/ui-review-screenshots/.
"""

from __future__ import annotations

import os
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "evaluation/ui-review-screenshots"
PKG = "com.cartavia.app"
ACTIVITY = "com.cartavia.app/.MainActivity"


def run(cmd: list[str], check: bool = True) -> subprocess.CompletedProcess:
    return subprocess.run(cmd, text=True, capture_output=True, check=check)


def adb(device: str, *args: str, check: bool = True) -> str:
    cmd = ["adb", "-s", device, *args] if device else ["adb", *args]
    res = run(cmd, check=check)
    return res.stdout + res.stderr


def dump_nodes(device: str) -> list[dict]:
    adb(device, "shell", "uiautomator dump /sdcard/uidump.xml", check=False)
    xml_text = adb(device, "shell", "cat /sdcard/uidump.xml", check=False)
    idx = xml_text.find("<?xml")
    if idx < 0:
        return []
    root = ET.fromstring(xml_text[idx:])
    nodes = []
    for el in root.iter("node"):
        bounds = el.attrib.get("bounds", "")
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
        if not m:
            continue
        x1, y1, x2, y2 = map(int, m.groups())
        nodes.append({
            "text": el.attrib.get("text", ""),
            "desc": el.attrib.get("content-desc", ""),
            "cls": el.attrib.get("class", ""),
            "clickable": el.attrib.get("clickable", "false") == "true",
            "cx": (x1 + x2) // 2,
            "cy": (y1 + y2) // 2,
            "bounds": (x1, y1, x2, y2),
        })
    return nodes


def tap_matching(device: str, patterns: list[str], wait_s: float = 1.0) -> bool:
    nodes = dump_nodes(device)
    for pat in patterns:
        rx = re.compile(pat, re.I)
        for n in nodes:
            if rx.search(n["text"]) or rx.search(n["desc"]):
                adb(device, "shell", f"input tap {n['cx']} {n['cy']}")
                time.sleep(wait_s)
                return True
    return False


def screencap(device: str, out_path: Path) -> None:
    out_path.parent.mkdir(parents=True, exist_ok=True)
    raw = subprocess.check_output(["adb", "-s", device, "exec-out", "screencap", "-p"])
    tmp = out_path.with_suffix(".raw.png")
    tmp.write_bytes(raw)
    with Image.open(tmp) as im:
        im.convert("RGB").resize((540, 1200), Image.Resampling.LANCZOS).save(out_path, "PNG")
    tmp.unlink()
    print("Captured:", out_path)


def capture_theme_pass(device: str, theme_dir: Path, is_first_run: bool) -> None:
    if is_first_run:
        adb(device, "shell", f"pm clear {PKG}", check=False)
        adb(device, "shell", f"am start -W -n {ACTIVITY}")
        time.sleep(2.0)
        # Accept 16+ legal disclaimer
        tap_matching(device, [r"16\+|tôi đồng ý|đồng ý|xác nhận"], 0.8)
        tap_matching(device, [r"Tiếp tục|Bắt đầu|Xác nhận"], 1.5)
    else:
        # Navigate back to Home via bottom dock
        tap_matching(device, [r"^Home$"], 1.2)

    screencap(device, theme_dir / "01_home.png")

    # 02 Collection & 03 Card Detail
    tap_matching(device, [r"The Collection|Bộ sưu tập"], 1.2)
    screencap(device, theme_dir / "02_collection.png")
    tap_matching(device, [r"The Fool|The Magician|The High Priestess"], 1.2)
    screencap(device, theme_dir / "03_card_detail.png")
    adb(device, "shell", "input keyevent 4")
    time.sleep(0.8)

    # 04 Spread Selection -> 05 Question Input -> 06 Pause & Breathe -> 07 Shuffle -> 08 Reveal -> 09 Result
    tap_matching(device, [r"The Reading|Trải bài"], 1.2)
    screencap(device, theme_dir / "04_spread_selection.png")
    tap_matching(device, [r"One Card|Thông điệp một lá"], 1.0)
    tap_matching(device, [r"Tiếp tục|Bắt đầu"], 1.0)
    screencap(device, theme_dir / "05_question_input.png")
    # Enter fictional test question if text field exists or proceed directly
    tap_matching(device, [r"Bắt đầu trải bài|Tiếp tục|Rút bài"], 1.0)
    screencap(device, theme_dir / "06_pause_and_breathe.png")
    # Wait/skip breathing screen
    if not tap_matching(device, [r"Bỏ qua|Tiếp tục"], 1.0):
        time.sleep(5.5)
        tap_matching(device, [r"Tiếp tục|Bắt đầu"], 1.0)
    screencap(device, theme_dir / "07_shuffle_and_draw.png")
    tap_matching(device, [r"Xáo bài|Cắt bài|Tiếp tục"], 1.2)
    # Tap center card fan to draw 1 card
    adb(device, "shell", "input tap 540 1350")
    time.sleep(1.5)
    screencap(device, theme_dir / "08_card_reveal.png")
    tap_matching(device, [r"Lật tất cả|Lật bài"], 1.2)
    adb(device, "shell", "input tap 540 1050")
    time.sleep(1.0)
    tap_matching(device, [r"Xem luận giải"], 1.5)
    screencap(device, theme_dir / "09_reading_result.png")
    tap_matching(device, [r"Lưu vào|Lưu trải bài"], 1.0)

    # 10 Journal & 11 Journal Detail
    tap_matching(device, [r"The Journal|Nhật ký"], 1.2)
    screencap(device, theme_dir / "10_journal.png")
    tap_matching(device, [r"One Card|The |Thông điệp"], 1.2)
    screencap(device, theme_dir / "11_journal_detail.png")
    adb(device, "shell", "input keyevent 4")
    time.sleep(0.8)

    # 12 Settings
    tap_matching(device, [r"Cài đặt|Settings"], 1.2)
    screencap(device, theme_dir / "12_settings.png")


def build_contact_sheet(theme_dir: Path, bg_rgb: tuple[int, int, int], txt_rgb: tuple[int, int, int], out_path: Path) -> None:
    imgs = sorted(p for p in theme_dir.glob("*.png"))
    if not imgs:
        return
    cols = 4
    tile_w, tile_h = 216, 480
    pad = 14
    label_h = 26
    rows = (len(imgs) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * (tile_w + pad) + pad, rows * (tile_h + label_h + pad) + pad), bg_rgb)
    draw = ImageDraw.Draw(sheet)
    for idx, p in enumerate(imgs):
        r, c = divmod(idx, cols)
        x = pad + c * (tile_w + pad)
        y = pad + r * (tile_h + label_h + pad)
        with Image.open(p) as im:
            sheet.paste(im.convert("RGB").resize((tile_w, tile_h), Image.Resampling.LANCZOS), (x, y))
        draw.text((x, y + tile_h + 4), p.stem, fill=txt_rgb)
    sheet.save(out_path, "PNG")
    print("Contact sheet:", out_path)


def main() -> int:
    device = os.environ.get("CARTAVIA_ADB_DEVICE", "192.168.1.3:37805")
    run(["adb", "connect", device], check=False)
    adb(device, "shell", "input keyevent KEYCODE_WAKEUP", check=False)
    adb(device, "shell", "svc power stayon usb", check=False)

    dark_dir = OUT_DIR / "dark"
    light_dir = OUT_DIR / "light"

    capture_theme_pass(device, dark_dir, is_first_run=True)

    # Toggle Light Theme in Settings before second pass
    tap_matching(device, [r"Florentine Vellum|Giao diện sáng|Sáng"], 1.2)
    capture_theme_pass(device, light_dir, is_first_run=False)

    adb(device, "shell", "svc power stayon false", check=False)

    build_contact_sheet(dark_dir, (28, 27, 25), (244, 239, 230), OUT_DIR / "contact_sheet_dark.png")
    build_contact_sheet(light_dir, (244, 239, 230), (30, 29, 27), OUT_DIR / "contact_sheet_light.png")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
