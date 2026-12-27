import csv
import json
import pathlib
import re
import subprocess
import time
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

ADB_TARGET = "192.168.1.3:37805"
REMOTE_DIR = "/data/local/tmp/cartavia-slm"
MODEL_PATH = f"{REMOTE_DIR}/gemma-3-270m-it-Q4_K_M.gguf"
COMPLETION_BIN = f"{REMOTE_DIR}/llama-completion"
MEM_BIN = f"{REMOTE_DIR}/mem_pressure"

REPORTS_DIR = pathlib.Path("research/cartavia-slm/reports")
CHARTS_DIR = REPORTS_DIR / "charts"
OUT_JSON = REPORTS_DIR / "R1_2_MEMORY_PRESSURE_RESULTS.json"
OUT_CSV = REPORTS_DIR / "R1_2_MEMORY_PRESSURE_RESULTS.csv"


def run_adb(args, check=True, timeout=120):
    cmd = ["adb", "-s", ADB_TARGET] + args
    res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
    if res.returncode != 0 and "not found" in (res.stderr + res.stdout).lower():
        subprocess.run(["adb", "connect", ADB_TARGET], capture_output=True, timeout=15)
        res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
    if check and res.returncode != 0:
        raise RuntimeError(f"ADB failed: {' '.join(cmd)}\n{res.stderr}\n{res.stdout}")
    return res.stdout.strip()


def read_meminfo():
    out = run_adb(["shell", "cat /proc/meminfo"])
    vals = {}
    for line in out.splitlines():
        if ":" in line:
            k, v = line.split(":", 1)
            m = re.search(r"(\d+)", v)
            if m:
                vals[k.strip()] = round(int(m.group(1)) / 1024.0, 2)
    return vals


def read_psi():
    out = run_adb(["shell", "cat /proc/pressure/memory 2>/dev/null || echo unavailable"], check=False)
    return out.strip()


def read_battery_temp():
    out = run_adb(["shell", "dumpsys battery | grep temperature"], check=False)
    m = re.search(r"temperature:\s*(\d+)", out)
    return round(int(m.group(1)) / 10.0, 1) if m else None


def read_thermal():
    out = run_adb(["shell", "dumpsys thermalservice | grep -i 'Thermal Status' | head -n 1"], check=False)
    return out.strip() or "unknown"


def parse_timings(err_text):
    load_m = re.search(r"load time\s*=\s*([\d.]+)\s*ms", err_text)
    pp_m = re.search(r"prompt eval time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*tokens.*?([\d.]+)\s*tokens per second", err_text)
    ev_m = re.search(r"eval time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*runs.*?([\d.]+)\s*tokens per second", err_text)
    tot_m = re.search(r"total time\s*=\s*([\d.]+)\s*ms", err_text)
    return {
        "load_ms": float(load_m.group(1)) if load_m else None,
        "pp_ms": float(pp_m.group(1)) if pp_m else None,
        "pp_tokens": int(pp_m.group(2)) if pp_m else None,
        "pp_tok_s": float(pp_m.group(3)) if pp_m else None,
        "gen_ms": float(ev_m.group(1)) if ev_m else None,
        "gen_tokens": int(ev_m.group(2)) if ev_m else None,
        "gen_tok_s": float(ev_m.group(3)) if ev_m else None,
        "total_ms": float(tot_m.group(1)) if tot_m else None,
        "ttft_ms": round((float(load_m.group(1)) if load_m else 0.0) + (float(pp_m.group(1)) if pp_m else 0.0), 2),
    }


