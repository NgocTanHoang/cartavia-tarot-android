package com.cartavia.app.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Canonical CARTAVIA Color Tokens
val Nero = Color(0xFF252522)
val NeroSoft = Color(0xFF302F2A)
val Pergamena = Color(0xFFE9DFC9)
val Ivory = Color(0xFFF5F0E6)
val Bordeaux = Color(0xFF702F3B)
val BordeauxDeep = Color(0xFF4B202A)
val AntiqueGold = Color(0xFFB18A4A)
val GoldLight = Color(0xFFD0B77D)
val Olive = Color(0xFF747B65)
val MutedStone = Color(0xFF8C887E)
val DividerLight = Color(0xFFD6CCB9)
val DividerDark = Color(0xFF45433D)

val CartaviaDarkColorScheme = darkColorScheme(
    primary = Bordeaux,
    onPrimary = Ivory,
    primaryContainer = BordeauxDeep,
    onPrimaryContainer = Ivory,
    secondary = Olive,
    onSecondary = Ivory,
    secondaryContainer = NeroSoft,
    onSecondaryContainer = Ivory,
    tertiary = GoldLight,
    onTertiary = Nero,
    background = Nero,
    onBackground = Ivory,
    surface = NeroSoft,
    onSurface = Ivory,
    surfaceVariant = NeroSoft,
    onSurfaceVariant = MutedStone,
    surfaceContainerLowest = Nero,
    surfaceContainerLow = Nero,
    surfaceContainer = NeroSoft,
    outline = DividerDark,
    outlineVariant = DividerDark,
    error = Bordeaux,
    onError = Ivory
)

val CartaviaLightColorScheme = lightColorScheme(
    primary = Bordeaux,
    onPrimary = Ivory,
    primaryContainer = BordeauxDeep,
    onPrimaryContainer = Ivory,
    secondary = Olive,
    onSecondary = Ivory,
    secondaryContainer = Pergamena,
    onSecondaryContainer = Nero,
    tertiary = AntiqueGold,
    onTertiary = Nero,
    background = Ivory,
    onBackground = Nero,
    surface = Pergamena,
    onSurface = Nero,
    surfaceVariant = Pergamena,
    onSurfaceVariant = MutedStone,
    surfaceContainerLowest = Ivory,
    surfaceContainerLow = Ivory,
    surfaceContainer = Pergamena,
    outline = DividerLight,
    outlineVariant = DividerLight,
    error = Bordeaux,
    onError = Ivory
)

@Immutable
data class CartaviaExtendedColors(
    val hairlineBorder: Color,
    val goldAccent: Color,
    val sageCalm: Color,
    val crimsonAccent: Color
)

val DarkExtendedColors = CartaviaExtendedColors(
    hairlineBorder = DividerDark,
    goldAccent = GoldLight,
    sageCalm = Olive,
    crimsonAccent = Bordeaux
)

val LightExtendedColors = CartaviaExtendedColors(
    hairlineBorder = DividerLight,
    goldAccent = AntiqueGold,
    sageCalm = Olive,
    crimsonAccent = Bordeaux
)

val LocalCartaviaExtendedColors = staticCompositionLocalOf { DarkExtendedColors }
