# CARTAVIA — Android Screenshot Inventory (G4.10.1)

- **Device:** `TECNO_CLA5` (`192.168.1.3:37805`)
- **Capture script:** `tools/capture_device_screenshots.py`
- **Contact sheets:**
  - `evaluation/ui-review-screenshots/contact_sheet_dark.png`
  - `evaluation/ui-review-screenshots/contact_sheet_light.png`

---

## 1. Captured File Inventory (24 PNGs + 2 Contact Sheets)

### Dark Capture Set (`evaluation/ui-review-screenshots/dark/`)
| File | Intended Screen | Actual Observed Content |
| :--- | :--- | :--- |
| `01_home.png` | Home | `LegalDisclaimerScreen` (Warm Obsidian) |
| `02_collection.png` | Collection | `LegalDisclaimerScreen` (Warm Obsidian) |
| `03_card_detail.png` | Card Detail | `LegalDisclaimerScreen` (Warm Obsidian) |
| `04_spread_selection.png` | Spread Selection | Android Launcher (script tapped outside app / exited) |
| `05_question_input.png` | Question Input | Android Launcher |
| `06_pause_and_breathe.png` | Pause and Breathe | Android Launcher |
| `07_shuffle_and_draw.png` | Shuffle and Draw | Android Launcher |
| `08_card_reveal.png` | Card Reveal | Third-party app splash screen (mis-tap on launcher) |
| `09_reading_result.png` | Reading Result | `QuestionInputScreen` (`The Reading` / `One Card`, Warm Obsidian) |
| `10_journal.png` | Journal | `QuestionInputScreen` (`The Reading` / `One Card`, Warm Obsidian) |
| `11_journal_detail.png` | Journal Detail | `QuestionInputScreen` (`The Reading` / `One Card`, Warm Obsidian) |
| `12_settings.png` | Settings | `SettingsScreen` (Warm Obsidian) |

### Light Capture Set (`evaluation/ui-review-screenshots/light/`)
| File | Intended Screen | Actual Observed Content |
| :--- | :--- | :--- |
| `01_home.png` | Home | `SettingsScreen` (still in Warm Obsidian; light radio button not triggered) |
| `02_collection.png` | Collection | `SettingsScreen` (Warm Obsidian) |
| `03_card_detail.png` | Card Detail | `SettingsScreen` (Warm Obsidian) |
| `04_spread_selection.png` | Spread Selection | `SpreadSelectionScreen` (`Choose Your Spread`, Warm Obsidian) |
| `05_question_input.png` | Question Input | `QuestionInputScreen` (`The Reading` / `One Card`, Warm Obsidian) |
| `06_pause_and_breathe.png` | Pause and Breathe | `QuestionInputScreen` with Vietnamese IME keyboard open |
| `07_shuffle_and_draw.png` | Shuffle and Draw | `QuestionInputScreen` with keyboard & input text (`y`) |
| `08_card_reveal.png` | Card Reveal | `QuestionInputScreen` with keyboard & input text (`yy`) |
| `09_reading_result.png` | Reading Result | `QuestionInputScreen` with keyboard & input text (`yy`) |
| `10_journal.png` | Journal | `QuestionInputScreen` with keyboard & input text (`yy`) |
| `11_journal_detail.png` | Journal Detail | `QuestionInputScreen` with keyboard & input text (`yy`) |
| `12_settings.png` | Settings | `QuestionInputScreen` (`2 / 250`, Warm Obsidian) |

---

## 2. Honest Visual Observations

1. **Automated Navigation Coverage Gap (Pending Manual / UI-Automator Capture):**
   - Because `tools/capture_device_screenshots.py` relied on fixed tap coordinates rather than accessibility/UI-Automator selectors, it did not complete the `LegalDisclaimerScreen` consent flow cleanly on the first pass and did not toggle `Sáng · Florentine Vellum` in `SettingsScreen`.
   - Consequently, **Florentine Vellum (Light theme)** screenshots and several screens (`Home`, `The Collection`, `Card Detail`, `Pause and Breathe`, `Shuffle and Draw`, `Card Reveal`, `Reading Result`, `Journal`, `Journal Detail`) remain **pending verified capture**.
2. **Visible UI Observations on Captured Screens (Warm Obsidian):**
   - **`LegalDisclaimerScreen` (`dark/01_home.png`):** Editorial hierarchy (`CARTAVIA`, *Nguyên tắc trải nghiệm & Miễn trừ trách nhiệm*), `0.dp` flat surfaces, `1.dp` hairline borders, and bordeaux CTA (`Đồng ý & Bắt đầu trải nghiệm`) render cleanly without clipping.
   - **`SettingsScreen` (`dark/12_settings.png`):** Clear radio options (*Tối · Warm Obsidian*, *Sáng · Florentine Vellum*, *Theo hệ thống*), restrained gold active radio indicator, and offline/privacy mode toggles (`Luận giải tiêu chuẩn` / `Luận giải chuyên sâu`) wrap cleanly in Vietnamese.
   - **`SpreadSelectionScreen` (`light/04_spread_selection.png`):** `Choose Your Spread` header, deck toggle (`Bộ Ẩn Chính (22 lá)` / `Toàn bộ (78 lá)`), spread cards with `1.dp` borders, and `CartaviaBottomDock` (`Home`, `The Reading`, `The Collection`, `The Journal`) align properly above gesture navigation insets.
   - **`QuestionInputScreen` (`dark/09_reading_result.png`, `light/06..12`):** Bilingual boundary (*The Reading / One Card* in `Cormorant Garamond`, Vietnamese chips/labels in `Be Vietnam Pro`) is preserved. When the soft keyboard opens (`light/06..11`), the top bar and focus chips remain accessible, and the `"Tiếp tục nghi thức"` CTA sits cleanly below the `0 / 250` text field when the keyboard is dismissed (`light/12`).
