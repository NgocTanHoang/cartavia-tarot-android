import json
import pathlib
import re
import subprocess
import time

ADB_TARGET = "192.168.1.3:37805"
REMOTE_DIR = "/data/local/tmp/cartavia-slm"
MODEL_PATH = f"{REMOTE_DIR}/gemma-3-270m-it-Q4_K_M.gguf"
BENCH_BIN = f"{REMOTE_DIR}/llama-bench"
COMPLETION_BIN = f"{REMOTE_DIR}/llama-completion"
OUT_JSON = pathlib.Path("research/cartavia-slm/reports/R1_ANDROID_BENCHMARK.json")


def run_adb(args, check=True, timeout=90):
    cmd = ["adb", "-s", ADB_TARGET] + args
    res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
    if res.returncode != 0 and "not found" in (res.stderr + res.stdout).lower():
        subprocess.run(["adb", "connect", ADB_TARGET], capture_output=True, timeout=15)
        res = subprocess.run(cmd, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout)
    if check and res.returncode != 0:
        raise RuntimeError(f"ADB failed: {' '.join(cmd)}\n{res.stderr}\n{res.stdout}")
    return res.stdout.strip()


def ensure_adb():
    out = subprocess.run(["adb", "devices"], capture_output=True, text=True).stdout
    if ADB_TARGET not in out or "offline" in out:
        subprocess.run(["adb", "connect", ADB_TARGET], check=True)


def get_device_info():
    props = run_adb([
        "shell",
        "getprop ro.product.model; getprop ro.build.version.release; getprop ro.board.platform; "
        "getprop ro.soc.model; getprop ro.product.cpu.abi; nproc; cat /proc/meminfo | head -n 5"
    ]).splitlines()
    meminfo = {}
    for line in props[6:]:
        if ":" in line:
            k, v = line.split(":", 1)
            meminfo[k.strip()] = v.strip()
    return {
        "model": props[0].strip(),
        "android_version": props[1].strip(),
        "platform": props[2].strip(),
        "soc": props[3].strip(),
        "abi": props[4].strip(),
        "cpu_cores": int(props[5].strip()),
        "meminfo": meminfo,
        "physical_ram_note": "TECNO_CLA5 has ~7,685.6 MB physical RAM (8GB class, Helio G99 MT6789). Physical 4GB RAM device validation remains PENDING."
    }


def get_battery_temp_c():
    out = run_adb(["shell", "dumpsys battery | grep temperature"], check=False)
    m = re.search(r"temperature:\s*(\d+)", out)
    return round(int(m.group(1)) / 10.0, 1) if m else None


def get_thermal_status():
    out = run_adb(["shell", "dumpsys thermalservice | grep -i 'Thermal Status' | head -n 3"], check=False)
    return out.strip() or "unknown"


def measure_cartavia_baseline_pss():
    run_adb(["shell", "am force-stop com.cartavia.app"], check=False)
    time.sleep(1)
    run_adb(["shell", "am start -W -n com.cartavia.app/.MainActivity"], check=False)
    time.sleep(3)
    mem_out = run_adb(["shell", "dumpsys meminfo com.cartavia.app"], check=False)
    m = re.search(r"TOTAL PSS:\s*(\d+)", mem_out)
    pss_kb = int(m.group(1)) if m else None
    run_adb(["shell", "am force-stop com.cartavia.app"], check=False)
    return round(pss_kb / 1024.0, 2) if pss_kb else None


def run_llama_bench_matrix():
    # Profiles A-F: t in [2, 3, 4], n in [80, 120], p in [128, 256], b=64, ub=32, ngl=0, mmap=1
    profiles = [
        ("A", 2, 80),
        ("B", 3, 80),
        ("C", 4, 80),
        ("D", 2, 120),
        ("E", 3, 120),
        ("F", 4, 120),
    ]
    results = []
    for name, threads, n_gen in profiles:
        print(f"Running llama-bench Profile {name} (t={threads}, n={n_gen})...")
        raw = run_adb([
            "shell",
            f"{BENCH_BIN} -m {MODEL_PATH} -p 128,256 -n {n_gen} -t {threads} -b 64 -ub 32 -ngl 0 -lm mmap -r 3 -o json"
        ])
        entries = json.loads(raw)
        pp128 = next((e for e in entries if e["n_prompt"] == 128), None)
        pp256 = next((e for e in entries if e["n_prompt"] == 256), None)
        tg = next((e for e in entries if e["n_gen"] == n_gen), None)
        results.append({
            "profile": name,
            "threads": threads,
            "n_gen": n_gen,
            "ctx": 512,
            "n_batch": 64,
            "n_ubatch": 32,
            "pp128_tok_s": round(pp128["avg_ts"], 2) if pp128 else None,
            "pp128_ms": round(pp128["avg_ns"] / 1e6, 2) if pp128 else None,
            "pp256_tok_s": round(pp256["avg_ts"], 2) if pp256 else None,
            "pp256_ms": round(pp256["avg_ns"] / 1e6, 2) if pp256 else None,
            "tg_tok_s": round(tg["avg_ts"], 2) if tg else None,
            "tg_ms": round(tg["avg_ns"] / 1e6, 2) if tg else None,
            "tg_stddev_tok_s": round(tg["stddev_ts"], 2) if tg else None,
        })
    return results