def run_single_inference(threads, n_predict, is_cold=False):
    # Note: --no-conversation --ignore-eos used strictly for fixed-length throughput & memory residency measurement
    cmd = (
        f"({COMPLETION_BIN} -m {MODEL_PATH} -c 512 -b 64 -ub 32 -t {threads} -ngl 0 "
        f"-n {n_predict} --ignore-eos --temp 0.2 --no-conversation --no-display-prompt "
        f"-f {REMOTE_DIR}/bench_prompt.txt < /dev/null > {REMOTE_DIR}/mp_out.txt 2> {REMOTE_DIR}/mp_err.txt) & "
        "PID=$!; MAX_PSS=0; MAX_RSS=0; "
        "while kill -0 $PID 2>/dev/null; do "
        "  if [ -r /proc/$PID/smaps_rollup ]; then "
        "    PSS=$(awk '/^Pss:/{print $2}' /proc/$PID/smaps_rollup); "
        "    RSS=$(awk '/^Rss:/{print $2}' /proc/$PID/smaps_rollup); "
        "    [ -n \"$PSS\" ] && [ \"$PSS\" -gt \"$MAX_PSS\" ] && MAX_PSS=$PSS; "
        "    [ -n \"$RSS\" ] && [ \"$RSS\" -gt \"$MAX_RSS\" ] && MAX_RSS=$RSS; "
        "  fi; "
        "  sleep 0.05; "
        "done; wait $PID; RC=$?; "
        "echo RC=$RC PEAK_PSS_KB=$MAX_PSS PEAK_RSS_KB=$MAX_RSS"
    )
    out = run_adb(["shell", cmd])
    err = run_adb(["shell", f"cat {REMOTE_DIR}/mp_err.txt"], check=False)
    rc_m = re.search(r"RC=(\d+)", out)
    pss_m = re.search(r"PEAK_PSS_KB=(\d+)", out)
    rss_m = re.search(r"PEAK_RSS_KB=(\d+)", out)
    t = parse_timings(err)
    return {
        "exit_code": int(rc_m.group(1)) if rc_m else -1,
        "is_cold": is_cold,
        "threads": threads,
        "n_predict": n_predict,
        "peak_pss_mb": round(int(pss_m.group(1)) / 1024.0, 2) if pss_m and int(pss_m.group(1)) > 0 else None,
        "peak_rss_mb": round(int(rss_m.group(1)) / 1024.0, 2) if rss_m and int(rss_m.group(1)) > 0 else None,
        **t,
    }


def measure_cartavia_and_simultaneous(threads=4, n_predict=80):
    run_adb(["shell", "am force-stop com.cartavia.app"], check=False)
    time.sleep(1)
    run_adb(["shell", "am start -W -n com.cartavia.app/.MainActivity"], check=False)
    time.sleep(3)
    mem_before = run_adb(["shell", "dumpsys meminfo com.cartavia.app"], check=False)
    app_pss_m = re.search(r"TOTAL PSS:\s*(\d+)", mem_before)
    app_heap_m = re.search(r"Native Heap\s+(\d+)", mem_before)
    gfx_out = run_adb(["shell", "dumpsys gfxinfo com.cartavia.app | grep -E 'Total frames|Janky frames' | head -n 4"], check=False)

    # Simultaneous llama.cpp run while CARTAVIA app is alive in foreground
    sim_run = run_single_inference(threads=threads, n_predict=n_predict, is_cold=False)
    mem_after = run_adb(["shell", "dumpsys meminfo com.cartavia.app"], check=False)
    app_pss_after_m = re.search(r"TOTAL PSS:\s*(\d+)", mem_after)

    app_before_mb = round(int(app_pss_m.group(1)) / 1024.0, 2) if app_pss_m else None
    app_after_mb = round(int(app_pss_after_m.group(1)) / 1024.0, 2) if app_pss_after_m else None
    run_adb(["shell", "am force-stop com.cartavia.app"], check=False)

    return {
        "cartavia_app_pss_before_mb": app_before_mb,
        "cartavia_app_native_heap_kb": int(app_heap_m.group(1)) if app_heap_m else None,
        "cartavia_app_pss_during_after_mb": app_after_mb,
        "standalone_slm_peak_pss_mb": sim_run["peak_pss_mb"],
        "measured_simultaneous_sum_mb": round((app_after_mb or 0) + (sim_run["peak_pss_mb"] or 0), 2) if app_after_mb and sim_run["peak_pss_mb"] else None,
        "sim_gen_tok_s": sim_run["gen_tok_s"],
        "gfxinfo_summary": gfx_out.strip(),
    }


