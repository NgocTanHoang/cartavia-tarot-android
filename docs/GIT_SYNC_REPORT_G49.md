# CARTAVIA — Git & Repository Synchronization Report (G4.9.1)

- **Current Local HEAD:** `443f2fa` (`assets: add batch b queen drafts and per-suit contact sheets`)
- **Remote HEAD (`origin/main`):** `f2390e5` (`chore: merge initial GitHub repository commit`)
- **Remote URL:** `https://github.com/NgocTanHoang/cartavia-tarot-android.git`
- **Branch Tracking:** `main` ahead of `origin/main` by `11` commits (trước các commit mới của G4.9).

---

## 1. Unpushed Local Commits (`origin/main..HEAD` trước G4.9)

1. `443f2fa` — `assets: add batch b queen drafts and per-suit contact sheets`
2. `4a294db` — `feat: upgrade narrative composer to v2.2 with diversity tests`
3. `8cffcb2` — `feat: expand tarot knowledge graph and enforce approval gate`
4. `ee7b046` — `fix: improve vietnamese nlp classification and holdout eval`
5. `49dff0d` — `chore: commit CartaviaApplication and MainActivity lifecycle updates`
6. `1a3b9d7` — `docs: synchronize post-G4 architecture, evaluation and benchmark reports`
7. `23a1f2a` — `test: add 360-case evaluation suite and regression tests`
8. `0836609` — `feat: implement vietnamese nlp, knowledge graph, enhanced offline engine and updated routing`
9. `5bb48e5` — `feat: complete journal, settings, dual theme and navigation updates`
10. `be4ad04` — `assets: complete major arcana artwork and minor arcana production pipeline`
11. `0ddfc88` — `chore: stabilize repository, gitignore and freeze experimental local SLM`

---

## 2. Xác minh Độ an toàn & Bảo mật Repository

- **Tổng số file đang được Git theo dõi (`git ls-files`):** `319` files.
- **Kiểm tra file nhạy cảm/binary bị track nhầm (`.keystore`, `.jks`, `.litertlm`, `.gguf`, `.onnx`, `.safetensors`, `local.properties`):** `0` files.
- **Quét mẫu API key (`AIzaSy...`) trong toàn bộ 319 file được track:** `0` matches.
- **Phát hiện & Khắc phục ở G4.9.1 (`app/build.gradle.kts`):** `local.properties` trên máy dev có khai báo `GEMINI_API_KEY`; trước G4.9, `defaultConfig` truyền giá trị này vào `BuildConfig.GEMINI_API_KEY` cho cả `debug` và `release`. Đã sửa bằng cách chuyển `GEMINI_API_KEY` vào riêng `buildTypes.debug` và khóa cứng `BuildConfig.GEMINI_API_KEY = ""` trong `buildTypes.release`.

---

## 3. Các file bị loại trừ khỏi Git (`.gitignore`)

- Gradle/IDE/build artifacts: `.gradle/`, `.kotlin/`, `/build/`, `/app/build/`, `*.iml`, `/.idea/`
- Secrets & signing: `local.properties`, `.env`, `*.jks`, `*.keystore`, `google-services.json`, `app-release-bench-signed.apk`
- Draft artwork & model binaries: `branding/tarot-deck/drafts/`, `branding/tarot-deck/approved/`, `*.litertlm`, `*.gguf`, `*.safetensors`, `*.onnx`, `models_cache/`
- Local tooling dependencies: `**/node_modules/`, `node_modules/`

---

## 4. Lệnh Push Khuyến nghị (Chỉ chạy khi được người dùng cho phép)

```bash
git push origin main
```

*(Lưu ý: Không dùng `--force`, không viết lại lịch sử `origin/main`.)*
