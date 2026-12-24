package com.cartavia.app.presentation.reading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.CartaviaTextAction
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.domain.engine.ReadingFocus
import com.cartavia.app.domain.model.EmotionalProbeOption
import com.cartavia.app.domain.model.ScenarioCategory
import kotlinx.coroutines.launch

@Composable
fun QuestionInputScreen(
    viewModel: ReadingViewModel,
    onBack: () -> Unit,
    onProceedSafe: () -> Unit,
    onCrisisDetected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors
    val scope = rememberCoroutineScope()

    val focusTopics = listOf(
        ReadingFocus.GENERAL to "Tổng quan",
        ReadingFocus.LOVE to "Tình cảm",
        ReadingFocus.CAREER to "Sự nghiệp",
        ReadingFocus.FAMILY to "Gia đình",
        ReadingFocus.PERSONAL_GROWTH to "Phát triển"
    )
    val matchingScenarios = when (uiState.selectedFocus) {
        ReadingFocus.LOVE -> uiState.availableScenarios.filter { it.category == ScenarioCategory.LOVE }
        ReadingFocus.CAREER -> uiState.availableScenarios.filter { it.category == ScenarioCategory.CAREER }
        ReadingFocus.FAMILY -> uiState.availableScenarios.filter { it.category == ScenarioCategory.FAMILY }
        ReadingFocus.PERSONAL_GROWTH -> uiState.availableScenarios.filter { it.category == ScenarioCategory.PERSONAL_GROWTH }
        ReadingFocus.GENERAL -> emptyList()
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
                .navigationBarsPadding()
        ) {
            val isTablet = maxWidth >= 600.dp

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceMd),
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "The Reading",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = uiState.selectedSpread?.type?.titleEn ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.goldAccent
                            )
                        }
                        CartaviaTextAction(
                            text = "Quay lại",
                            onClick = onBack
                        )
                    }

                    RenaissanceDivider()

                    // Block 1: Chủ đề chiêm nghiệm
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                    ) {
                        Text(
                            text = "Chủ đề chiêm nghiệm",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(focusTopics) { (focus, label) ->
                                val selected = uiState.selectedFocus == focus
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectFocus(focus) },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    modifier = Modifier.height(38.dp),
                                    shape = RoundedCornerShape(tokens.radiusEditorial),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Bordeaux,
                                        selectedLabelColor = Ivory,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = extended.hairlineBorder,
                                        selectedBorderColor = Bordeaux
                                    )
                                )
                            }
                        }

                        if (matchingScenarios.isNotEmpty()) {
                            Text(
                                text = "Bối cảnh cụ thể (Không bắt buộc)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                            ) {
                                items(matchingScenarios, key = { it.id }) { scenario ->
                                    val selected = uiState.selectedScenario?.id == scenario.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.toggleScenario(scenario) },
                                        label = {
                                            Text(
                                                text = scenario.labelVi,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        shape = RoundedCornerShape(tokens.radiusEditorial),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = extended.goldAccent.copy(alpha = 0.2f),
                                            selectedLabelColor = MaterialTheme.colorScheme.onBackground,
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = extended.hairlineBorder,
                                            selectedBorderColor = extended.goldAccent
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Block 2: Gợi mở cảm xúc (Không bắt buộc, 2x2 grid)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                    ) {
                        Text(
                            text = uiState.activeEmotionalProbeSet.promptVi,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        val rows = uiState.activeEmotionalProbeSet.options.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)) {
                            rows.forEach { rowOptions ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                                ) {
                                    rowOptions.forEach { option ->
                                        EmotionalProbeTile(
                                            option = option,
                                            isSelected = uiState.selectedEmotionalProbeOption == option,
                                            onClick = { viewModel.toggleEmotionalProbeOption(option) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Không bắt buộc — chọn một gợi ý giúp lời luận giải đồng điệu hơn.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Block 3: Câu hỏi hoặc ý định riêng (Không bắt buộc)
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
                                text = "Câu hỏi hoặc ý định riêng (Không bắt buộc)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = uiState.question,
                                onValueChange = viewModel::updateQuestion,
                                minLines = 3,
                                maxLines = 4,
                                placeholder = {
                                    Text(
                                        text = "Viết ngắn gọn điều bạn muốn soi chiếu, hoặc bỏ trống để rút bài theo chủ đề...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 96.dp),
                                shape = RoundedCornerShape(tokens.radiusEditorial),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AntiqueGold,
                                    unfocusedBorderColor = extended.hairlineBorder,
                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                                )
                            )
                            Text(
                                text = "${uiState.question.length} / ${ReadingViewModel.MAX_QUESTION_LENGTH}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = tokens.spaceXs),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CartaviaPrimaryButton(
                            text = "Tiếp tục nghi thức",
                            onClick = {
                                scope.launch {
                                    val isSafe = viewModel.submitIntentionAndLockDraw()
                                    if (isSafe) {
                                        onProceedSafe()
                                    } else {
                                        onCrisisDetected()
                                    }
                                }
                            },
                            isTablet = isTablet
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmotionalProbeTile(
    option: EmotionalProbeOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors

    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(tokens.radiusEditorial),
        color = if (isSelected) extended.surfaceElevated else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(
            width = if (isSelected) tokens.borderAccent else tokens.borderHairline,
            color = if (isSelected) AntiqueGold else extended.hairlineBorder
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = option.labelVi,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected) extended.goldAccent else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
