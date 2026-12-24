package com.cartavia.app.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val CardRadius: Dp = 6.dp
val ControlRadius: Dp = 4.dp
val SheetRadius: Dp = 8.dp

@Immutable
data class CartaviaTokens(
    val spaceXs: Dp = 4.dp,
    val spaceSm: Dp = 8.dp,
    val spaceMd: Dp = 16.dp,
    val spaceLg: Dp = 24.dp,
    val spaceXl: Dp = 32.dp,
    val spaceXxl: Dp = 48.dp,
    val radiusNone: Dp = 0.dp,
    val radiusEditorial: Dp = ControlRadius,
    val radiusCard: Dp = CardRadius,
    val radiusSheet: Dp = SheetRadius,
    val borderHairline: Dp = 1.dp,
    val borderAccent: Dp = 1.5.dp,
    val elevationFlat: Dp = 0.dp,
    val elevationSubtle: Dp = 2.dp,
    val minTouchTarget: Dp = 48.dp,
    /** Classic 3:5 Tarot card aspect ratio. */
    val tarotCardAspectRatio: Float = 0.6f
)

val LocalCartaviaTokens = staticCompositionLocalOf { CartaviaTokens() }
