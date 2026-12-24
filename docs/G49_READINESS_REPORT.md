# CARTAVIA — Gate G4.9 Readiness Report

- **Phiên bản:** `0.4.9-internal-beta` (`versionCode = 2`, `applicationId = com.cartavia.app`)
- **Đánh giá Kỹ thuật:** `IMPLEMENTED` / `TESTED` / `INTERNAL_BETA_READY`
- **Đánh giá Phát hành Công khai:** **CHƯA ĐẠT `RELEASE_CANDIDATE_READY`** (còn 4 cổng duyệt/kiểm chứng ngoài mã nguồn bên dưới)

---

## 1. Bảng Trạng thái theo Nhãn Chuẩn

| Hạng mục | Trạng thái | Bằng chứng thực tế |
|---|---|---|
| Git & Release Secret Hardening (`G4.9.1`) | `IMPLEMENTED` · `TESTED` | `0` `AIzaSy` trong Release APK/AAB DEX; `BuildConfig.GEMINI_API_KEY = ""` trong `release` |
| Local Review Studio (`G4.9.2`, `G4.9.4`, `G4.9.5`) | `IMPLEMENTED` · `TESTED` | `node tools/cartavia-review-studio/server.mjs` (`78` cards, `343` editorial entries, `36` blind scenarios, `key_leaked=False`); `--dry-run` promotion CLIs |
| Procedural Artwork PoC (`G4.9.3`) | `IMPLEMENTED` · `TESTED` | 3 lá PoC (`wands_01`, `swords_03`, `pentacles_08`) + phân loại 48 lá `PROMPT_READY`; kết luận không nhân rộng thuần thủ tục |
| End-to-End UX Audit (`G4.9.6`) | `IMPLEMENTED` · `TESTED` | Kiểm toán 14 màn hình; sửa inset `CrisisSupportScreen`; `UxAuditResponsiveVerificationTest` (`320–600dp`, `1.0x–2.0x`) |
| Release-Equivalent Benchmark (`G4.9.7`) | `TESTED` (8GB) / `BLOCKED_DEVICE_UNAVAILABLE` (4GB) | `TECNO_CLA5` R8: Cold `289.2 ms`, Startup PSS `34.58 MB`, Post PSS `60.63 MB`, Jank `0.11%` (`1/932` frames), `NO_SLM_LOADED` |
| Artwork Coverage (`78/78`) | `PENDING_ARTWORK_REVIEW` | `22/78 APPROVED`, `8/78 GENERATED_PENDING_REVIEW`, `48/78 PROMPT_READY` |
| Staging Editorial Corpus (`343` entries) | `PENDING_EDITORIAL_REVIEW` | `186` fragments, `56` relationships, `24` prompts, `24` actions, `53` transitions chờ duyệt |
| Blind Human Evaluation (`36` scenarios) | `PENDING_HUMAN_REVIEW` | Bộ dữ liệu thật từ Kotlin engine đã xuất; chưa có điểm chấm từ reviewer |
| Internal Beta Documentation (`G4.9.8`) | `INTERNAL_BETA_READY` | Đủ 6 tài liệu Beta + checklist bảo mật, Room v4, `allowBackup=false`, ký phát hành nội bộ |

---

## 2. Mẫu Phản hồi Người thử nghiệm (Không thu thập dữ liệu Journal mặc định)

```markdown
- Device model:
- Android version:
- RAM:
- Theme:
- Reproduction steps:
- Expected behavior:
- Actual behavior:
- Screenshot availability:
- Severity:
- Interpretation quality feedback:
```
