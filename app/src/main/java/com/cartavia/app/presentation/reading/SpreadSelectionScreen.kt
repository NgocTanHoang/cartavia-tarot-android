package com.cartavia.app.presentation.reading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.CartaviaTextAction
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.domain.model.DeckScope
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.SpreadPosition

@Composable
fun SpreadSelectionScreen(
    viewModel: ReadingViewModel,
    onBack: () -> Unit,
    onProceedToQuestion: () -> Unit,
    nestedScrollConnection: NestedScrollConnection? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val tokens = CartaviaTheme.tokens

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
                        .then(
                            if (nestedScrollConnection != null) {
                                Modifier.nestedScroll(nestedScrollConnection)
                            } else {
                                Modifier
                            }
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = tokens.spaceLg,
                            end = tokens.spaceLg,
                            top = tokens.spaceMd,
                            bottom = if (nestedScrollConnection != null) 104.dp else tokens.spaceMd
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Choose Your Spread",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Chọn cấu trúc trải bài phù hợp với tâm thế lúc này",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CartaviaTextAction(
                            text = "Quay lại",
                            onClick = onBack
                        )
                    }

                    RenaissanceDivider()

                    // Compact 40.dp DeckScope segmented selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                    ) {
                        DeckScope.entries.forEach { scope ->
                            val selected = uiState.deckScope == scope
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.selectDeckScope(scope) },
                                label = {
                                    Text(
                                        text = scope.labelVi,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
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
                                    borderColor = CartaviaTheme.extendedColors.hairlineBorder,
                                    selectedBorderColor = Bordeaux
                                )
                            )
                        }
                    }

                    uiState.availableSpreads.forEach { spread ->
                        val isSelected = uiState.selectedSpread?.type == spread.type
                        SpreadOptionCard(
                            spread = spread,
                            isSelected = isSelected,
                            onClick = { viewModel.selectSpread(spread.type) }
                        )
                    }

                    Spacer(modifier = Modifier.height(tokens.spaceXs))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CartaviaPrimaryButton(
                            text = "Tiếp tục đặt ý định",
                            onClick = onProceedToQuestion,
                            isTablet = isTablet
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpreadOptionCard(
    spread: SpreadDefinition,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(tokens.radiusCard),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(
            width = if (isSelected) tokens.borderAccent else tokens.borderHairline,
            color = if (isSelected) AntiqueGold else extended.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpreadGeometricDiagram(
                positions = spread.positions,
                isSelected = isSelected,
                modifier = Modifier.size(width = 36.dp, height = 44.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = spread.type.titleEn,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(tokens.spaceSm))
                    Text(
                        text = "${spread.type.cardCount} lá",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) extended.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = spread.type.subtitleVi,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SpreadGeometricDiagram(
    positions: List<SpreadPosition>,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isSelected) AntiqueGold else CartaviaTheme.extendedColors.hairlineBorder
    Canvas(modifier = modifier) {
        val cardW = if (positions.size >= 5) size.width * 0.22f else size.width * 0.26f
        val cardH = if (positions.size >= 5) size.height * 0.28f else size.height * 0.62f
        val stroke = Stroke(width = 1.5.dp.toPx())
        val radius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())

        if (positions.size >= 5) {
            drawLine(
                color = lineColor.copy(alpha = 0.55f),
                start = Offset(size.width * 0.16f, size.height * 0.50f),
                end = Offset(size.width * 0.84f, size.height * 0.50f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = lineColor.copy(alpha = 0.55f),
                start = Offset(size.width * 0.50f, size.height * 0.14f),
                end = Offset(size.width * 0.50f, size.height * 0.86f),
                strokeWidth = 1.dp.toPx()
            )
        }

        positions.forEach { pos ->
            val cx = size.width * pos.normalizedX
            val cy = size.height * pos.normalizedY
            drawRoundRect(
                color = lineColor,
                topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f),
                size = Size(cardW, cardH),
                cornerRadius = radius,
                style = stroke
            )
        }
    }
}