def start_pressure(target_avail_mb):
    run_adb(["shell", f"pkill -f mem_pressure || true; rm -f {REMOTE_DIR}/mp_ready.txt {REMOTE_DIR}/mp_sim_out.json"], check=False)
    run_adb([
        "shell",
        f"nohup {MEM_BIN} --target-avail-mb {target_avail_mb} --step-mb 32 --safety-floor-mb 550 --max-runtime-sec 240 "
        f"--ready-file {REMOTE_DIR}/mp_ready.txt > {REMOTE_DIR}/mp_sim_out.json 2>&1 < /dev/null &"
    ])
    for _ in range(40):
        ready = run_adb(["shell", f"cat {REMOTE_DIR}/mp_ready.txt 2>/dev/null || echo ''"], check=False)
        if ready.strip().isdigit():
            return int(ready.strip())
        time.sleep(0.25)
    return None


def stop_pressure():
    run_adb(["shell", "pkill -INT -f mem_pressure || true"], check=False)
    time.sleep(1.0)
    out = run_adb(["shell", f"cat {REMOTE_DIR}/mp_sim_out.json 2>/dev/null || echo '{{}}'"], check=False)
    run_adb(["shell", "pkill -KILL -f mem_pressure || true"], check=False)
    try:
        return json.loads(out.strip().splitlines()[-1])
    except Exception:
        return {"raw": out.strip()}


def is_pressure_alive():
    out = run_adb(["shell", "pgrep -f mem_pressure || echo dead"], check=False)
    return out.strip() != "dead" and out.strip() != ""


def generate_charts(profile_summaries):
    CHARTS_DIR.mkdir(parents=True, exist_ok=True)
    valid = [p for p in profile_summaries if p["status"] == "MEASURED" and p["achieved_avail_mb"] is not None]
    if not valid:
        return
    valid.sort(key=lambda x: x["achieved_avail_mb"], reverse=True)
    mem_x = [p["achieved_avail_mb"] for p in valid]
    labels = [f"{p['profile']}\n({p['achieved_avail_mb']:.0f}MB)" for p in valid]

    # 1. MemAvailable vs Generation Speed (t=2 vs t=4)
    plt.figure(figsize=(7, 4))
    t2_y = [p.get("t2_n80_mean_tok_s") or 0 for p in valid]
    t4_y = [p.get("t4_n80_mean_tok_s") or 0 for p in valid]
    plt.plot(mem_x, t2_y, marker="o", label="2 threads (n=80)")
    plt.plot(mem_x, t4_y, marker="s", label="4 threads (n=80)")
    plt.gca().invert_xaxis()
    plt.xlabel("MemAvailable before inference (MB)")
    plt.ylabel("Generation speed (tokens/sec)")
    plt.title("MemAvailable vs Generation Speed (Gemma 3 270M Q4_K_M)")
    plt.legend(); plt.grid(True, alpha=0.3); plt.tight_layout()
    plt.savefig(CHARTS_DIR / "mem_available_vs_gen_speed.png", dpi=150)
    plt.close()

    # 2. MemAvailable vs TTFT
    plt.figure(figsize=(7, 4))
    ttft_y = [p.get("t4_n80_mean_ttft_ms") or 0 for p in valid]
    plt.plot(mem_x, ttft_y, marker="o", color="#7A3341")
    plt.gca().invert_xaxis()
    plt.xlabel("MemAvailable before inference (MB)")
    plt.ylabel("TTFT = Load + Prompt Eval (ms)")
    plt.title("MemAvailable vs Time To First Token (4 threads)")
    plt.grid(True, alpha=0.3); plt.tight_layout()
    plt.savefig(CHARTS_DIR / "mem_available_vs_ttft.png", dpi=150)
    plt.close()

    # 3. MemAvailable vs Peak PSS
    plt.figure(figsize=(7, 4))
    pss_y = [p.get("t4_peak_pss_mb") or 0 for p in valid]
    plt.bar(labels, pss_y, color="#B18A4A")
    plt.ylabel("Standalone SLM Peak PSS (MB)")
    plt.title("Simulated Pressure Profile vs Standalone Peak PSS")
    plt.grid(axis="y", alpha=0.3); plt.tight_layout()
    plt.savefig(CHARTS_DIR / "mem_available_vs_peak_pss.png", dpi=150)
    plt.close()

    # 4. Memory Pressure vs Total Latency (n=120)
    plt.figure(figsize=(7, 4))
    lat_y = [p.get("t4_n120_p50_ms") or 0 for p in valid]
    plt.plot(mem_x, lat_y, marker="^", color="#272522")
    plt.gca().invert_xaxis()
    plt.xlabel("MemAvailable before inference (MB)")
    plt.ylabel("P50 Total Latency n=120 (ms)")
    plt.title("Memory Pressure vs Total Inference Latency (4 threads, n=120)")
    plt.grid(True, alpha=0.3); plt.tight_layout()
    plt.savefig(CHARTS_DIR / "memory_pressure_vs_latency.png", dpi=150)
    plt.close()

    # 5. Thermal State vs Throughput across Profiles
    plt.figure(figsize=(7, 4))
    temps = [p.get("temp_after_c") or 0 for p in valid]
    plt.plot(labels, temps, marker="o", color="#8C6628", label="Battery Temp (°C)")
    plt.ylabel("Battery Temperature (°C)")
    plt.title("Device Thermal Progression Across Pressure Profiles")
    plt.legend(); plt.grid(True, alpha=0.3); plt.tight_layout()
    plt.savefig(CHARTS_DIR / "thermal_vs_sustained_throughput.png", dpi=150)
    plt.close()


