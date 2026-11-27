package com.cartavia.app.presentation.reading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.EditorialCard
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.MutedStone
import com.cartavia.app.domain.engine.ReadingFocus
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
    val scope = rememberCoroutineScope()

    val focusTopics = listOf(
        ReadingFocus.GENERAL to "Tổng quan",
        ReadingFocus.LOVE to "Tình cảm",
        ReadingFocus.CAREER to "Sự nghiệp"
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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
                        text = uiState.selectedSpread?.type?.titleVi ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CartaviaTheme.extendedColors.goldAccent
                    )
                }
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(tokens.minTouchTarget),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    border = BorderStroke(
                        tokens.borderHairline,
                        CartaviaTheme.extendedColors.hairlineBorder
                    )
                ) {
                    Text(text = "Quay lại", style = MaterialTheme.typography.labelLarge)
                }
            }

            RenaissanceDivider()

            EditorialCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Chủ đề chiêm nghiệm",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(tokens.spaceSm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                ) {
                    focusTopics.forEach { (focus, label) ->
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
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(tokens.radiusEditorial),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Bordeaux,
                                selectedLabelColor = Ivory,
                                containerColor = MaterialTheme.colorScheme.background,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = CartaviaTheme.extendedColors.hairlineBorder,
                                selectedBorderColor = AntiqueGold
                            )
                        )
                    }
                }
            }

            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                showInnerFrame = true
            ) {
                Text(
                    text = "Đặt câu hỏi hoặc ý định",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(tokens.spaceSm))
                OutlinedTextField(
                    value = uiState.question,
                    onValueChange = viewModel::updateQuestion,
                    minLines = 3,
                    maxLines = 5,
                    placeholder = {
                        Text(
                            text = "Điều gì đang khiến bạn suy ngẫm lúc này? (Có thể bỏ trống)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedStone
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = CartaviaTheme.extendedColors.hairlineBorder,
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    )
                )
                Spacer(modifier = Modifier.height(tokens.spaceXs))
                Text(
                    text = "${uiState.question.length} / ${ReadingViewModel.MAX_QUESTION_LENGTH}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedStone,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            Spacer(modifier = Modifier.height(tokens.spaceSm))

            Button(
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
                    text = "Tiếp tục nghi thức",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
