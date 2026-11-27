package com.cartavia.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.cartavia.app.core.designsystem.theme.CartaviaTheme

@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    showInnerFrame: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = CartaviaTheme.tokens
    val extendedColors = CartaviaTheme.extendedColors
    val outerShape = RoundedCornerShape(tokens.radiusCard)
    val innerShape = RoundedCornerShape(tokens.radiusEditorial)

    Surface(
        modifier = modifier,
        shape = outerShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(tokens.borderHairline, extendedColors.hairlineBorder)
    ) {
        val innerModifier = if (showInnerFrame) {
            Modifier
                .padding(tokens.spaceSm)
                .border(
                    width = tokens.borderHairline,
                    color = extendedColors.hairlineBorder.copy(alpha = 0.65f),
                    shape = innerShape
                )
                .padding(tokens.spaceMd)
        } else {
            Modifier.padding(tokens.spaceMd)
        }
        Column(modifier = innerModifier, content = content)
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorialCardLightPreview() {
    CartaviaTheme(darkTheme = false) {
        Box(modifier = Modifier.padding(CartaviaTheme.tokens.spaceMd)) {
            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                showInnerFrame = true
            ) {
                Text(
                    text = "Daily Reflection",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Một khoảnh khắc tĩnh lặng để lắng nghe chính mình.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorialCardDarkPreview() {
    CartaviaTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(CartaviaTheme.tokens.spaceMd)) {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    showInnerFrame = true
                ) {
                    Text(
                        text = "Daily Reflection",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Một khoảnh khắc tĩnh lặng để lắng nghe chính mình.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
