package com.cartavia.app.presentation.reading

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.CartaviaTextAction
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.GoldLight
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

    // 4GB RAM safeguard: preload ONLY the drawn 720x1200 WebP assets into Coil cache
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

    val breathScale: Float
    val cycleProgress: Float
    if (reduceMotion) {
        breathScale = 0.78f
        cycleProgress = 1f
    } else {
        val transition = rememberInfiniteTransition(label = "breathing_prism")
        val animatedScale by transition.animateFloat(
            initialValue = 0.62f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4_000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breath_scale"
        )
        val animatedProgress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "breath_progress"
        )
        breathScale = animatedScale
        cycleProgress = animatedProgress
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            val isTablet = maxWidth >= 600.dp

            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceLg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)
                ) {
                    Text(
                        text = "Pause & Breathe",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Hãy dành một nhịp thở 4 giây để tĩnh tâm trước khi rút bài.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                ) {
                    Canvas(modifier = Modifier.size(180.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outerRadius = (size.minDimension / 2f) * breathScale
                        val diamondH = outerRadius * 0.85f
                        val diamondW = outerRadius * 0.56f

                        // Base outer track
                        drawCircle(
                            color = AntiqueGold.copy(alpha = 0.22f),
                            radius = size.minDimension / 2f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.dp.toPx())
                        )

                        // Subtle 4-second circular progress arc
                        drawArc(
                            color = GoldLight,
                            startAngle = -90f,
                            sweepAngle = 360f * cycleProgress,
                            useCenter = false,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )

                        drawCircle(
                            color = AntiqueGold.copy(alpha = 0.8f),
                            radius = outerRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.25.dp.toPx())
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
                            color = GoldLight,
                            radius = 3.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                    }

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

                Spacer(modifier = Modifier.height(tokens.spaceXs))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)
                ) {
                    CartaviaPrimaryButton(
                        text = "Bắt đầu xào bài",
                        onClick = onContinueToShuffle,
                        isTablet = isTablet
                    )

                    CartaviaTextAction(
                        text = "Bỏ qua",
                        onClick = onContinueToShuffle
                    )
                }
            }
        }
    }
}
