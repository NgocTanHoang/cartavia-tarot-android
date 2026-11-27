package com.cartavia.app.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class CartaviaTokens(
    val spaceXs: Dp = 4.dp,
    val spaceSm: Dp = 8.dp,
    val spaceMd: Dp = 16.dp,
    val spaceLg: Dp = 24.dp,
    val spaceXl: Dp = 32.dp,
    val spaceXxl: Dp = 48.dp,
    val radiusNone: Dp = 0.dp,
    val radiusEditorial: Dp = 4.dp,
    val radiusCard: Dp = 8.dp,
    val borderHairline: Dp = 1.dp,
    val borderAccent: Dp = 1.5.dp,
    val elevationFlat: Dp = 0.dp,
    val elevationSubtle: Dp = 2.dp,
    val minTouchTarget: Dp = 48.dp,
    /** Classic 70x120mm Tarot card aspect ratio (7:12). */
    val tarotCardAspectRatio: Float = 70f / 120f
)

val LocalCartaviaTokens = staticCompositionLocalOf { CartaviaTokens() }
