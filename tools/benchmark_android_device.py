#!/usr/bin/env python3
"""
CARTAVIA Gate G4.9.7 — Reproducible Release-Equivalent Physical Device Benchmark.
Signs a temporary local copy of app-release-unsigned.apk with the local debug keystore
for ADB installation on TECNO_CLA5 (192.168.1.3:37805), measures 10 cold starts,
10 warm starts, foreground gfxinfo jank %, and PSS memory, and outputs
evaluation/reports/device_benchmark_g49.json.
"""

from __future__ import annotations

import json
import os
import re
import shutil
import statistics
import subprocess
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RELEASE_UNSIGNED = ROOT / "app/build/outputs/apk/release/app-release-unsigned.apk"
RELEASE_SIGNED = ROOT / "app/build/outputs/apk/release/app-release-bench-signed.apk"
OUT_JSON = ROOT / "evaluation/reports/device_benchmark_g49.json"
PKG = "com.cartavia.app"
ACTIVITY = "com.cartavia.app/.MainActivity"


def run(cmd: list[str], check: bool = True) -> subprocess.CompletedProcess:
    return subprocess.run(cmd, text=True, capture_output=True, check=check)


def adb(device: str, *args: str, check: bool = True) -> str:
    cmd = ["adb", "-s", device, *args] if device else ["adb", *args]
    res = run(cmd, check=check)
    return res.stdout + res.stderr


def main() -> int:
    device = os.environ.get("CARTAVIA_ADB_DEVICE", "")
    if device:
        run(["adb", "connect", device], check=False)

    if not RELEASE_UNSIGNED.exists():
        raise FileNotFoundError(f"Missing {RELEASE_UNSIGNED}; run assembleRelease first.")

    debug_ks = Path.home() / ".android/debug.keystore"
    if not debug_ks.exists():
        raise FileNotFoundError(f"Missing local debug keystore at {debug_ks}")

    sdk_bt = Path.home() / "AppData/Local/Android/Sdk/build-tools/35.0.0"
    zipalign = sdk_bt / "zipalign.exe"
    apksigner = sdk_bt / "apksigner.bat"
    aligned_apk = RELEASE_SIGNED.with_name("app-release-bench-aligned.apk")

    run([str(zipalign), "-f", "-p", "4", str(RELEASE_UNSIGNED), str(aligned_apk)])
    run([
        str(apksigner), "sign",
        "--ks", str(debug_ks),
        "--ks-pass", "pass:android",
        "--key-pass", "pass:android",
        "--out", str(RELEASE_SIGNED),
        str(aligned_apk),
    ])
    if aligned_apk.exists():
        aligned_apk.unlink()

    inst = adb(device, "install", "-r", str(RELEASE_SIGNED), check=False)
    if "INSTALL_FAILED_UPDATE_INCOMPATIBLE" in inst:
        adb(device, "uninstall", PKG, check=False)
        inst = adb(device, "install", str(RELEASE_SIGNED), check=False)
    print("Install output:", inst.strip())
    if "Success" not in inst:
        raise RuntimeError(f"Failed to install release-equivalent APK: {inst}")

    pkg_info = adb(device, "shell", f"dumpsys package {PKG} | grep -E 'versionCode|versionName'")
    print("Installed package:", pkg_info.strip())

    # Keep screen awake during foreground gfxinfo test
    adb(device, "shell", "input keyevent KEYCODE_WAKEUP", check=False)
    adb(device, "shell", "svc power stayon usb", check=False)

    cold_times: list[int] = []
    for _ in range(10):
        out = adb(device, "shell", f"am start -S -W -n {ACTIVITY}")
        m = re.search(r"TotalTime:\s*(\d+)", out)
        if m:
            cold_times.append(int(m.group(1)))
        time.sleep(0.7)

    mem_startup = adb(device, "shell", f"dumpsys meminfo {PKG}")
    m_pss = re.search(r"TOTAL PSS:\s*(\d+)", mem_startup)
    startup_pss_kb = int(m_pss.group(1)) if m_pss else 0

    warm_times: list[int] = []
    for _ in range(10):
        adb(device, "shell", "input keyevent 3")
        time.sleep(0.5)
        out = adb(device, "shell", f"am start -W -n {ACTIVITY}")
        m = re.search(r"WaitTime:\s*(\d+)", out)
        if m:
            warm_times.append(int(m.group(1)))
        time.sleep(0.5)

    # Foreground rendering + scroll for reliable gfxinfo jank capture
    adb(device, "shell", f"am start -W -n {ACTIVITY}")
    time.sleep(1.0)
    adb(device, "shell", f"dumpsys gfxinfo {PKG} reset")
    for _ in range(6):
        adb(device, "shell", "input swipe 540 1550 540 650 280")
        time.sleep(0.35)
        adb(device, "shell", "input swipe 540 700 540 1500 280")
        time.sleep(0.35)

    gfx_out = adb(device, "shell", f"dumpsys gfxinfo {PKG}", check=False)
    m_total = re.search(r"Total frames rendered:\s*(\d+)", gfx_out)
    m_janky = re.search(r"Janky frames:\s*(\d+)\s*\(([\d.]+)%\)", gfx_out)
    m_p95 = re.search(r"95th percentile:\s*(\d+)ms", gfx_out)

    mem_post = adb(device, "shell", f"dumpsys meminfo {PKG}")
    m_pss_post = re.search(r"TOTAL PSS:\s*(\d+)", mem_post)
    post_pss_kb = int(m_pss_post.group(1)) if m_pss_post else 0
    slm_loaded = "litert" in mem_post.lower()

    adb(device, "shell", "svc power stayon false", check=False)

    report = {
        "device": device,
        "build_variant": "release-equivalent-r8 (app-release-unsigned.apk signed locally with debug keystore)",
        "cold_start_ms": {
            "samples": cold_times,
            "mean": round(statistics.mean(cold_times), 1) if cold_times else None,
            "min": min(cold_times) if cold_times else None,
            "max": max(cold_times) if cold_times else None,
        },
        "warm_start_wait_ms": {
            "samples": warm_times,
            "mean": round(statistics.mean(warm_times), 1) if warm_times else None,
        },
        "memory_pss_kb": {
            "startup": startup_pss_kb,
            "startup_mb": round(startup_pss_kb / 1024, 2),
            "post_interaction": post_pss_kb,
            "post_interaction_mb": round(post_pss_kb / 1024, 2),
        },
        "gfxinfo": {
            "total_frames": int(m_total.group(1)) if m_total else None,
            "janky_frames": int(m_janky.group(1)) if m_janky else None,
            "jank_percent": float(m_janky.group(2)) if m_janky else None,
            "p95_frame_ms": int(m_p95.group(1)) if m_p95 else None,
        },
        "slm_loaded_in_memory": slm_loaded,
        "target_4gb_device_status": "BLOCKED_DEVICE_UNAVAILABLE",
    }

    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
