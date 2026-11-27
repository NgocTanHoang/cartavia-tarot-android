package com.cartavia.app.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

object CartaviaTheme {
    val tokens: CartaviaTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalCartaviaTokens.current

    val extendedColors: CartaviaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCartaviaExtendedColors.current
}

/**
 * CARTAVIA editorial theme overriding Material 3.
 * Dark mode (Nero base) is the default per brand governance;
 * Light mode (Ivory / Pergamena base) is also supported.
 */
@Composable
fun CartaviaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) CartaviaDarkColorScheme else CartaviaLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val tokens = CartaviaTokens()

    CompositionLocalProvider(
        LocalCartaviaTokens provides tokens,
        LocalCartaviaExtendedColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CartaviaTypography,
            content = content
        )
    }
}
