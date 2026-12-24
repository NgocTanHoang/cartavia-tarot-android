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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cartavia.app.R
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.CartaviaSecondaryButton
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.component.TarotCardFrame
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardOrientation
import com.cartavia.app.domain.model.DrawnCard
import com.cartavia.app.domain.model.SpreadPosition

@Composable
fun CardRevealScreen(
    viewModel: ReadingViewModel,
    onViewResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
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

    val topicLabelVi = when (uiState.selectedFocus) {
        ReadingFocus.GENERAL -> "Tổng quan"
        ReadingFocus.LOVE -> "Tình cảm"
        ReadingFocus.CAREER -> "Sự nghiệp"
        ReadingFocus.FAMILY -> "Gia đình"
        ReadingFocus.PERSONAL_GROWTH -> "Phát triển"
    }

    CardRevealContent(
        draws = uiState.precomputedDraws,
        positions = uiState.selectedSpread?.positions.orEmpty(),
        revealedSlotIndices = uiState.revealedSlotIndices,
        areAllCardsRevealed = uiState.areAllCardsRevealed,
        reduceMotion = reduceMotion,
        spreadTitleEn = uiState.selectedSpread?.type?.titleEn,
        topicLabelVi = topicLabelVi,
        onRevealSlot = { index ->
            if (uiState.hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            viewModel.revealSlot(index)
        },
        onRevealAll = {
            if (uiState.hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            viewModel.revealAllCards()
        },
        onViewResult = onViewResult,
        modifier = modifier
    )
}

@Composable
fun CardRevealContent(
    draws: List<DrawnCard>,
    positions: List<SpreadPosition>,
    revealedSlotIndices: Set<Int>,
    areAllCardsRevealed: Boolean,
    reduceMotion: Boolean,
    onRevealSlot: (Int) -> Unit,
    onRevealAll: () -> Unit,
    onViewResult: () -> Unit,
    modifier: Modifier = Modifier,
    spreadTitleEn: String? = null,
    topicLabelVi: String = "Tổng quan"
) {
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors
    val resolvedSpreadTitle = spreadTitleEn ?: when (draws.size) {
        1 -> "One Card"
        3 -> "Past – Present – Future"
        else -> "Five-Card Cross"
    }
    val eyebrowText = resolvedSpreadTitle.uppercase()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val viewportHeight = maxHeight
            val isLandscapeTablet = maxWidth >= 900.dp && maxWidth > maxHeight
            val isTablet = maxWidth >= 600.dp

            if (isLandscapeTablet && draws.size == 1) {
                // Centered Two-Column Editorial Stage for 1-Card on Landscape Tablets
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .widthIn(max = 840.dp)
                            .fillMaxWidth()
                            .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceLg)
                    ) {
                        val containerWidth = maxWidth
                        val cardWidth = minOf(
                            containerWidth * 0.40f,
                            (viewportHeight * 0.62f) * tokens.tarotCardAspectRatio,
                            290.dp
                        ).coerceAtLeast(150.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.weight(0.45f),
                                contentAlignment = Alignment.Center
                            ) {
                                CardSlotItem(
                                    drawnCard = draws[0],
                                    index = 0,
                                    positionLabel = positions.getOrNull(0)?.labelVi ?: "Vị trí 1",
                                    isRevealed = revealedSlotIndices.contains(0),
                                    reduceMotion = reduceMotion,
                                    cardWidth = cardWidth,
                                    onReveal = { onRevealSlot(0) }
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(0.55f)
                                    .padding(start = tokens.spaceXl),
                                verticalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Text(
                                    text = eyebrowText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        letterSpacing = (11f * 0.14f).sp
                                    ),
                                    color = extended.goldAccent
                                )
                                Text(
                                    text = "Mở lá bài",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                TopicBadge(topicLabelVi = topicLabelVi)
                                Text(
                                    text = "Chạm vào lá bài để lật mở thông điệp",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                RenaissanceDivider(modifier = Modifier.width(140.dp))
                                Spacer(modifier = Modifier.height(tokens.spaceXs))
                                if (!areAllCardsRevealed) {
                                    CartaviaSecondaryButton(
                                        text = "Lật tất cả",
                                        onClick = onRevealAll,
                                        modifier = Modifier.width(240.dp),
                                        isTablet = true
                                    )
                                }
                                CartaviaPrimaryButton(
                                    text = "Xem luận giải",
                                    onClick = onViewResult,
                                    enabled = areAllCardsRevealed,
                                    modifier = Modifier.width(240.dp),
                                    isTablet = true
                                )
                            }
                        }
                    }
                }
            } else {
                // Standard Vertical Editorial Stage with Tonal Card Mat
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = tokens.spaceMd, vertical = tokens.spaceLg),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // 1. Editorial Header Block
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = eyebrowText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                letterSpacing = (11f * 0.14f).sp
                            ),
                            color = extended.goldAccent,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Mở lá bài",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        TopicBadge(topicLabelVi = topicLabelVi)
                        RenaissanceDivider(modifier = Modifier.widthIn(max = 220.dp))
                    }

                    // 2. Tight Tonal Card Stage (wraps cards snugly without oversized empty box)
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = tokens.spaceSm),
                        contentAlignment = Alignment.Center
                    ) {
                        val innerPadH = if (isTablet) tokens.spaceLg else 12.dp
                        val innerPadV = if (isTablet) 20.dp else 16.dp
                        val stageWidth = (maxWidth - innerPadH * 2).coerceAtLeast(120.dp)
                        val stageHeight = (maxHeight - innerPadV * 2).coerceAtLeast(120.dp)
                        val count = draws.size.coerceAtLeast(1)
                        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
                        val labelReserve = (42f * fontScale).dp

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(),
                            shape = RoundedCornerShape(tokens.radiusSheet),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = tokens.elevationFlat,
                            shadowElevation = tokens.elevationFlat
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = innerPadH, vertical = innerPadV),
                                contentAlignment = Alignment.Center
                            ) {
                                if (count >= 5 && (stageWidth < 680.dp || !isLandscapeTablet)) {
                                    // 2-Row Editorial Grid: Row 1 = Slots 0..1, Row 2 = Slots 2..4
                                    val rowGap = if (isTablet) 14.dp else 8.dp
                                    val colGap = if (isTablet) 16.dp else 10.dp
                                    val maxCardHeightPerRow = ((stageHeight - rowGap) / 2f - labelReserve)
                                        .coerceAtLeast(72.dp)
                                    val maxWidthFromHeight = maxCardHeightPerRow * tokens.tarotCardAspectRatio

                                    val row1Target = if (isTablet) 180.dp else stageWidth * 0.42f
                                    val row2Target = if (isTablet) 180.dp else stageWidth * 0.30f

                                    val row1Width = minOf(
                                        row1Target,
                                        (stageWidth - colGap) / 2f,
                                        maxWidthFromHeight
                                    ).coerceAtLeast(52.dp)

                                    val row2Width = minOf(
                                        row2Target,
                                        (stageWidth - colGap * 2) / 3f,
                                        maxWidthFromHeight
                                    ).coerceAtLeast(52.dp)

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(rowGap, Alignment.CenterVertically)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(colGap, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            for (index in 0..1) {
                                                if (index < draws.size) {
                                                    CardSlotItem(
                                                        drawnCard = draws[index],
                                                        index = index,
                                                        positionLabel = positions.getOrNull(index)?.labelVi ?: "Vị trí ${index + 1}",
                                                        isRevealed = revealedSlotIndices.contains(index),
                                                        reduceMotion = reduceMotion,
                                                        cardWidth = row1Width,
                                                        onReveal = { onRevealSlot(index) }
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(colGap, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            for (index in 2 until draws.size) {
                                                CardSlotItem(
                                                    drawnCard = draws[index],
                                                    index = index,
                                                    positionLabel = positions.getOrNull(index)?.labelVi ?: "Vị trí ${index + 1}",
                                                    isRevealed = revealedSlotIndices.contains(index),
                                                    reduceMotion = reduceMotion,
                                                    cardWidth = row2Width,
                                                    onReveal = { onRevealSlot(index) }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Single-Row Stage (1-Card, 3-Card, or 5-Card Landscape Tablet)
                                    val gap = when {
                                        count == 1 -> 0.dp
                                        count == 3 && isLandscapeTablet -> 28.dp
                                        count == 3 && isTablet -> 20.dp
                                        count == 3 -> 8.dp
                                        else -> 16.dp
                                    }
                                    val maxWidthFromHeight = ((stageHeight - labelReserve) * tokens.tarotCardAspectRatio)
                                        .coerceAtLeast(70.dp)
                                    val maxPerSlotWidth = (stageWidth - gap * (count - 1)) / count
                                    val targetWidth = when {
                                        count == 1 && isTablet -> 280.dp
                                        count == 1 -> minOf(stageWidth * 0.60f, 240.dp)
                                        count == 3 && isLandscapeTablet -> minOf((stageHeight * 0.62f) * tokens.tarotCardAspectRatio, 240.dp)
                                        count == 3 && isTablet -> 210.dp
                                        count == 3 -> 176.dp
                                        else -> 210.dp
                                    }
                                    val cardWidth = minOf(targetWidth, maxPerSlotWidth, maxWidthFromHeight)
                                        .coerceAtLeast(56.dp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        draws.forEachIndexed { index, drawnCard ->
                                            CardSlotItem(
                                                drawnCard = drawnCard,
                                                index = index,
                                                positionLabel = positions.getOrNull(index)?.labelVi ?: "Vị trí ${index + 1}",
                                                isRevealed = revealedSlotIndices.contains(index),
                                                reduceMotion = reduceMotion,
                                                cardWidth = cardWidth,
                                                onReveal = { onRevealSlot(index) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Footer Actions
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                    ) {
                        if (!areAllCardsRevealed) {
                            CartaviaSecondaryButton(
                                text = "Lật tất cả",
                                onClick = onRevealAll,
                                isTablet = isTablet
                            )
                        }
                        CartaviaPrimaryButton(
                            text = "Xem luận giải",
                            onClick = onViewResult,
                            enabled = areAllCardsRevealed,
                            isTablet = isTablet
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopicBadge(topicLabelVi: String) {
    val tokens = CartaviaTheme.tokens
    Surface(
        shape = RoundedCornerShape(tokens.radiusEditorial),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(tokens.borderHairline, CartaviaTheme.extendedColors.hairlineBorder)
    ) {
        Text(
            text = "Chủ đề: $topicLabelVi",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun CardSlotItem(
    drawnCard: DrawnCard,
    index: Int,
    positionLabel: String,
    isRevealed: Boolean,
    reduceMotion: Boolean,
    cardWidth: Dp,
    onReveal: () -> Unit
) {
    val isCompactSlot = cardWidth < 105.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(cardWidth)
    ) {
        FlippingTarotCard(
            drawnCard = drawnCard,
            slotIndex = index,
            isRevealed = isRevealed,
            reduceMotion = reduceMotion,
            onFlip = onReveal,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = positionLabel,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = if (isCompactSlot) 10.sp else 12.sp
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("tag_slot_label_$index")
        )
        if (isRevealed) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (drawnCard.orientation == CardOrientation.REVERSED) {
                    "Reversed"
                } else {
                    "Upright"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (isCompactSlot) 9.sp else 11.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FlippingTarotCard(
    drawnCard: DrawnCard,
    slotIndex: Int,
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
                    romanNumeral = if (drawnCard.card.arcana == Arcana.MAJOR) drawnCard.card.romanNumeral else null,
                    titleEn = drawnCard.card.nameEn,
                    assetPath = drawnCard.card.imagePath,
                    isReversed = drawnCard.orientation == CardOrientation.REVERSED,
                    useThumbnailBudget = false,
                    isSelected = false,
                    slotIndex = slotIndex,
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                ) {
                    TarotCardFrame(
                        romanNumeral = if (drawnCard.card.arcana == Arcana.MAJOR) drawnCard.card.romanNumeral else null,
                        titleEn = drawnCard.card.nameEn,
                        assetPath = drawnCard.card.imagePath,
                        isReversed = drawnCard.orientation == CardOrientation.REVERSED,
                        useThumbnailBudget = false,
                        isSelected = false,
                        slotIndex = slotIndex,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
