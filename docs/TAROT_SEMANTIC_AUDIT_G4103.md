# CARTAVIA — Tarot 78-Card Semantic Audit Report (G4.10.3)

- **Phạm vi:** Kiểm toán toàn bộ **78/78 lá bài** (`22` Major Arcana + `56` Minor Arcana) trong [tarot_cards_vi.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/assets/tarot/tarot_cards_vi.json) và đồng bộ đồ thị tri thức tại [card_relationships.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/app/src/main/assets/tarot/card_relationships.json).
- **Dữ liệu đối chiếu chi tiết:** [SEMANTIC_CORRECTIONS_G4103.json](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/evaluation/reports/SEMANTIC_CORRECTIONS_G4103.json)
- **Chuẩn tham chiếu:** Truyền thống biểu tượng Rider-Waite-Smith kết hợp định hướng chiêm nghiệm tâm lý phi định mệnh của CARTAVIA (bảo toàn 100% ID, cấu trúc JSON và danh sách `do_not_apply_when`).

---

## 1. Thống kê tổng quan
- **Tổng số lá đã kiểm tra:** `78/78`
- **Tổng số lá đã chỉnh sửa:** `78` (`56` Minor Arcana viết mới toàn diện theo từng lá & bộ bài; `22` Major Arcana sửa lỗi trường cụ thể)
- **Tổng số mục chiều (`upright`/`reversed`) đã sửa:** `113` (`56 × 2 = 112` Minor Arcana + `major_09.upright`)
- **Ánh xạ concept trong Knowledge Graph đã cập nhật:** `63` lá (`56` Minor + `7` Major)
- **Kiểm toán `audit_knowledge_base.py` sau chỉnh sửa:** `invalid_kg_refs = 0`, `missing_metadata = 0`, `unapproved_in_prod = 0`.

---

## 2. Lỗi khuôn mẫu theo số thứ tự (Rank-Template Errors) đã phát hiện & xử lý

Toàn bộ `56` lá Minor Arcana trước đây được sinh tự động từ `tools/generate_78_cards_vi.py` bằng khuôn cố định theo số thứ tự (`rank`), dẫn đến sai lệch nghiêm trọng nghĩa truyền thống giữa các bộ:

| Số thứ tự | Lỗi khuôn mẫu trước G4.10.3 | Sửa theo bản sắc từng bộ trong G4.10.3 |
|---|---|---|
| **3 (Three)** | Cả 4 bộ dùng chung `"Sự mở rộng hợp tác"` và `valence.upright = +0.7` | `wands_03`: Mở rộng tầm nhìn/tiên liệu (`+0.7`) · `cups_03`: Tình bạn/chung vui (`+0.85`) · `swords_03`: Đau lòng/sự thật khó nghe (`-0.7`) · `pentacles_03`: Hợp tác chuyên môn/tay nghề (`+0.8`) |
| **5 (Five)** | Cả 4 bộ dùng chung `"Những va chạm thử thách"` (`-0.4`) | `wands_05`: Va chạm quan điểm (`-0.3`) · `cups_05`: Tiếc nuối/mất mát (`-0.5`) · `swords_05`: Thắng thua vô ích (`-0.5`) · `pentacles_05`: Thiếu hụt/cô đơn (`-0.6`) |
| **9 (Nine)** | Cả 4 bộ dùng chung `"Sự chín muồi cận kề"` (`+0.5`) | `wands_09`: Sức bền/cảnh giác chặng cuối (`+0.2`) · `cups_09`: Hài lòng/đủ đầy (`+0.85`) · `swords_09`: Lo âu/mất ngủ (`-0.7`) · `pentacles_09`: Độc lập/tự chủ (`+0.85`) |
| **10 (Ten)** | Cả 4 bộ dùng chung `"Điểm hoàn tất chu kỳ"` (`+0.4`) | `wands_10`: Quá tải/ôm đồm (`-0.4`) · `cups_10`: Hòa hợp gia đình (`+0.95`) · `swords_10`: Kết thúc đau đớn/kiệt sức (`-0.8`) · `pentacles_10`: Nền tảng gia đình/di sản (`+0.9`) |
| **Court Cards** | 4 bộ dùng chung một mẫu Page/Knight/Queen/King | Tách biệt rõ 16 vai trò theo nguyên tố (Lửa: tò mò/nhiệt huyết/tự tin/tầm nhìn; Nước: nhạy cảm/lãng mạn/thấu cảm/điềm tĩnh; Khí: quan sát/quyết đoán/ranh giới/kỷ luật; Đất: học việc/kiên trì/chăm lo/quản trị). |

Ngoài ra đã loại bỏ hoàn toàn nhãn bộ bài dịch thô (`"Gậy"`, `"Tiền"`, `"Cốc"`, `"Kiếm"` ở `keywords.upright[0]`, `"Quá tải / Chững nhịp / Cần lắng nghe"` lặp 56 lần ở `keywords.reversed`, và các cụm `"chủ đề gậy và quá tải"`, `"qua tiền"`, `"năng lượng fire/water/air/earth"`).

---

## 3. Chỉnh sửa trọng tâm ở Major Arcana & Knowledge Graph
- **`major_00` (`The Fool`):** Sửa `position_nuances.present` từ `"khởi đầu mới và do dự"` → `"khởi đầu mới và sự tò mò trải nghiệm"`.
- **`major_09` (`The Hermit`):** Sửa câu mâu thuẫn `"để ở một mình... giữa hai người"` trong `upright.love`, và bỏ `"cô lập"` khỏi `position_nuances.present` (chiều Upright).
- **`major_00..21` `domains.wellbeing`:** Thay 22 câu chứa từ tiếng Anh `"năng lượng air/water/earth/fire"` bằng tiếng Việt tự nhiên phù hợp từng nguyên tố.
- **Knowledge Graph (`card_relationships.json`):** Sửa lỗi ánh xạ concept trên 63 lá (ví dụ: cấp lại `CREATIVE_SPARK` cho Wands Upright thay vì Wands Reversed, sửa `swords_03` khỏi `BEGINNING`, sửa `major_21` thêm `COMPLETION`, sửa `cups_07`/`cups_08`/`pentacles_05`/`wands_08` khỏi `STABILITY`).
- **Bảo vệ chống ghi đè:** Thêm cờ bảo vệ `--force-overwrite-curated` vào [generate_78_cards_vi.py](file:///d:/01_Projects_And_Code/Web_And_App_Projects/Test_appAndroid/Tarot_app/tools/generate_78_cards_vi.py) để các lần chạy script sinh dữ liệu sau này không thể vô tình ghi đè `tarot_cards_vi.json` (`2.3.0`).
