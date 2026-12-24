package com.cartavia.app.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cartavia.app.R
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.LocalCartaviaColors

@Composable
fun RenaissanceDivider(
    modifier: Modifier = Modifier
) {
    val extended = LocalCartaviaColors.current
    val lineColor = extended.hairlineBorder
    val starColor = extended.ornamentAccent
    val starStrokeWidth = if (extended.isDark) 1.2.dp else 1.4.dp
    val description = stringResource(id = R.string.cd_renaissance_divider)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
            .semantics { contentDescription = description }
    ) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val gap = 16.dp.toPx()
        val starRadius = 6.dp.toPx()
        val innerRadius = 2.2.dp.toPx()

        drawLine(
            color = lineColor,
            start = Offset(0f, centerY),
            end = Offset((centerX - gap).coerceAtLeast(0f), centerY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = lineColor,
            start = Offset((centerX + gap).coerceAtMost(size.width), centerY),
            end = Offset(size.width, centerY),
            strokeWidth = 1.dp.toPx()
        )

        val starPath = Path().apply {
            moveTo(centerX, centerY - starRadius)
            lineTo(centerX + innerRadius, centerY - innerRadius)
            lineTo(centerX + starRadius, centerY)
            lineTo(centerX + innerRadius, centerY + innerRadius)
            lineTo(centerX, centerY + starRadius)
            lineTo(centerX - innerRadius, centerY + innerRadius)
            lineTo(centerX - starRadius, centerY)
            lineTo(centerX - innerRadius, centerY - innerRadius)
            close()
        }
        drawPath(
            path = starPath,
            color = starColor,
            style = Stroke(width = starStrokeWidth.toPx(), join = StrokeJoin.Round)
        )
        drawCircle(
            color = starColor,
            radius = 1.4.dp.toPx(),
            center = Offset(centerX, centerY)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RenaissanceDividerPreview() {
    CartaviaTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            RenaissanceDivider(
                modifier = Modifier.padding(CartaviaTheme.tokens.spaceMd)
            )
        }
    }
}