def parse_llama_completion_timings(stderr_plus_stdout):
    # Extract llama_perf_context_print timings
    load_m = re.search(r"load time\s*=\s*([\d.]+)\s*ms", stderr_plus_stdout)
    pp_m = re.search(r"prompt eval time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*tokens.*?([\d.]+)\s*tokens per second", stderr_plus_stdout)
    eval_m = re.search(r"eval time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*runs.*?([\d.]+)\s*tokens per second", stderr_plus_stdout)
    tot_m = re.search(r"total time\s*=\s*([\d.]+)\s*ms\s*/\s*(\d+)\s*tokens", stderr_plus_stdout)
    return {
        "load_time_ms": float(load_m.group(1)) if load_m else None,
        "prompt_eval_ms": float(pp_m.group(1)) if pp_m else None,
        "prompt_tokens": int(pp_m.group(2)) if pp_m else None,
        "prompt_tok_s": float(pp_m.group(3)) if pp_m else None,
        "gen_eval_ms": float(eval_m.group(1)) if eval_m else None,
        "gen_tokens": int(eval_m.group(2)) if eval_m else None,
        "gen_tok_s": float(eval_m.group(3)) if eval_m else None,
        "total_time_ms": float(tot_m.group(1)) if tot_m else None,
    }


def measure_cold_warm_and_memory(threads=4, n_predict=120):
    prompt = (
        "<start_of_turn>user\n"
        "TASK:VI_SYNTHESIS\nFOCUS:CAREER\nINTENT:DECISION\nEMOTION:UNCERTAIN\nSPREAD:SCA\n"
        "S:Eight of Cups|U|Muốn rời điều không còn phù hợp\n"
        "C:The Moon|U|Thiếu thông tin, hướng đi chưa rõ\n"
        "A:The Hermit|U|Xác định lại giá trị cá nhân\n"
        "THEME:Muốn thay đổi nhưng chưa rõ mục tiêu\nTONE:CALM\nOUTPUT:SHORT_VI_PARAGRAPH\n"
        "Hãy viết một đoạn tổng hợp ngắn bằng tiếng Việt tự nhiên, không đoán định mệnh.<end_of_turn>\n"
        "<start_of_turn>model\n"
    )
    run_adb(["shell", f"cat << 'EOF' > {REMOTE_DIR}/bench_prompt.txt\n{prompt}\nEOF"])

    # Measure memory during a single run by polling smaps_rollup in background on device
    mem_script = (
        f"({COMPLETION_BIN} -m {MODEL_PATH} -c 512 -b 64 -ub 32 -t {threads} -ngl 0 "
        f"-n {n_predict} --ignore-eos --temp 0.2 --no-conversation --no-display-prompt -f {REMOTE_DIR}/bench_prompt.txt "
        f"< /dev/null > {REMOTE_DIR}/run_out.txt 2> {REMOTE_DIR}/run_err.txt) & "
        "PID=$!; MAX_PSS=0; MAX_RSS=0; "
        "while kill -0 $PID 2>/dev/null; do "
        "  if [ -r /proc/$PID/smaps_rollup ]; then "
        "    PSS=$(awk '/^Pss:/{print $2}' /proc/$PID/smaps_rollup); "
        "    RSS=$(awk '/^Rss:/{print $2}' /proc/$PID/smaps_rollup); "
        "    [ -n \"$PSS\" ] && [ \"$PSS\" -gt \"$MAX_PSS\" ] && MAX_PSS=$PSS; "
        "    [ -n \"$RSS\" ] && [ \"$RSS\" -gt \"$MAX_RSS\" ] && MAX_RSS=$RSS; "
        "  fi; "
        "  sleep 0.05; "
        "done; "
        "wait $PID; "
        "echo PEAK_PSS_KB=$MAX_PSS PEAK_RSS_KB=$MAX_RSS"
    )

    # Cold-ish run (first after llama-bench or fresh process) & Warm run
    cold_mem_out = run_adb(["shell", mem_script])
    cold_err = run_adb(["shell", f"cat {REMOTE_DIR}/run_err.txt"])
    cold_timings = parse_llama_completion_timings(cold_err)

    warm_mem_out = run_adb(["shell", mem_script])
    warm_err = run_adb(["shell", f"cat {REMOTE_DIR}/run_err.txt"])
    warm_timings = parse_llama_completion_timings(warm_err)

    def parse_mem(s):
        pm = re.search(r"PEAK_PSS_KB=(\d+)", s)
        rm = re.search(r"PEAK_RSS_KB=(\d+)", s)
        return {
            "peak_pss_mb": round(int(pm.group(1)) / 1024.0, 2) if pm and int(pm.group(1)) > 0 else None,
            "peak_rss_mb": round(int(rm.group(1)) / 1024.0, 2) if rm and int(rm.group(1)) > 0 else None,
        }

    return {
        "cold_run": {**cold_timings, **parse_mem(cold_mem_out)},
        "warm_run": {**warm_timings, **parse_mem(warm_mem_out)},
    }