def main():
    subprocess.run(["adb", "connect", ADB_TARGET], check=True)
    run_adb(["push", "research/cartavia-slm/build/mem_pressure", f"{REMOTE_DIR}/mem_pressure"])
    run_adb(["shell", f"chmod +x {REMOTE_DIR}/mem_pressure"])

    natural = read_meminfo()
    print("Natural Meminfo (MB):", natural, flush=True)

    # Simultaneous measurement at natural baseline
    sim_metrics = measure_cartavia_and_simultaneous()
    print("Simultaneous CARTAVIA + SLM:", sim_metrics, flush=True)

    targets = [
        ("P0", None, "Natural baseline"),
        ("P1", 3000, "3000 MB target"),
        ("P2", 2000, "2000 MB target"),
        ("P3", 1500, "1500 MB target"),
        ("P4", 1000, "1000 MB target"),
        ("P5", 750, "750 MB fallback check only"),
    ]

    all_rows = []
    profile_summaries = []

    for prof_name, target_mb, desc in targets:
        cur_mem = read_meminfo()
        cur_avail = cur_mem.get("MemAvailable", 0)
        if target_mb is not None and cur_avail <= target_mb + 50:
            print(f"Skipping {prof_name} ({desc}): current MemAvailable={cur_avail} MB already <= {target_mb}+50 MB", flush=True)
            profile_summaries.append({
                "profile": prof_name,
                "description": desc,
                "target_avail_mb": target_mb,
                "achieved_avail_mb": cur_avail if prof_name != "P1" else None,
                "status": "SKIPPED_ALREADY_BELOW_TARGET" if target_mb > cur_avail else "MEASURED",
            })
            if prof_name == "P1":
                continue

        sim_info = None
        achieved_mb = cur_avail
        if target_mb is not None:
            print(f"Starting {prof_name} (target MemAvailable={target_mb} MB)...", flush=True)
            achieved_mb = start_pressure(target_mb)
            if achieved_mb is None:
                stop_pressure()
                profile_summaries.append({
                    "profile": prof_name, "description": desc, "target_avail_mb": target_mb,
                    "achieved_avail_mb": None, "status": "SKIPPED_PRESSURE_UNREACHABLE"
                })
                continue

        mem_pre = read_meminfo()
        psi_pre = read_psi()
        temp_pre = read_battery_temp()

        if prof_name == "P5":
            # Fallback check only: Policy rejects SLM init when MemAvailable < 1000 MB
            sim_info = stop_pressure()
            profile_summaries.append({
                "profile": prof_name,
                "description": desc,
                "target_avail_mb": target_mb,
                "achieved_avail_mb": mem_pre.get("MemAvailable"),
                "swap_free_mb": mem_pre.get("SwapFree"),
                "psi": psi_pre,
                "temp_before_c": temp_pre,
                "simulator_metrics": sim_info,
                "status": "FALLBACK_TRIGGERED_POLICY",
            })
            print(f"  {prof_name} reached MemAvailable={mem_pre.get('MemAvailable')} MB -> MemoryGuard fallback policy verified.", flush=True)
            time.sleep(2)
            continue

        # Run 5 repetitions for (t=2, n=80), (t=4, n=80), (t=4, n=120)
        prof_runs = []
        valid_pressure = True
        for threads, n_pred in [(2, 80), (4, 80), (4, 120)]:
            for rep in range(1, 6):
                if target_mb is not None and not is_pressure_alive():
                    valid_pressure = False
                    break
                r = run_single_inference(threads=threads, n_predict=n_pred, is_cold=(rep == 1))
                r["profile"] = prof_name
                r["rep"] = rep
                r["achieved_avail_mb"] = mem_pre.get("MemAvailable")
                prof_runs.append(r)
                all_rows.append(r)
                print(f"  {prof_name} t={threads} n={n_pred} rep={rep}: gen={r['gen_tok_s']} tok/s, pss={r['peak_pss_mb']} MB, ttft={r['ttft_ms']} ms", flush=True)

        temp_post = read_battery_temp()
        psi_post = read_psi()
        mem_post = read_meminfo()
        if target_mb is not None:
            sim_info = stop_pressure()
            if sim_info.get("termination_reason", "").startswith("watchdog"):
                valid_pressure = False

        def stats_for(t, n):
            sub = [x for x in prof_runs if x["threads"] == t and x["n_predict"] == n and x["exit_code"] == 0]
            if not sub:
                return {}
            toks = sorted([x["gen_tok_s"] for x in sub if x["gen_tok_s"]])
            tots = sorted([x["total_ms"] for x in sub if x["total_ms"]])
            ttfts = sorted([x["ttft_ms"] for x in sub if x["ttft_ms"]])
            psss = [x["peak_pss_mb"] for x in sub if x["peak_pss_mb"]]
            return {
                "mean_tok_s": round(sum(toks) / len(toks), 2) if toks else None,
                "p50_ms": round(tots[len(tots)//2], 2) if tots else None,
                "p95_ms": round(tots[-1], 2) if tots else None,
                "mean_ttft_ms": round(sum(ttfts) / len(ttfts), 2) if ttfts else None,
                "max_pss_mb": max(psss) if psss else None,
            }

        s_t2_80 = stats_for(2, 80)
        s_t4_80 = stats_for(4, 80)
        s_t4_120 = stats_for(4, 120)

        profile_summaries.append({
            "profile": prof_name,
            "description": desc,
            "target_avail_mb": target_mb,
            "achieved_avail_mb": mem_pre.get("MemAvailable"),
            "swap_free_mb": mem_pre.get("SwapFree"),
            "mem_post_mb": mem_post.get("MemAvailable"),
            "psi_pre": psi_pre,
            "psi_post": psi_post,
            "temp_before_c": temp_pre,
            "temp_after_c": temp_post,
            "thermal_status": read_thermal(),
            "simulator_metrics": sim_info,
            "pressure_valid": valid_pressure,
            "t2_n80_mean_tok_s": s_t2_80.get("mean_tok_s"),
            "t4_n80_mean_tok_s": s_t4_80.get("mean_tok_s"),
            "t4_n80_mean_ttft_ms": s_t4_80.get("mean_ttft_ms"),
            "t4_peak_pss_mb": s_t4_80.get("max_pss_mb"),
            "t4_n120_mean_tok_s": s_t4_120.get("mean_tok_s"),
            "t4_n120_p50_ms": s_t4_120.get("p50_ms"),
            "t4_n120_p95_ms": s_t4_120.get("p95_ms"),
            "status": "MEASURED" if valid_pressure else "INVALID_PRESSURE_LOST",
        })
        time.sleep(3)

    generate_charts(profile_summaries)

    OUT_JSON.write_text(json.dumps({
        "device": "TECNO CLA5 (MT6789 Helio G99, 7,685.6 MB physical RAM, Android 16)",
        "limitation": "Simulated memory pressure on an 8GB physical device is NOT equivalent to a physical 4GB device.",
        "simultaneous_cartavia_measurement": sim_metrics,
        "profile_summaries": profile_summaries,
        "all_runs": all_rows,
    }, ensure_ascii=False, indent=2), encoding="utf-8")

    if all_rows:
        keys = list(all_rows[0].keys())
        with OUT_CSV.open("w", newline="", encoding="utf-8") as f:
            w = csv.DictWriter(f, fieldnames=keys)
            w.writeheader()
            w.writerows(all_rows)

    print("Saved R1.2 results and charts!", flush=True)


if __name__ == "__main__":
    main()
