package com.cartavia.app.presentation.reading

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cartavia.app.R
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.LocalCartaviaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val FAN_CARD_COUNT = 22

@Composable
fun ShuffleAndDrawScreen(
    viewModel: ReadingViewModel,
    onAllCardsSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val tokens = CartaviaTheme.tokens
    val extended = LocalCartaviaColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val riffleOffset = remember { Animatable(0f) }
    val cutSplitOffset = remember { Animatable(0f) }
    var isCutting by remember { mutableStateOf(false) }

    fun performCutDeck() {
        if (isCutting || uiState.isDeckCutCompleted) return
        isCutting = true
        if (uiState.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        scope.launch {
            if (!reduceMotion) {
                cutSplitOffset.animateTo(44f, tween(220, easing = FastOutSlowInEasing))
                delay(120L)
            }
            viewModel.markDeckCutCompleted()
            isCutting = false
        }
    }

    LaunchedEffect(uiState.isShuffleCompleted, reduceMotion) {
        if (!uiState.isShuffleCompleted) {
            if (reduceMotion) {
                delay(450L)
            } else {
                repeat(3) {
                    riffleOffset.animateTo(26f, tween(220, easing = FastOutSlowInEasing))
                    riffleOffset.animateTo(-26f, tween(220, easing = FastOutSlowInEasing))
                }
                riffleOffset.animateTo(0f, tween(180))
            }
            viewModel.markShuffleCompleted()
        }
    }

    LaunchedEffect(uiState.areAllSlotsSelected) {
        if (uiState.areAllSlotsSelected) {
            delay(280L)
            onAllCardsSelected()
        }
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
            val remaining = (uiState.requiredCardCount - uiState.selectedFanIndices.size).coerceAtLeast(0)

            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .padding(vertical = tokens.spaceLg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(tokens.spaceLg)
            ) {
                // 1. Header & Explicit Progress Block
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                    modifier = Modifier.padding(horizontal = tokens.spaceLg)
                ) {
                    val headerTitle = when {
                        !uiState.isShuffleCompleted -> "Đang xào bộ bài..."
                        !uiState.isDeckCutCompleted -> "Kinh bộ bài"
                        else -> "Chọn lá bài của bạn"
                    }
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    when {
                        !uiState.isShuffleCompleted -> {
                            Text(
                                text = "Bộ bài đang được trộn ngẫu nhiên bằng SecureRandom",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        !uiState.isDeckCutCompleted -> {
                            Text(
                                text = "Chạm hoặc vuốt ngang để kinh bài",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extended.ornamentAccent,
                                textAlign = TextAlign.Center
                            )
                        }

                        else -> {
                            Surface(
                                shape = RoundedCornerShape(tokens.radiusEditorial),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = tokens.elevationFlat,
                                shadowElevation = tokens.elevationFlat,
                                border = BorderStroke(tokens.borderHairline, extended.hairlineBorder)
                            ) {
                                Text(
                                    text = "Đã chọn ${uiState.selectedFanIndices.size} / ${uiState.requiredCardCount} lá",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = extended.ornamentAccent,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }

                            Text(
                                text = if (remaining > 0) {
                                    "Chạm và giữ nhẹ để cảm nhận, thả để chọn $remaining lá bài bên dưới"
                                } else {
                                    "Đã hoàn tất chọn bài, đang chuẩn bị mở..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                when {
                    !uiState.isShuffleCompleted -> {
                        // Phase A: Centered Riffle Animation + Skip Action
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val cardWidth = 144.dp
                            Image(
                                painter = painterResource(id = R.drawable.ic_tarot_card_back),
                                contentDescription = "Bộ bài Tarot đang xào",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .width(cardWidth)
                                    .aspectRatio(tokens.tarotCardAspectRatio)
                                    .offset { IntOffset(-riffleOffset.value.roundToInt(), 0) }
                            )
                            Image(
                                painter = painterResource(id = R.drawable.ic_tarot_card_back),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .width(cardWidth)
                                    .aspectRatio(tokens.tarotCardAspectRatio)
                                    .offset { IntOffset(riffleOffset.value.roundToInt(), -6) }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = tokens.spaceLg),
                            contentAlignment = Alignment.Center
                        ) {
                            CartaviaPrimaryButton(
                                text = "Kinh bài ngay",
                                onClick = { viewModel.markShuffleCompleted() },
                                isTablet = isTablet
                            )
                        }
                    }

                    !uiState.isDeckCutCompleted -> {
                        // Phase B: Tactile Cut-the-Deck (Kinh bài)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures { _, dragAmount ->
                                        if (abs(dragAmount) > 12f) {
                                            performCutDeck()
                                        }
                                    }
                                }
                                .clickable { performCutDeck() },
                            contentAlignment = Alignment.Center
                        ) {
                            val cardWidth = 148.dp
                            Image(
                                painter = painterResource(id = R.drawable.ic_tarot_card_back),
                                contentDescription = "Nửa bộ bài dưới",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .width(cardWidth)
                                    .aspectRatio(tokens.tarotCardAspectRatio)
                                    .offset { IntOffset(0, cutSplitOffset.value.roundToInt()) }
                            )
                            Image(
                                painter = painterResource(id = R.drawable.ic_tarot_card_back),
                                contentDescription = "Nửa bộ bài trên để kinh bài",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .width(cardWidth)
                                    .aspectRatio(tokens.tarotCardAspectRatio)
                                    .offset { IntOffset(0, -cutSplitOffset.value.roundToInt() - 4) }
                            )
                            // Luminous horizontal cut line + diamond ornament
                            Canvas(
                                modifier = Modifier
                                    .width(220.dp)
                                    .height(24.dp)
                            ) {
                                val cy = size.height / 2f
                                val cx = size.width / 2f
                                val r = 5.dp.toPx()
                                drawLine(
                                    color = extended.ornamentAccent.copy(alpha = 0.85f),
                                    start = Offset(0f, cy),
                                    end = Offset(cx - 10.dp.toPx(), cy),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                                drawLine(
                                    color = extended.ornamentAccent.copy(alpha = 0.85f),
                                    start = Offset(cx + 10.dp.toPx(), cy),
                                    end = Offset(size.width, cy),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                                val diamond = Path().apply {
                                    moveTo(cx, cy - r)
                                    lineTo(cx + r, cy)
                                    lineTo(cx, cy + r)
                                    lineTo(cx - r, cy)
                                    close()
                                }
                                drawPath(
                                    path = diamond,
                                    color = extended.ornamentAccent,
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = tokens.spaceLg),
                            contentAlignment = Alignment.Center
                        ) {
                            CartaviaPrimaryButton(
                                text = "Kinh bài & Mở quạt bài",
                                onClick = { performCutDeck() },
                                isTablet = isTablet
                            )
                        }
                    }

                    else -> {
                        // Phase C: Target Slots Row + Touch-to-Sense Tonal Fan Stage
                        val positions = uiState.selectedSpread?.positions.orEmpty()
                        val slotWidth = if (positions.size >= 5) 58.dp else 82.dp
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = tokens.spaceMd),
                            horizontalArrangement = Arrangement.spacedBy(
                                tokens.spaceSm,
                                Alignment.CenterHorizontally
                            )
                        ) {
                            positions.forEachIndexed { slotIndex, position ->
                                val isFilled = slotIndex < uiState.selectedFanIndices.size
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(slotWidth)
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(tokens.tarotCardAspectRatio),
                                        shape = RoundedCornerShape(tokens.radiusCard),
                                        color = MaterialTheme.colorScheme.surface,
                                        tonalElevation = tokens.elevationFlat,
                                        shadowElevation = tokens.elevationFlat,
                                        border = BorderStroke(
                                            width = if (isFilled) tokens.borderAccent else tokens.borderHairline,
                                            color = if (isFilled) AntiqueGold else extended.hairlineBorder
                                        )
                                    ) {
                                        if (isFilled) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_tarot_card_back),
                                                contentDescription = "Lá đã chọn ${slotIndex + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${slotIndex + 1}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(tokens.spaceXs))
                                    Text(
                                        text = position.labelVi,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        RenaissanceDivider(modifier = Modifier.widthIn(max = 200.dp))

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = tokens.spaceMd),
                            shape = RoundedCornerShape(tokens.radiusSheet),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = tokens.elevationFlat,
                            shadowElevation = tokens.elevationFlat
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = tokens.spaceLg),
                                    horizontalArrangement = Arrangement.spacedBy((-14).dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(FAN_CARD_COUNT) { index ->
                                        val isSelected = uiState.selectedFanIndices.contains(index)
                                        val interactionSource = remember { MutableInteractionSource() }
                                        val isPressed by interactionSource.collectIsPressedAsState()

                                        LaunchedEffect(isPressed) {
                                            if (isPressed && !isSelected && uiState.hapticsEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }

                                        val centerIndex = (FAN_CARD_COUNT - 1) / 2f
                                        val delta = index - centerIndex
                                        val arcY = (abs(delta) * 0.9f).coerceAtMost(10f)
                                        val tiltAngle = (delta * 0.35f).coerceIn(-3f, 3f)
                                        val pressLiftDp by animateDpAsState(
                                            targetValue = if (isPressed && !isSelected) (-12).dp else 0.dp,
                                            animationSpec = tween(durationMillis = if (reduceMotion) 0 else 120),
                                            label = "fan_card_press_lift"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .width(92.dp)
                                                .aspectRatio(tokens.tarotCardAspectRatio)
                                                .graphicsLayer {
                                                    translationY = (if (isSelected) -18f else arcY) + pressLiftDp.toPx()
                                                    rotationZ = if (reduceMotion) 0f else tiltAngle
                                                    alpha = if (isSelected) 0.3f else 1f
                                                }
                                                .clip(RoundedCornerShape(tokens.radiusCard))
                                                .then(
                                                    if (isPressed && !isSelected) {
                                                        Modifier.border(
                                                            width = tokens.borderAccent,
                                                            color = extended.ornamentAccent,
                                                            shape = RoundedCornerShape(tokens.radiusCard)
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clickable(
                                                    interactionSource = interactionSource,
                                                    indication = null,
                                                    enabled = !isSelected && !uiState.areAllSlotsSelected
                                                ) {
                                                    if (uiState.hapticsEnabled) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    viewModel.selectFanCard(index)
                                                }
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_tarot_card_back),
                                                contentDescription = "Lá bài úp số ${index + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "Vuốt ngang và chạm vào lá bài bạn cảm thấy kết nối",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
