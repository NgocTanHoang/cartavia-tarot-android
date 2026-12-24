package com.cartavia.app.core.designsystem.component

import android.graphics.BitmapFactory
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.cartavia.app.core.designsystem.theme.AgedPergamena
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.CormorantGaramondFamily
import com.cartavia.app.core.designsystem.theme.DarkBorderSubtle
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.Nero
import com.cartavia.app.core.designsystem.theme.Pergamena
import com.cartavia.app.core.designsystem.theme.SmokedUmber

@Composable
fun TarotCardFrame(
    romanNumeral: String?,
    titleEn: String,
    assetPath: String,
    modifier: Modifier = Modifier,
    isReversed: Boolean = false,
    useThumbnailBudget: Boolean = true,
    isSelected: Boolean = false,
    isHighlighted: Boolean = false,
    slotIndex: Int? = null
) {
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors
    val context = LocalContext.current
    val density = LocalDensity.current

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val artworkRotation by animateFloatAsState(
        targetValue = if (isReversed) 180f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 420),
        label = "tarot_artwork_rotation"
    )

    val isAccentBorder = isSelected || isHighlighted
    val borderColor = if (isAccentBorder) {
        extended.ornamentAccent
    } else {
        extended.hairlineBorder
    }

    val useDeterministicSyncDecode = LocalInspectionMode.current ||
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    val sampleSize = if (useThumbnailBudget) 2 else 1
    val decodedBitmap: ImageBitmap? = remember(assetPath, sampleSize, useDeterministicSyncDecode) {
        if (!useDeterministicSyncDecode) {
            null
        } else {
            runCatching {
                context.assets.open(assetPath).use { stream ->
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                    }
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    val outerTag = if (slotIndex != null) "tag_outer_gold_border_$slotIndex" else "tag_outer_gold_border"
    val romanTag = if (slotIndex != null) "tag_roman_numeral_$slotIndex" else "tag_roman_numeral"
    val archTag = if (slotIndex != null) "tag_card_arch_$slotIndex" else "tag_card_arch"
    val dividerTag = if (slotIndex != null) "tag_gold_divider_$slotIndex" else "tag_gold_divider"
    val titleTag = if (slotIndex != null) "tag_card_title_$slotIndex" else "tag_card_title"

    val isDarkSurface = extended.isDark
    val cardMatColor = if (isDarkSurface) SmokedUmber else AgedPergamena

    Surface(
        modifier = modifier
            .aspectRatio(tokens.tarotCardAspectRatio)
            .testTag(outerTag),
        shape = RoundedCornerShape(tokens.radiusCard),
        color = cardMatColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(
            width = if (isAccentBorder) tokens.borderAccent else tokens.borderHairline,
            color = borderColor
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isDarkSurface) {
                        Modifier
                            .padding(2.dp)
                            .border(
                                width = 0.75.dp,
                                color = DarkBorderSubtle.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(tokens.radiusEditorial)
                            )
                    } else {
                        Modifier
                    }
                )
        ) {
            val cardWidth = maxWidth
            val isMicro = cardWidth < 80.dp
            val isCompact = cardWidth < 120.dp

            // Adaptive typography scaling (15.sp down to 10.5.sp) normalized for fontScale
            val rawTitleSp = when {
                cardWidth < 86.dp -> 10.5f
                cardWidth < 110.dp -> 11.5f
                cardWidth < 150.dp -> 13.5f
                else -> 15.0f
            }
            val effectiveFontScale = density.fontScale.coerceAtLeast(1f)
            val initialTitleSp = if (isCompact && effectiveFontScale > 1.05f) {
                (rawTitleSp / effectiveFontScale).coerceAtLeast(8.0f)
            } else {
                rawTitleSp
            }
            var fittedTitleSpValue by remember(titleEn, initialTitleSp, cardWidth) {
                mutableFloatStateOf(initialTitleSp)
            }
            val scaledTitleSp = fittedTitleSpValue.sp
            val titleLineHeightSp = (fittedTitleSpValue * 1.25f).sp
            val romanSp = if (isMicro) 7.5.sp else if (isCompact) 9.sp else 10.5.sp
            val innerPadH = if (isMicro) 3.dp else if (isCompact) 5.dp else 8.dp
            val innerPadV = if (isMicro) 2.dp else if (isCompact) 3.dp else 5.dp
            val archShape = RoundedCornerShape(
                topStart = CornerSize(46),
                topEnd = CornerSize(46),
                bottomEnd = CornerSize(2.dp),
                bottomStart = CornerSize(2.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = innerPadH, vertical = innerPadV),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (!romanNumeral.isNullOrBlank()) {
                    Text(
                        text = romanNumeral,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = CormorantGaramondFamily,
                            fontSize = romanSp,
                            lineHeight = (romanSp.value * 1.15f).sp,
                            letterSpacing = (romanSp.value * 0.12f).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag(romanTag)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = if (isMicro) 1.5.dp else 3.dp)
                        .clip(archShape)
                        .background(Ivory)
                        .testTag(archTag),
                    contentAlignment = Alignment.Center
                ) {
                    val artworkAlignment = if (isReversed) Alignment.BottomCenter else Alignment.TopCenter
                    if (useDeterministicSyncDecode) {
                        if (decodedBitmap != null) {
                            Image(
                                bitmap = decodedBitmap,
                                contentDescription = titleEn,
                                contentScale = ContentScale.Crop,
                                alignment = artworkAlignment,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        rotationZ = artworkRotation
                                    }
                            )
                        } else {
                            RenaissanceCardPlaceholder(
                                goldColor = extended.goldAccent,
                                frameColor = extended.hairlineBorder,
                                modifier = Modifier.graphicsLayer { rotationZ = artworkRotation }
                            )
                        }
                    } else {
                        val targetSize = if (useThumbnailBudget) Size(240, 400) else Size(720, 1200)
                        val imageRequest = remember(context, assetPath, targetSize) {
                            ImageRequest.Builder(context)
                                .data("file:///android_asset/$assetPath")
                                .size(targetSize)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .crossfade(false)
                                .build()
                        }
                        SubcomposeAsyncImage(
                            model = imageRequest,
                            contentDescription = titleEn,
                            contentScale = ContentScale.Crop,
                            alignment = artworkAlignment,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = artworkRotation
                                },
                            loading = {
                                RenaissanceCardPlaceholder(
                                    goldColor = extended.goldAccent,
                                    frameColor = extended.hairlineBorder,
                                    modifier = Modifier.graphicsLayer { rotationZ = artworkRotation }
                                )
                            },
                            error = {
                                RenaissanceCardPlaceholder(
                                    goldColor = extended.goldAccent,
                                    frameColor = extended.hairlineBorder,
                                    modifier = Modifier.graphicsLayer { rotationZ = artworkRotation }
                                )
                            }
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(dividerTag),
                    thickness = tokens.borderHairline,
                    color = extended.hairlineBorder
                )

                Spacer(modifier = Modifier.height(if (isMicro) 1.dp else 2.dp))

                Text(
                    text = titleEn,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = CormorantGaramondFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = scaledTitleSp,
                        lineHeight = titleLineHeightSp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { result ->
                        if (result.hasVisualOverflow && fittedTitleSpValue > 7.5f) {
                            fittedTitleSpValue = (fittedTitleSpValue - 0.5f).coerceAtLeast(7.5f)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(titleTag)
                )
            }
        }
    }
}

@Composable
private fun RenaissanceCardPlaceholder(
    goldColor: Color,
    frameColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        val archPath = Path().apply {
            moveTo(w * 0.16f, h * 0.86f)
            lineTo(w * 0.16f, h * 0.34f)
            cubicTo(
                w * 0.16f, h * 0.14f,
                w * 0.84f, h * 0.14f,
                w * 0.84f, h * 0.34f
            )
            lineTo(w * 0.84f, h * 0.86f)
            close()
        }
        drawPath(
            path = archPath,
            color = frameColor.copy(alpha = 0.5f),
            style = Stroke(width = 1.dp.toPx())
        )

        val dw = w * 0.22f
        val dh = h * 0.18f
        val diamond = Path().apply {
            moveTo(cx, cy - dh)
            lineTo(cx + dw, cy)
            lineTo(cx, cy + dh)
            lineTo(cx - dw, cy)
            close()
        }
        drawPath(
            path = diamond,
            color = goldColor.copy(alpha = 0.85f),
            style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Miter)
        )
        drawLine(
            color = goldColor.copy(alpha = 0.65f),
            start = Offset(cx, cy - dh),
            end = Offset(cx, cy + dh),
            strokeWidth = 0.9.dp.toPx()
        )
        drawLine(
            color = goldColor.copy(alpha = 0.65f),
            start = Offset(cx - dw, cy),
            end = Offset(cx + dw, cy),
            strokeWidth = 0.9.dp.toPx()
        )
        drawCircle(
            color = goldColor,
            radius = 2.2.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TarotCardFrameDarkPreview() {
    CartaviaTheme(darkTheme = true) {
        Surface(color = Nero) {
            TarotCardFrame(
                romanNumeral = "XVII",
                titleEn = "The Star",
                assetPath = "tarot/thumbnails/major_17.webp",
                isReversed = false,
                modifier = Modifier
                    .padding(16.dp)
                    .width(168.dp)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TarotCardFrameLightPreview() {
    CartaviaTheme(darkTheme = false) {
        Surface(color = Pergamena) {
            TarotCardFrame(
                romanNumeral = "0",
                titleEn = "The Fool",
                assetPath = "tarot/thumbnails/major_00.webp",
                isReversed = true,
                modifier = Modifier
                    .padding(16.dp)
                    .width(168.dp)
            )
        }
    }
}
