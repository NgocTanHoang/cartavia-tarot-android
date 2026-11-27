package com.cartavia.app.presentation.reading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.EditorialCard
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.component.TarotCardFrame
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.Olive
import com.cartavia.app.domain.engine.ReadingFocus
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val interpretation = uiState.interpretation

    val topicLabel = when (uiState.selectedFocus) {
        ReadingFocus.GENERAL -> "Tổng quan"
        ReadingFocus.LOVE -> "Tình cảm"
        ReadingFocus.CAREER -> "Sự nghiệp"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
        ) {
            // 1. Header
            Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)) {
                Text(
                    text = "${uiState.selectedSpread?.type?.titleVi ?: "Trải bài"} · $topicLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = CartaviaTheme.extendedColors.goldAccent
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
            }

            RenaissanceDivider()

            if (interpretation != null) {
                // 2. Revealed Cards Strip / Carousel
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(tokens.spaceMd),
                    contentPadding = PaddingValues(vertical = tokens.spaceXs),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(interpretation.reflections) { reflection ->
                        val isReversed = reflection.drawnCard.orientation == CardOrientation.REVERSED
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(124.dp)
                        ) {
                            TarotCardFrame(
                                romanNumeral = reflection.drawnCard.card.romanNumeral,
                                titleVi = reflection.drawnCard.card.nameVi,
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
                                color = CartaviaTheme.extendedColors.goldAccent
                            )
                            Text(
                                text = if (isReversed) "Ngược" else "Xuôi",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 3. Card-by-Card Position Breakdown
                interpretation.reflections.forEach { reflection ->
                    val card = reflection.drawnCard.card
                    val orientationLabel = if (reflection.drawnCard.orientation == CardOrientation.REVERSED) {
                        "Chiều Ngược"
                    } else {
                        "Chiều Xuôi"
                    }
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${reflection.position.labelVi} · ${card.nameVi} ($orientationLabel)",
                            style = MaterialTheme.typography.titleLarge,
                            color = AntiqueGold
                        )
                        Spacer(modifier = Modifier.height(tokens.spaceXs))
                        Text(
                            text = reflection.position.promptVi,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(tokens.spaceSm))
                        Text(
                            text = reflection.focusedMeaningVi,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // 4. Contextual Synthesis (OfflineInterpretationEngine)
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    showInnerFrame = true
                ) {
                    Text(
                        text = "Tổng hợp dòng chảy năng lượng",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceSm))
                    Text(
                        text = interpretation.synthesisVi,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 5. Constructive Guidance & Reflection Callout
                val primaryReflection = interpretation.reflections.lastOrNull()
                if (primaryReflection != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(tokens.radiusCard),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(tokens.borderHairline, Olive)
                    ) {
                        Column(
                            modifier = Modifier.padding(tokens.spaceMd),
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                        ) {
                            Text(
                                text = "Gợi ý bước nhỏ phù hợp",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Olive
                            )
                            Text(
                                text = primaryReflection.suggestedActionVi,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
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
                                text = primaryReflection.reflectionPromptVi,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // G4 Deep Reading (AI) subtle preview card
            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Deep Reading (AI)",
                    style = MaterialTheme.typography.titleMedium,
                    color = CartaviaTheme.extendedColors.goldAccent
                )
                Spacer(modifier = Modifier.height(tokens.spaceXs))
                Text(
                    text = "Phân tích chuyên sâu theo ngữ cảnh — Sắp ra mắt ở giai đoạn G4",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 6. Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar("Tính năng sẽ mở ở bản cập nhật Nhật ký G3")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(tokens.minTouchTarget),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    border = BorderStroke(
                        tokens.borderHairline,
                        CartaviaTheme.extendedColors.hairlineBorder
                    )
                ) {
                    Text(text = "Lưu vào The Journal", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar("Tính năng sẽ mở ở bản cập nhật Nhật ký G3")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(tokens.minTouchTarget),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    border = BorderStroke(
                        tokens.borderHairline,
                        CartaviaTheme.extendedColors.hairlineBorder
                    )
                ) {
                    Text(text = "Chia sẻ Quote Card", style = MaterialTheme.typography.labelMedium)
                }
            }

            Button(
                onClick = {
                    viewModel.resetSession()
                    onFinishToHome()
                },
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
                    text = "Hoàn tất & Về trang chủ",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(tokens.spaceMd))
        }
    }
}
