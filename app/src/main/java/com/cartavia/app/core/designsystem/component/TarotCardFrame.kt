package com.cartavia.app.core.designsystem.component

import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.CormorantGaramondFamily
import com.cartavia.app.core.designsystem.theme.Nero
import com.cartavia.app.core.designsystem.theme.NeroSoft
import com.cartavia.app.core.designsystem.theme.Pergamena

@Composable
fun TarotCardFrame(
    romanNumeral: String,
    titleVi: String,
    titleEn: String,
    assetPath: String,
    modifier: Modifier = Modifier,
    isReversed: Boolean = false,
    useThumbnailBudget: Boolean = true,
    isSelected: Boolean = false
) {
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors
    val context = LocalContext.current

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

    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        extended.hairlineBorder
    }

    val targetWidth = if (useThumbnailBudget) 240 else 720
    val targetHeight = if (useThumbnailBudget) 400 else 1200

    val imageRequest = remember(assetPath, targetWidth, targetHeight) {
        ImageRequest.Builder(context)
            .data("file:///android_asset/$assetPath")
            .size(targetWidth, targetHeight)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .crossfade(!reduceMotion)
            .build()
    }

    Surface(
        modifier = modifier.aspectRatio(tokens.tarotCardAspectRatio),
        shape = RoundedCornerShape(tokens.radiusCard),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(
            width = if (isSelected) tokens.borderAccent else tokens.borderHairline,
            color = borderColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(tokens.spaceXs)
                .border(
                    width = tokens.borderHairline,
                    color = extended.hairlineBorder.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(tokens.radiusEditorial)
                )
                .padding(horizontal = tokens.spaceSm, vertical = tokens.spaceXs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = romanNumeral,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = CormorantGaramondFamily
                ),
                color = extended.goldAccent,
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = tokens.spaceXs)
                    .clip(RoundedCornerShape(tokens.radiusEditorial))
                    .border(
                        width = tokens.borderHairline,
                        color = extended.hairlineBorder.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(tokens.radiusEditorial)
                    )
                    .graphicsLayer { rotationZ = artworkRotation },
                contentAlignment = Alignment.Center
            ) {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    contentDescription = "$titleVi ($titleEn)",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        RenaissanceCardPlaceholder(
                            goldColor = extended.goldAccent,
                            frameColor = extended.hairlineBorder
                        )
                    },
                    error = {
                        RenaissanceCardPlaceholder(
                            goldColor = extended.goldAccent,
                            frameColor = extended.hairlineBorder
                        )
                    }
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = titleVi,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = CormorantGaramondFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = titleEn.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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

        // Subtle Renaissance celestial arch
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

        // Centered CARTAVIA mathematical diamond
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
                titleVi = "Ngôi Sao",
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
                titleVi = "Kẻ Khờ",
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