def run_sustained_20(threads=4, n_predict=120):
    runs = []
    start_temp = get_battery_temp_c()
    for i in range(1, 21):
        out = run_adb([
            "shell",
            f"{COMPLETION_BIN} -m {MODEL_PATH} -c 512 -b 64 -ub 32 -t {threads} -ngl 0 "
            f"-n {n_predict} --ignore-eos --temp 0.2 --no-conversation --no-display-prompt -f {REMOTE_DIR}/bench_prompt.txt < /dev/null 2>&1"
        ])
        t = parse_llama_completion_timings(out)
        t["run_index"] = i
        if i in (1, 5, 10, 15, 20):
            t["battery_temp_c"] = get_battery_temp_c()
        runs.append(t)
        print(f"  Sustained run {i}/20: gen={t['gen_tok_s']} tok/s, total={t['total_time_ms']} ms")
    end_temp = get_battery_temp_c()
    gen_speeds = [r["gen_tok_s"] for r in runs if r["gen_tok_s"] is not None]
    first5 = sum(gen_speeds[:5]) / len(gen_speeds[:5])
    last5 = sum(gen_speeds[-5:]) / len(gen_speeds[-5:])
    degradation_pct = round(((first5 - last5) / first5) * 100.0, 2) if first5 else None
    return {
        "threads": threads,
        "n_predict": n_predict,
        "start_temp_c": start_temp,
        "end_temp_c": end_temp,
        "thermal_status": get_thermal_status(),
        "first_5_avg_tok_s": round(first5, 2),
        "last_5_avg_tok_s": round(last5, 2),
        "degradation_pct": degradation_pct,
        "runs": runs,
    }


def main():
    ensure_adb()
    print("Collecting device telemetry...")
    device = get_device_info()
    print("Measuring CARTAVIA baseline app PSS...")
    baseline_app_pss_mb = measure_cartavia_baseline_pss()
    print("Baseline CARTAVIA PSS:", baseline_app_pss_mb, "MB")

    print("Running Profiles A-F matrix...")
    matrix = run_llama_bench_matrix()

    print("Measuring cold/warm load & standalone runtime PSS...")
    cold_warm = measure_cold_warm_and_memory(threads=4, n_predict=120)

    print("Running 20-inference sustained thermal test (t=4, n=120)...")
    sustained = run_sustained_20(threads=4, n_predict=120)

    standalone_pss = cold_warm["warm_run"].get("peak_pss_mb") or cold_warm["cold_run"].get("peak_pss_mb")
    estimated_combined_pss = (
        round(baseline_app_pss_mb + standalone_pss, 2)
        if baseline_app_pss_mb is not None and standalone_pss is not None
        else None
    )

    report = {
        "device": device,
        "runtime": {
            "engine": "llama.cpp",
            "commit": "5090ef2882aa8c665218b633b840ef48afd186c0",
            "ndk": "27.2.12479018",
            "clang": "18.0.3",
            "cmake": "3.22.1",
            "abi": "arm64-v8a",
            "flags": "-march=armv8.2-a+dotprod+fp16 -O3 -DANDROID_PLATFORM=android-26 -DANDROID_STL=c++_static -DBUILD_SHARED_LIBS=OFF -DGGML_OPENMP=OFF -DGGML_VULKAN=OFF",
            "llama_bench_bytes": 6558864,
            "llama_completion_bytes": 8946632,
        },
        "model": {
            "name": "gemma-3-270m-it-Q4_K_M.gguf",
            "size_bytes": 253115424,
            "ctx": 512,
            "n_batch": 64,
            "n_ubatch": 32,
            "gpu_layers": 0,
            "use_mmap": True,
            "use_mlock": False,
        },
        "memory_summary": {
            "cartavia_baseline_app_pss_mb": baseline_app_pss_mb,
            "standalone_slm_peak_pss_mb": standalone_pss,
            "standalone_slm_peak_rss_mb": cold_warm["warm_run"].get("peak_rss_mb"),
            "estimated_combined_app_plus_slm_pss_mb": estimated_combined_pss,
            "note": "Combined PSS is an additive estimate (baseline app PSS + standalone SLM Peak PSS); actual integrated JNI PSS may differ slightly due to shared mmap pages."
        },
        "profiles_a_to_f": matrix,
        "cold_vs_warm": cold_warm,
        "sustained_20_runs": sustained,
    }
    OUT_JSON.parent.mkdir(parents=True, exist_ok=True)
    OUT_JSON.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print("Saved benchmark report to", OUT_JSON)


if __name__ == "__main__":
    main()
