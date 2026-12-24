package com.cartavia.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.cartavia.app.core.designsystem.theme.CartaviaTheme

/**
 * Localized archival Pergamena inset panel with dark Nero ink typography
 * for high-importance reflection prompts and suggested_action blocks.
 */
@Composable
fun EditorialInsetPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = CartaviaTheme.extendedColors.sageCalm.copy(alpha = 0.6f),
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.radiusEditorial),
        color = extended.surfaceEditorialInset,
        contentColor = extended.onEditorialInset,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(tokens.borderHairline, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(tokens.spaceMd),
            content = content
        )
    }
}
