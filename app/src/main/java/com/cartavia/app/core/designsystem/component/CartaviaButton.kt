package com.cartavia.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.theme.CartaviaTheme

@Composable
fun CartaviaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isTablet: Boolean = false
) {
    val tokens = CartaviaTheme.tokens
    val widthModifier = if (isTablet) {
        modifier.widthIn(min = 220.dp, max = 320.dp)
    } else {
        modifier.fillMaxWidth()
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = widthModifier.height(tokens.minTouchTarget),
        shape = RoundedCornerShape(tokens.radiusEditorial),
        border = null,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = tokens.elevationFlat,
            pressedElevation = tokens.elevationFlat,
            disabledElevation = tokens.elevationFlat
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surface,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CartaviaSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isTablet: Boolean = false
) {
    val tokens = CartaviaTheme.tokens
    val widthModifier = if (isTablet) {
        modifier.widthIn(min = 220.dp, max = 320.dp)
    } else {
        modifier.fillMaxWidth()
    }

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = widthModifier.height(44.dp),
        shape = RoundedCornerShape(tokens.radiusEditorial),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        border = BorderStroke(
            width = tokens.borderHairline,
            color = CartaviaTheme.extendedColors.hairlineBorder
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.onBackground,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CartaviaTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false
) {
    val contentColor = if (isActive) {
        CartaviaTheme.extendedColors.goldAccent
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    TextButton(
        onClick = onClick,
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
