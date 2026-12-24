package com.cartavia.app.presentation.reading

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.CartaviaSecondaryButton
import com.cartavia.app.core.designsystem.component.EditorialInsetPanel
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.component.TarotCardFrame
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Olive
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.Arcana
import com.cartavia.app.domain.model.CardOrientation
import kotlinx.coroutines.launch

@Composable
fun ReadingResultScreen(
    viewModel: ReadingViewModel,
    onFinishToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    BackHandler(onBack = onFinishToHome)
    val listState = rememberLazyListState()
    val interpretation = uiState.interpretation
    val isSavedToJournal = uiState.savedJournalEntryId != null

    val topicLabel = remember(uiState.selectedFocus) {
        when (uiState.selectedFocus) {
            ReadingFocus.GENERAL -> "Tổng quan"
            ReadingFocus.LOVE -> "Tình cảm"
            ReadingFocus.CAREER -> "Sự nghiệp"
            ReadingFocus.FAMILY -> "Gia đình"
            ReadingFocus.PERSONAL_GROWTH -> "Phát triển"
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isTablet = maxWidth >= 600.dp

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = tokens.spaceLg, vertical = tokens.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceLg)
                ) {
                    // Item 0: Header
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)) {
                            Text(
                                text = "${uiState.selectedSpread?.type?.titleEn ?: "The Reading"} · $topicLabel",
                                style = MaterialTheme.typography.labelLarge,
                                color = extended.goldAccent
                            )
                            Text(
                                text = "Kết quả chiêm nghiệm",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (uiState.question.isNotBlank()) {
                                Text(
                                    text = "“${uiState.question}”",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val sourceLabel = interpretation?.engineSourceLabel ?: uiState.interpretationSourceLabel
                            Surface(
                                shape = RoundedCornerShape(tokens.radiusEditorial),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = tokens.elevationFlat,
                                shadowElevation = tokens.elevationFlat
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (uiState.isGeneratingInterpretation) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 1.8.dp,
                                            color = extended.goldAccent
                                        )
                                        Text(
                                            text = "Đang tổng hợp mạch luận giải...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = "Nguồn luận giải: $sourceLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.goldAccent
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(tokens.spaceXs))
                            RenaissanceDivider()
                        }
                    }

                    if (interpretation != null) {
                        // Item 1: Interactive Click-to-Scroll Revealed Cards Strip
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)) {
                                if (interpretation.reflections.size <= 3) {
                                    val isSingleCard = interpretation.reflections.size == 1
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = tokens.spaceXs),
                                        horizontalArrangement = Arrangement.spacedBy(
                                            tokens.spaceSm,
                                            Alignment.CenterHorizontally
                                        ),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        interpretation.reflections.forEachIndexed { index, reflection ->
                                            val isReversed = reflection.drawnCard.orientation == CardOrientation.REVERSED
                                            val itemModifier = if (isSingleCard) {
                                                Modifier.widthIn(max = 210.dp)
                                            } else {
                                                Modifier
                                                    .weight(1f)
                                                    .widthIn(max = 140.dp)
                                            }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = itemModifier
                                                    .clickable {
                                                        scope.launch {
                                                            listState.animateScrollToItem(2 + index)
                                                        }
                                                    }
                                            ) {
                                                TarotCardFrame(
                                                    romanNumeral = if (reflection.drawnCard.card.arcana == Arcana.MAJOR) {
                                                        reflection.drawnCard.card.romanNumeral
                                                    } else {
                                                        null
                                                    },
                                                    titleEn = reflection.drawnCard.card.nameEn,
                                                    assetPath = reflection.drawnCard.card.thumbnailPath,
                                                    isReversed = isReversed,
                                                    useThumbnailBudget = true,
                                                    modifier = if (isSingleCard) {
                                                        Modifier
                                                            .widthIn(max = 210.dp)
                                                            .fillMaxWidth()
                                                    } else {
                                                        Modifier.fillMaxWidth()
                                                    }
                                                )
                                                Spacer(modifier = Modifier.height(tokens.spaceXs))
                                                Text(
                                                    text = reflection.position.labelVi,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Text(
                                                    text = if (isReversed) "Reversed" else "Upright",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Vuốt ngang để xem đủ ${interpretation.reflections.size} lá bài",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(tokens.spaceMd),
                                        contentPadding = PaddingValues(vertical = tokens.spaceXs),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        itemsIndexed(interpretation.reflections) { index, reflection ->
                                            val isReversed = reflection.drawnCard.orientation == CardOrientation.REVERSED
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .width(124.dp)
                                                    .clickable {
                                                        scope.launch {
                                                            listState.animateScrollToItem(2 + index)
                                                        }
                                                    }
                                            ) {
                                                TarotCardFrame(
                                                    romanNumeral = if (reflection.drawnCard.card.arcana == Arcana.MAJOR) {
                                                        reflection.drawnCard.card.romanNumeral
                                                    } else {
                                                        null
                                                    },
                                                    titleEn = reflection.drawnCard.card.nameEn,
                                                    assetPath = reflection.drawnCard.card.thumbnailPath,
                                                    isReversed = isReversed,
                                                    useThumbnailBudget = true,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Spacer(modifier = Modifier.height(tokens.spaceXs))
                                                Text(
                                                    text = reflection.position.labelVi,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Text(
                                                    text = if (isReversed) "Reversed" else "Upright",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "Chạm vào lá bài để chuyển tới luận giải chi tiết",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Items 2..(2 + N - 1): Card-by-Card Position Breakdown
                        itemsIndexed(
                            items = interpretation.reflections,
                            key = { index, reflection -> "${index}_${reflection.drawnCard.card.id}" }
                        ) { index, reflection ->
                            val card = reflection.drawnCard.card
                            val orientationLabel = if (reflection.drawnCard.orientation == CardOrientation.REVERSED) {
                                "Reversed"
                            } else {
                                "Upright"
                            }
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)
                            ) {
                                if (index > 0) {
                                    HorizontalDivider(
                                        thickness = tokens.borderHairline,
                                        color = extended.hairlineBorder.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.height(tokens.spaceSm))
                                }
                                Text(
                                    text = reflection.position.labelVi.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extended.goldAccent
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = card.nameEn,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = orientationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = reflection.position.promptVi,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = reflection.focusedMeaningVi,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        // Synthesis & Editorial Inset
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceLg)) {
                                RenaissanceDivider()

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(tokens.radiusSheet),
                                    color = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    tonalElevation = tokens.elevationFlat,
                                    shadowElevation = tokens.elevationFlat
                                ) {
                                    Column(
                                        modifier = Modifier.padding(tokens.spaceMd),
                                        verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                                    ) {
                                        Text(
                                            text = "Tổng hợp dòng chảy năng lượng",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = interpretation.overallSynthesis,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                EditorialInsetPanel {
                                    Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)) {
                                        Text(
                                            text = "Gợi ý bước nhỏ phù hợp",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = Olive
                                        )
                                        Text(
                                            text = interpretation.closingSuggestedActionVi,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = extended.onEditorialInset
                                        )
                                        Spacer(modifier = Modifier.height(tokens.spaceXs))
                                        Text(
                                            text = "Câu hỏi tự phản tư",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = AntiqueGold
                                        )
                                        Text(
                                            text = interpretation.closingReflectionPromptVi,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = extended.onEditorialInset.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Footer & Deep Reading preview
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)) {
                            RenaissanceDivider()

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)
                            ) {
                                Text(
                                    text = "Deep Reading (AI)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extended.goldAccent
                                )
                                Text(
                                    text = "Luận giải ngữ cảnh đa tầng (Gemini Cascade & Offline Safety Net) đang hoạt động.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                            ) {
                                CartaviaSecondaryButton(
                                    text = if (isSavedToJournal) "Đã lưu" else "Lưu Journal",
                                    enabled = !isSavedToJournal && interpretation != null,
                                    onClick = {
                                        if (uiState.hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        viewModel.saveCurrentReadingToJournal {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Đã lưu vào The Journal")
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )

                                CartaviaSecondaryButton(
                                    text = "Chia sẻ thẻ",
                                    onClick = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Tính năng chia sẻ sẽ sớm ra mắt")
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CartaviaPrimaryButton(
                                    text = "Hoàn tất & Về trang chủ",
                                    onClick = {
                                        viewModel.resetSession()
                                        onFinishToHome()
                                    },
                                    isTablet = isTablet
                                )
                            }

                            Spacer(modifier = Modifier.height(tokens.spaceMd))
                        }
                    }
                }
            }
        }
    }
}
