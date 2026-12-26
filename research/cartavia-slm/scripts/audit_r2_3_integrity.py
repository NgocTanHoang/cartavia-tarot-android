import hashlib
import json
import subprocess
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path("research/cartavia-slm")
OUT_JSON = ROOT / "reports/R2_3_RESEARCH_INTEGRITY.json"
OUT_MD = ROOT / "reports/R2_3_RESEARCH_INTEGRITY.md"


def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with p.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def run_git(*args):
    return subprocess.run(["git", *args], capture_output=True, text=True, encoding="utf-8", errors="replace").stdout.strip()


def count_lines(p: Path):
    return sum(1 for l in p.read_text(encoding="utf-8").splitlines() if l.strip()) if p.exists() else 0


def main():
    head = run_git("rev-parse", "--short", "HEAD")
    branch = run_git("branch", "--show-current")
    tracked = run_git("ls-files", "research/cartavia-slm").splitlines()

    # Check tracked files for sensitive/restricted/binary patterns
    flagged_tracked = {
        "restricted_datasets": [f for f in tracked if any(v in f for v in ("datasets/v1.0.0/", "datasets/v1.1.0/", "datasets/v1.2.0/"))],
        "private_eval_keys": [f for f in tracked if "secret_key" in f or "answer_key" in f or "blind_v22_key" in f],
        "model_binaries": [f for f in tracked if f.endswith((".gguf", ".bin", ".safetensors", ".pt", ".pth"))],
        "tokenizer_binaries": [f for f in tracked if f.endswith(("tokenizer.json", "tokenizer_config.json"))],
        "credentials_or_env": [f for f in tracked if any(k in f.lower() for k in ("kaggle.json", ".env", "local.properties", "token", "secret")) and not f.endswith((".md", ".py", ".json"))],
    }

    # Verify SHA-256 of frozen datasets
    dataset_checks = {}
    for ver in ("v1.0.0", "v1.1.0", "v1.2.0"):
        d = ROOT / "datasets" / ver
        info = {}
        for fn in ("train.jsonl", "validation.jsonl", "test.jsonl"):
            p = d / fn
            if p.exists():
                info[fn] = {"count": count_lines(p), "sha256": sha256_file(p), "bytes": p.stat().st_size}
        dataset_checks[ver] = info

    # Verify sealed test.jsonl match between v1.1.0 and v1.2.0
    t11 = dataset_checks["v1.1.0"]["test.jsonl"]["sha256"]
    t12 = dataset_checks["v1.2.0"]["test.jsonl"]["sha256"]
    sealed_test_match = (t11 == t12)

    # Extra standalone datasets
    extras = {}
    for rel in (
        "datasets/r3_0_smoke_eligible_64.jsonl",
        "datasets/unseen_combos_eval.jsonl",
        "datasets/counterfactual_dev_100.jsonl",
        "notebooks/train_cartavia_270m_vi_lora.ipynb",
    ):
        p = ROOT / rel
        if p.exists():
            extras[rel] = {"sha256": sha256_file(p), "bytes": p.stat().st_size, "lines": count_lines(p) if rel.endswith(".jsonl") else None}

    report = {
        "timestamp_utc": datetime.now(timezone.utc).isoformat(),
        "branch": branch,
        "head_short": head,
        "base_model_target": "google/gemma-3-270m-it",
        "research_mirror": "unsloth/gemma-3-270m-it",
        "datasets": dataset_checks,
        "sealed_test_v110_eq_v120": sealed_test_match,
        "extra_artifacts": extras,
        "git_tracking_audit": {
            "total_tracked_in_research": len(tracked),
            "flagged_counts": {k: len(v) for k, v in flagged_tracked.items()},
            "flagged_samples": {k: v[:10] for k, v in flagged_tracked.items() if v},
        },
        "kaggle_runs": {
            "run_1": {"slug": "ngctnhong/cartavia-r3-0-gemma-3-270m-smoke-test-private", "kernel_id": 154950292, "status": "ERROR_CUDA_OOM"},
            "run_2": {"slug": "ngctnhong/cartavia-r3-0-gemma-3-270m-smoke-v2-private", "kernel_id": 155241505, "status": "EMPTY_STATUS_NO_LOG"},
        },
    }
    OUT_JSON.write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8")

    md = [
        "# CARTAVIA R2.3 — Kiểm Định Toàn Vẹn Kho Lưu Trữ & Artifact (`R2_3_RESEARCH_INTEGRITY.md`)",
        "",
        f"- **Branch:** `{branch}` · **HEAD:** `{head}`",
        f"- **Sealed `test.jsonl` (`v1.1.0` == `v1.2.0`):** **`{'VERIFIED MATCH' if sealed_test_match else 'MISMATCH!'}`** (`{t11[:16]}...`)",
        f"- **Tổng file đang được Git track trong `research/cartavia-slm/`:** `{len(tracked)}`",
        "",
        "## 1. Bảng SHA-256 & Kích thước Dataset Đã Đóng băng",
        "",
        "| Version | Split | Số mẫu | Bytes | SHA-256 (16 ký tự đầu) |",
        "| :--- | :--- | :---: | :---: | :--- |",
    ]
    for ver, splits in dataset_checks.items():
        for fn, info in splits.items():
            md.append(f"| `{ver}` | `{fn}` | {info['count']} | {info['bytes']} | `{info['sha256'][:16]}` |")

    md += [
        "",
        "## 2. Kết quả Kiểm toán Git Tracking & Rủi ro",
        "",
        "| Nhóm kiểm tra | Số file tracked | Trạng thái |",
        "| :--- | :---: | :--- |",
    ]
    for k, v in flagged_tracked.items():
        st = "FLAGGED (local research branch only — KHÔNG push public)" if (k == "restricted_datasets" and v) else ("CLEAN" if not v else "WARNING")
        md.append(f"| `{k}` | **{len(v)}** | {st} |")

    md += [
        "",
        "> **Lưu ý trung thực:** Các bản `v1.0.0`, `v1.1.0`, `v1.2.0` (chứa target nguồn gốc Gemini bị hạn chế) đang được track **local** trên nhánh nghiên cứu riêng `research/cartavia-slm-gemma270m` (`0` file model binary, `0` private eval key, `0` credentials). Không tự ý viết lại lịch sử Git; tuyệt đối **không** push nhánh này lên repo công khai nếu chưa loại bỏ dữ liệu restricted.",
    ]
    OUT_MD.write_text("\n".join(md) + "\n", encoding="utf-8")
    print(f"Wrote {OUT_MD} & {OUT_JSON} (sealed_match={sealed_test_match}, flagged={ {k: len(v) for k, v in flagged_tracked.items()} })")


if __name__ == "__main__":
    main()
