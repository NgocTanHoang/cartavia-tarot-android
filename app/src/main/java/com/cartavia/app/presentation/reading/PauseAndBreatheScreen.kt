package com.cartavia.app.presentation.reading

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import kotlinx.coroutines.delay

@Composable
fun PauseAndBreatheScreen(
    viewModel: ReadingViewModel,
    onContinueToShuffle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val tokens = CartaviaTheme.tokens
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    // 4GB RAM safeguard: preload ONLY the 1 or 3 locked 720x1200 WebP assets into Coil cache
    LaunchedEffect(uiState.precomputedDraws) {
        val loader = context.imageLoader
        uiState.precomputedDraws.forEach { drawn ->
            val request = ImageRequest.Builder(context)
                .data("file:///android_asset/${drawn.card.imagePath}")
                .size(720, 1200)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
            loader.enqueue(request)
        }
    }

    var breathPhaseIndex by remember { mutableIntStateOf(0) }
    val breathPhases = listOf("Hít vào", "Giữ nhịp", "Thở ra")

    LaunchedEffect(reduceMotion, uiState.hapticsEnabled) {
        while (true) {
            delay(1_333L)
            breathPhaseIndex = (breathPhaseIndex + 1) % breathPhases.size
            if (!reduceMotion && uiState.hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    val breathScale = if (reduceMotion) {
        0.78f
    } else {
        val transition = rememberInfiniteTransition(label = "breathing_prism")
        val animated by transition.animateFloat(
            initialValue = 0.62f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4_000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath_scale"
        )
        animated
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceXl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Pause & Breathe",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(tokens.spaceSm))
                Text(
                    text = "Hãy dành một chút thời gian để tập trung vào điều bạn đang suy nghĩ.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(modifier = Modifier.size(220.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerRadius = (size.minDimension / 2f) * breathScale
                    val diamondH = outerRadius * 0.85f
                    val diamondW = outerRadius * 0.56f

                    drawCircle(
                        color = AntiqueGold.copy(alpha = 0.25f),
                        radius = size.minDimension / 2f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = AntiqueGold,
                        radius = outerRadius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    val prismPath = Path().apply {
                        moveTo(cx, cy - diamondH)
                        lineTo(cx + diamondW, cy)
                        lineTo(cx, cy + diamondH)
                        lineTo(cx - diamondW, cy)
                        close()
                    }
                    drawPath(
                        path = prismPath,
                        color = Ivory.copy(alpha = 0.7f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = AntiqueGold,
                        radius = 3.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                Spacer(modifier = Modifier.height(tokens.spaceMd))

                Text(
                    text = if (reduceMotion) {
                        "Tĩnh tâm · Hít thở đều trước khi rút bài"
                    } else {
                        breathPhases[breathPhaseIndex]
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = CartaviaTheme.extendedColors.goldAccent
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
            ) {
                Button(
                    onClick = onContinueToShuffle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    border = BorderStroke(tokens.borderHairline, AntiqueGold),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Bordeaux,
                        contentColor = Ivory
                    )
                ) {
                    Text(
                        text = "Bắt đầu xào bài",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onContinueToShuffle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tokens.minTouchTarget),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    border = BorderStroke(
                        tokens.borderHairline,
                        CartaviaTheme.extendedColors.hairlineBorder
                    )
                ) {
                    Text(
                        text = "Bỏ qua",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
