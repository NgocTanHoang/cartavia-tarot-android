package com.cartavia.app.presentation.reading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.domain.model.SpreadDefinition
import com.cartavia.app.domain.model.SpreadType

@Composable
fun SpreadSelectionScreen(
    viewModel: ReadingViewModel,
    onBack: () -> Unit,
    onProceedToQuestion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val tokens = CartaviaTheme.tokens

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

            uiState.availableSpreads.forEach { spread ->
                val isSelected = uiState.selectedSpread?.type == spread.type
                SpreadOptionCard(
                    spread = spread,
                    isSelected = isSelected,
                    onClick = { viewModel.selectSpread(spread.type) }
                )
            }

            Spacer(modifier = Modifier.height(tokens.spaceSm))

            Button(
                onClick = onProceedToQuestion,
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
                    text = "Tiếp tục đặt ý định",
                    style = MaterialTheme.typography.labelLarge
                )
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
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(tokens.radiusCard),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isSelected) tokens.borderAccent else tokens.borderHairline,
            color = if (isSelected) AntiqueGold else extended.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(tokens.spaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpreadGeometricDiagram(
                spreadType = spread.type,
                isSelected = isSelected,
                modifier = Modifier.size(width = 76.dp, height = 56.dp)
            )
            Spacer(modifier = Modifier.width(tokens.spaceMd))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)
            ) {
                Text(
                    text = spread.type.titleEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.goldAccent
                )
                Text(
                    text = spread.type.titleVi,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = spread.type.subtitleVi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${spread.type.cardCount} lá bài",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SpreadGeometricDiagram(
    spreadType: SpreadType,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isSelected) AntiqueGold else CartaviaTheme.extendedColors.hairlineBorder
    Canvas(modifier = modifier) {
        val cardW = size.width * 0.24f
        val cardH = size.height * 0.78f
        val cy = size.height / 2f
        val stroke = Stroke(width = 1.2.dp.toPx())
        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())

        when (spreadType) {
            SpreadType.DAILY_REFLECTION -> {
                val left = (size.width - cardW) / 2f
                val top = cy - cardH / 2f
                drawRoundRect(
                    color = lineColor,
                    topLeft = Offset(left, top),
                    size = Size(cardW, cardH),
                    cornerRadius = radius,
                    style = stroke
                )
            }

            SpreadType.THREE_CARD_FLOW -> {
                val gap = size.width * 0.08f
                val totalW = cardW * 3 + gap * 2
                val startX = (size.width - totalW) / 2f
                val top = cy - cardH / 2f
                drawLine(
                    color = lineColor.copy(alpha = 0.5f),
                    start = Offset(startX, cy),
                    end = Offset(startX + totalW, cy),
                    strokeWidth = 0.8.dp.toPx()
                )
                repeat(3) { i ->
                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(startX + i * (cardW + gap), top),
                        size = Size(cardW, cardH),
                        cornerRadius = radius,
                        style = stroke
                    )
                }
            }

            SpreadType.MIND_BODY_SPIRIT -> {
                val gap = size.width * 0.08f
                val totalW = cardW * 3 + gap * 2
                val startX = (size.width - totalW) / 2f
                val offsetsY = listOf(0.14f, 0.04f, 0.14f)
                repeat(3) { i ->
                    drawRoundRect(
                        color = lineColor,
                        topLeft = Offset(startX + i * (cardW + gap), size.height * offsetsY[i]),
                        size = Size(cardW, cardH * 0.9f),
                        cornerRadius = radius,
                        style = stroke
                    )
                }
            }
        }
    }
}
