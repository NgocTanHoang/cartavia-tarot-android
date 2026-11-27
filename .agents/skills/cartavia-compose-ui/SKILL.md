---
name: cartavia-compose-ui
description: Enforces CARTAVIA Jetpack Compose UI standards with Material 3 overridden by CartaviaTheme, Nero dark-mode default, Ivory/Pergamena light mode, and reduced-motion/haptic compliance.
---

# CARTAVIA Compose UI Governance (STRICT)

## 1. Theme & Material 3 Override
- Jetpack Compose uses Material 3 foundation, **completely overridden** by `CartaviaTheme`.
- **Default Mode:** Dark mode (`Nero` `#252522` base, `NeroSoft` `#302F2A` elevated surface, `Ivory` `#F5F0E6` ink, `DividerDark` `#45433D`) is the default.
- **Light Mode:** Light mode (`Ivory` `#F5F0E6` / `Pergamena` `#E9DFC9` base, `Nero` `#252522` ink, `DividerLight` `#D6CCB9`) MUST also be supported cleanly.
- **Gold Budget:** `AntiqueGold` (`#B18A4A`) and `GoldLight` (`#D0B77D`) MUST stay <= 5% of total visual area.

## 2. Performance & Forbidden Effects
- **NO** `RenderEffect` blur, heavy glassmorphism, or multi-layered translucent shadows (target smooth 60fps on 4GB RAM Android devices).
- Use flat `0.dp`–`2.dp` surfaces with `1.dp` hairline borders (`DividerDark` / `DividerLight`).

## 3. Motion, Haptics & Accessibility
- **Reduced Motion:** Haptic feedback and card animations MUST respect system `Settings.Global.ANIMATOR_DURATION_SCALE` / reduced-motion settings and user preferences.
- **Typography:** `Cormorant Garamond` for Display/Titles/Card Names; `Be Vietnam Pro` for Vietnamese body, UI controls, and interpretations. Maintain `lineHeight >= fontSize * 1.45` for Vietnamese diacritics.
- **Touch Targets & Semantics:** Minimum `48.dp` touch target on all interactive controls; Vietnamese `contentDescription` on all icons and card art.
