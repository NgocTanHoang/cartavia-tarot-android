package com.cartavia.app.presentation.reading

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cartavia.app.R
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.component.TarotCardFrame
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.MutedStone
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard

@Composable
fun CardRevealScreen(
    viewModel: ReadingViewModel,
    onViewResult: () -> Unit,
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

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceLg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Mở lá bài",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(tokens.spaceXs))
                Text(
                    text = "Chạm vào từng lá bài để lật mở thông điệp",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            RenaissanceDivider()

            val positions = uiState.selectedSpread?.positions.orEmpty()
            val draws = uiState.precomputedDraws
            val cardWidth = if (draws.size == 1) 188.dp else 104.dp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(
                    tokens.spaceSm,
                    Alignment.CenterHorizontally
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                draws.forEachIndexed { index, drawnCard ->
                    val isRevealed = uiState.revealedSlotIndices.contains(index)
                    val positionLabel = positions.getOrNull(index)?.labelVi ?: "Vị trí ${index + 1}"

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(cardWidth)
                    ) {
                        FlippingTarotCard(
                            drawnCard = drawnCard,
                            isRevealed = isRevealed,
                            reduceMotion = reduceMotion,
                            onFlip = {
                                if (uiState.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                viewModel.revealSlot(index)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(tokens.spaceSm))
                        Text(
                            text = positionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = CartaviaTheme.extendedColors.goldAccent,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        if (isRevealed) {
                            Text(
                                text = if (drawnCard.orientation == CardOrientation.REVERSED) {
                                    "Ngược"
                                } else {
                                    "Xuôi"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
            ) {
                if (!uiState.areAllCardsRevealed) {
                    OutlinedButton(
                        onClick = {
                            if (uiState.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            viewModel.revealAllCards()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(tokens.minTouchTarget),
                        shape = RoundedCornerShape(tokens.radiusEditorial),
                        border = BorderStroke(
                            tokens.borderHairline,
                            CartaviaTheme.extendedColors.hairlineBorder
                        )
                    ) {
                        Text(text = "Lật tất cả", style = MaterialTheme.typography.labelLarge)
                    }
                }

                Button(
                    onClick = onViewResult,
                    enabled = uiState.areAllCardsRevealed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    border = BorderStroke(
                        width = tokens.borderHairline,
                        color = if (uiState.areAllCardsRevealed) AntiqueGold else MutedStone.copy(alpha = 0.4f)
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Bordeaux,
                        contentColor = Ivory,
                        disabledContainerColor = MaterialTheme.colorScheme.surface,
                        disabledContentColor = MutedStone
                    )
                ) {
                    Text(
                        text = "Xem luận giải",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun FlippingTarotCard(
    drawnCard: DrawnCard,
    isRevealed: Boolean,
    reduceMotion: Boolean,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    val density = LocalDensity.current.density

    if (reduceMotion) {
        Crossfade(
            targetState = isRevealed,
            label = "card_reveal_crossfade",
            modifier = modifier
                .aspectRatio(tokens.tarotCardAspectRatio)
                .clip(RoundedCornerShape(tokens.radiusCard))
                .clickable(enabled = !isRevealed, onClick = onFlip)
        ) { revealed ->
            if (!revealed) {
                Image(
                    painter = painterResource(id = R.drawable.ic_tarot_card_back),
                    contentDescription = "Chạm để lật lá bài",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                TarotCardFrame(
                    romanNumeral = drawnCard.card.romanNumeral,
                    titleVi = drawnCard.card.nameVi,
                    titleEn = drawnCard.card.nameEn,
                    assetPath = drawnCard.card.imagePath,
                    isReversed = drawnCard.orientation == CardOrientation.REVERSED,
                    useThumbnailBudget = false,
                    isSelected = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    } else {
        val animatedAngle by animateFloatAsState(
            targetValue = if (isRevealed) 180f else 0f,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
            label = "card_flip_3d"
        )

        Box(
            modifier = modifier
                .aspectRatio(tokens.tarotCardAspectRatio)
                .graphicsLayer {
                    rotationY = animatedAngle
                    cameraDistance = 12f * density
                }
                .clip(RoundedCornerShape(tokens.radiusCard))
                .clickable(enabled = !isRevealed, onClick = onFlip)
        ) {
            if (animatedAngle <= 90f) {
                Image(
                    painter = painterResource(id = R.drawable.ic_tarot_card_back),
                    contentDescription = "Chạm để lật lá bài",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Counter-rotate 180f on Y axis so card text is never mirrored
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                ) {
                    TarotCardFrame(
                        romanNumeral = drawnCard.card.romanNumeral,
                        titleVi = drawnCard.card.nameVi,
                        titleEn = drawnCard.card.nameEn,
                        assetPath = drawnCard.card.imagePath,
                        isReversed = drawnCard.orientation == CardOrientation.REVERSED,
                        useThumbnailBudget = false,
                        isSelected = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
