package com.cartavia.app.presentation.reading

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cartavia.app.R
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import kotlinx.coroutines.delay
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

    val riffleOffset = remember { Animatable(0f) }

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = tokens.spaceLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = tokens.spaceLg)
            ) {
                Text(
                    text = if (uiState.isShuffleCompleted) "Chọn lá bài của bạn" else "Đang xào bộ bài...",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(tokens.spaceXs))
                Text(
                    text = if (uiState.isShuffleCompleted) {
                        "Đã chọn ${uiState.selectedFanIndices.size} / ${uiState.requiredCardCount} lá"
                    } else {
                        "Bộ bài đang được trộn ngẫu nhiên bằng SecureRandom"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CartaviaTheme.extendedColors.goldAccent
                )
            }

            if (!uiState.isShuffleCompleted) {
                // Phase A: Tactile riffle / overhand deck animation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    val cardWidth = 148.dp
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

                Button(
                    onClick = { viewModel.markShuffleCompleted() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tokens.spaceLg)
                        .height(52.dp),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    border = BorderStroke(tokens.borderHairline, AntiqueGold),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Bordeaux,
                        contentColor = Ivory
                    )
                ) {
                    Text(
                        text = "Chọn bài ngay",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                // Phase B: Spread slots at top + horizontal fan selection
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val positions = uiState.selectedSpread?.positions.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = tokens.spaceLg),
                        horizontalArrangement = Arrangement.spacedBy(
                            tokens.spaceMd,
                            Alignment.CenterHorizontally
                        )
                    ) {
                        positions.forEachIndexed { slotIndex, position ->
                            val isFilled = slotIndex < uiState.selectedFanIndices.size
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(84.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(tokens.tarotCardAspectRatio),
                                    shape = RoundedCornerShape(tokens.radiusCard),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isFilled) tokens.borderAccent else tokens.borderHairline,
                                        color = if (isFilled) AntiqueGold else CartaviaTheme.extendedColors.hairlineBorder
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

                    RenaissanceDivider(modifier = Modifier.padding(horizontal = tokens.spaceLg))

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = tokens.spaceXl),
                        horizontalArrangement = Arrangement.spacedBy((-34).dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(FAN_CARD_COUNT) { index ->
                            val isSelected = uiState.selectedFanIndices.contains(index)
                            val centerIndex = (FAN_CARD_COUNT - 1) / 2f
                            val delta = index - centerIndex
                            val arcY = (abs(delta) * 1.4f).coerceAtMost(18f)
                            val tiltAngle = (delta * 0.6f).coerceIn(-6f, 6f)

                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .aspectRatio(tokens.tarotCardAspectRatio)
                                    .graphicsLayer {
                                        translationY = if (isSelected) -24f else arcY
                                        rotationZ = if (reduceMotion) 0f else tiltAngle
                                        alpha = if (isSelected) 0.35f else 1f
                                    }
                                    .clip(RoundedCornerShape(tokens.radiusCard))
                                    .clickable(enabled = !isSelected && !uiState.areAllSlotsSelected) {
                                        if (uiState.hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                }
            }
        }
    }
}
