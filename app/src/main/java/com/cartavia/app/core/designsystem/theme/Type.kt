package com.cartavia.app.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cartavia.app.R

/**
 * Editorial Display & Title Family: Cormorant Garamond (variable TTF in res/font/, minSdk 26+).
 */
@OptIn(ExperimentalTextApi::class)
val CormorantGaramondFamily = FontFamily(
    Font(
        resId = R.font.cormorant_garamond,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.cormorant_garamond,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.cormorant_garamond,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    )
)

/**
 * Vietnamese Body & UI Family: Be Vietnam Pro (Regular, Medium, SemiBold in res/font/).
 */
val BeVietnamProFamily = FontFamily(
    Font(resId = R.font.be_vietnam_pro_regular, weight = FontWeight.Normal),
    Font(resId = R.font.be_vietnam_pro_medium, weight = FontWeight.Medium),
    Font(resId = R.font.be_vietnam_pro_semibold, weight = FontWeight.SemiBold)
)

@Suppress("DEPRECATION")
private val VietnameseSafePlatformStyle = PlatformTextStyle(includeFontPadding = true)

/**
 * Complete CARTAVIA Typographic Scale (Display Large 36sp down to Caption / labelSmall 11sp).
 * Line heights are tuned >= 1.45x for Vietnamese diacritics (ấ, ệ, ở, ữ, đ).
 */
val CartaviaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 48.sp,
        letterSpacing = 1.5.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    displayMedium = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 44.sp,
        letterSpacing = 1.0.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    displaySmall = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 28.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.5.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    headlineLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.4.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    headlineMedium = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.25.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    headlineSmall = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.2.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    titleLarge = TextStyle(
        fontFamily = CormorantGaramondFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.2.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    titleMedium = TextStyle(
        fontFamily = BeVietnamProFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    titleSmall = TextStyle(
        fontFamily = BeVietnamProFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    bodyLarge = TextStyle(
        fontFamily = BeVietnamProFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.15.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    bodyMedium = TextStyle(
        fontFamily = BeVietnamProFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.2.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    bodySmall = TextStyle(
        fontFamily = BeVietnamProFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.25.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    labelLarge = TextStyle(
        fontFamily = BeVietnamProFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        letterSpacing = 1.2.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    labelMedium = TextStyle(
        fontFamily = BeVietnamProFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 1.0.sp,
        platformStyle = VietnameseSafePlatformStyle
    ),
    labelSmall = TextStyle(
        fontFamily = BeVietnamProFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.0.sp,
        platformStyle = VietnameseSafePlatformStyle
    )
)
