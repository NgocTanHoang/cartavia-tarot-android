package com.cartavia.app.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Legacy Canonical Color Constants (retained for existing references & artwork tokens)
val Nero = Color(0xFF1C1B19)
val NeroSoft = Color(0xFF272522)
val NeroElevated = Color(0xFF33302B)
val Pergamena = Color(0xFFE6DEC8)
val Ivory = Color(0xFFF4EFE6)
val Bordeaux = Color(0xFF7A3341)
val BordeauxDeep = Color(0xFF4B202A)
val AntiqueGold = Color(0xFF8C6628)
val GoldLight = Color(0xFFE2C88B)
val Olive = Color(0xFF747B65)
val MutedStone = Color(0xFF8C887E)
val StoneLight = Color(0xFFC4BEB2)
val MutedStoneAccessible = Color(0xFF524E46)
val DividerLight = Color(0xFFCFC5B2)
val DividerDark = Color(0xFF3E3B35)

// Dark Theme: Warm Obsidian
val WarmObsidian = Color(0xFF1C1B19)
val SmokedUmber = Color(0xFF272522)
val WarmSlate = Color(0xFF33302B)
val SoftWarmIvory = Color(0xFFF4EFE6)
val BrightAlabaster = Color(0xFFC4BEB2)
val ChampagneGold = Color(0xFFE2C88B)
val DarkBorderSubtle = Color(0xFF3E3B35)
val WarmBordeaux = Color(0xFF7A3341)

// Light Theme: Florentine Vellum
val FlorentineVellum = Color(0xFFF2ECE1)
val AgedPergamena = Color(0xFFE6DEC8)
val SoftIvoryHighlight = Color(0xFFFAF6EE)
val EngravingInk = Color(0xFF1E1D1B)
val RichSepiaInk = Color(0xFF524E46)
val BurnishedBronzeGold = Color(0xFF8C6628)
val LightBorderSubtle = Color(0xFFCFC5B2)
val DeepBordeauxInk = Color(0xFF6B2735)

val CartaviaDarkColorScheme = darkColorScheme(
    primary = WarmBordeaux,
    onPrimary = SoftWarmIvory,
    primaryContainer = BordeauxDeep,
    onPrimaryContainer = SoftWarmIvory,
    secondary = Olive,
    onSecondary = SoftWarmIvory,
    secondaryContainer = SmokedUmber,
    onSecondaryContainer = SoftWarmIvory,
    tertiary = ChampagneGold,
    onTertiary = WarmObsidian,
    background = WarmObsidian,
    onBackground = SoftWarmIvory,
    surface = SmokedUmber,
    onSurface = SoftWarmIvory,
    surfaceVariant = SmokedUmber,
    onSurfaceVariant = BrightAlabaster,
    surfaceContainerLowest = WarmObsidian,
    surfaceContainerLow = WarmObsidian,
    surfaceContainer = SmokedUmber,
    surfaceContainerHigh = WarmSlate,
    outline = DarkBorderSubtle,
    outlineVariant = DarkBorderSubtle,
    error = WarmBordeaux,
    onError = SoftWarmIvory
)

val CartaviaLightColorScheme = lightColorScheme(
    primary = DeepBordeauxInk,
    onPrimary = SoftIvoryHighlight,
    primaryContainer = BordeauxDeep,
    onPrimaryContainer = SoftIvoryHighlight,
    secondary = Olive,
    onSecondary = SoftIvoryHighlight,
    secondaryContainer = AgedPergamena,
    onSecondaryContainer = EngravingInk,
    tertiary = BurnishedBronzeGold,
    onTertiary = SoftIvoryHighlight,
    background = FlorentineVellum,
    onBackground = EngravingInk,
    surface = AgedPergamena,
    onSurface = EngravingInk,
    surfaceVariant = AgedPergamena,
    onSurfaceVariant = RichSepiaInk,
    surfaceContainerLowest = FlorentineVellum,
    surfaceContainerLow = FlorentineVellum,
    surfaceContainer = AgedPergamena,
    surfaceContainerHigh = SoftIvoryHighlight,
    outline = LightBorderSubtle,
    outlineVariant = LightBorderSubtle,
    error = DeepBordeauxInk,
    onError = SoftIvoryHighlight
)

@Immutable
data class CartaviaExtendedColors(
    val hairlineBorder: Color,
    val goldAccent: Color,
    val ornamentAccent: Color,
    val sageCalm: Color,
    val crimsonAccent: Color,
    val surfaceElevated: Color,
    val surfaceEditorialInset: Color,
    val onEditorialInset: Color,
    val actionPressed: Color,
    val isDark: Boolean
)

val DarkExtendedColors = CartaviaExtendedColors(
    hairlineBorder = DarkBorderSubtle,
    goldAccent = ChampagneGold,
    ornamentAccent = ChampagneGold,
    sageCalm = Olive,
    crimsonAccent = WarmBordeaux,
    surfaceElevated = WarmSlate,
    surfaceEditorialInset = AgedPergamena,
    onEditorialInset = EngravingInk,
    actionPressed = BordeauxDeep,
    isDark = true
)

val LightExtendedColors = CartaviaExtendedColors(
    hairlineBorder = LightBorderSubtle,
    goldAccent = BurnishedBronzeGold,
    ornamentAccent = BurnishedBronzeGold,
    sageCalm = Olive,
    crimsonAccent = DeepBordeauxInk,
    surfaceElevated = SoftIvoryHighlight,
    surfaceEditorialInset = AgedPergamena,
    onEditorialInset = EngravingInk,
    actionPressed = BordeauxDeep,
    isDark = false
)

val LocalCartaviaExtendedColors = staticCompositionLocalOf { DarkExtendedColors }
val LocalCartaviaColors = LocalCartaviaExtendedColors
