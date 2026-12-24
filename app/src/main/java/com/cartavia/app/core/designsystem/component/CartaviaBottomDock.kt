package com.cartavia.app.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cartavia.app.core.designsystem.theme.BeVietnamProFamily
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.LocalCartaviaColors

enum class CartaviaDockTab(val labelEn: String) {
    HOME("Home"),
    READING("The Reading"),
    COLLECTION("The Collection"),
    JOURNAL("The Journal")
}

@Stable
class BottomDockScrollState(initialVisible: Boolean = true) {
    var isVisible: Boolean by mutableStateOf(initialVisible)
        private set

    fun show() {
        isVisible = true
    }

    fun hide() {
        isVisible = false
    }

    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < -8f) {
                isVisible = false
            } else if (available.y > 8f) {
                isVisible = true
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            if (consumed.y < -8f || available.y < -8f) {
                isVisible = false
            } else if (consumed.y > 8f || available.y > 8f) {
                isVisible = true
            }
            return Offset.Zero
        }
    }
}

@Composable
fun rememberDockScrollState(): BottomDockScrollState = remember {
    BottomDockScrollState(initialVisible = true)
}

fun resolveDockTabForRoute(routeString: String?): CartaviaDockTab? {
    if (routeString.isNullOrBlank()) return null
    val baseRoute = routeString.substringBefore("?").substringBefore("/")
    return when {
        baseRoute.endsWith(".Home") -> CartaviaDockTab.HOME
        baseRoute.endsWith(".SpreadSelection") -> CartaviaDockTab.READING
        baseRoute.endsWith(".Library") -> CartaviaDockTab.COLLECTION
        baseRoute.endsWith(".Journal") -> CartaviaDockTab.JOURNAL
        else -> null
    }
}

@Composable
fun CartaviaBottomDock(
    selectedTab: CartaviaDockTab,
    isVisible: Boolean,
    onTabSelected: (CartaviaDockTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    val extended = LocalCartaviaColors.current
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(animationSpec = tween(220)) { it } + fadeIn(tween(220)),
        exit = slideOutVertically(animationSpec = tween(220)) { it } + fadeOut(tween(220)),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tag_cartavia_bottom_dock"),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = tokens.elevationFlat,
            shadowElevation = tokens.elevationFlat
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                // Renaissance Architectural Top Border with central 8.dp diamond ornament
                RenaissanceDockTopBorder(
                    lineColor = MaterialTheme.colorScheme.outlineVariant,
                    ornamentColor = extended.ornamentAccent
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tokens.spaceSm, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CartaviaDockTab.entries.forEach { tab ->
                        val isSelected = tab == selectedTab
                        DockTabItem(
                            tab = tab,
                            isSelected = isSelected,
                            ornamentAccent = extended.ornamentAccent,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(tab)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenaissanceDockTopBorder(
    lineColor: Color,
    ornamentColor: Color
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val gap = 10.dp.toPx()
        val r = 4.dp.toPx()

        drawLine(
            color = lineColor,
            start = Offset(0f, cy),
            end = Offset((cx - gap).coerceAtLeast(0f), cy),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = lineColor,
            start = Offset((cx + gap).coerceAtMost(size.width), cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.dp.toPx()
        )

        val diamond = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(
            path = diamond,
            color = ornamentColor,
            style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Miter)
        )
    }
}

@Composable
private fun DockTabItem(
    tab: CartaviaDockTab,
    isSelected: Boolean,
    ornamentAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) ornamentAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "dock_icon_color"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "dock_label_color"
    )
    val strokeWidthDp by animateDpAsState(
        targetValue = if (isSelected) 1.8.dp else 1.3.dp,
        animationSpec = tween(200),
        label = "dock_stroke_width"
    )
    val indicatorSize by animateDpAsState(
        targetValue = if (isSelected) 4.dp else 0.dp,
        animationSpec = tween(200),
        label = "dock_indicator_size"
    )

    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp)
            .testTag("tag_dock_tab_${tab.name}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DockLineArtIcon(
            tab = tab,
            color = iconColor,
            strokeWidth = strokeWidthDp.value,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = tab.labelEn,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = BeVietnamProFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.sp
            ),
            color = labelColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier.height(5.dp),
            contentAlignment = Alignment.Center
        ) {
            if (indicatorSize > 0.5.dp) {
                Canvas(modifier = Modifier.size(indicatorSize)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val path = Path().apply {
                        moveTo(cx, 0f)
                        lineTo(size.width, cy)
                        lineTo(cx, size.height)
                        lineTo(0f, cy)
                        close()
                    }
                    drawPath(path = path, color = ornamentAccent)
                }
            }
        }
    }
}

@Composable
private fun DockLineArtIcon(
    tab: CartaviaDockTab,
    color: Color,
    strokeWidth: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = Stroke(width = strokeWidth.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (tab) {
            CartaviaDockTab.HOME -> {
                // Four-point compass star emblem
                val rOuter = w * 0.44f
                val rInner = w * 0.14f
                val star = Path().apply {
                    moveTo(cx, cy - rOuter)
                    lineTo(cx + rInner, cy - rInner)
                    lineTo(cx + rOuter, cy)
                    lineTo(cx + rInner, cy + rInner)
                    lineTo(cx, cy + rOuter)
                    lineTo(cx - rInner, cy + rInner)
                    lineTo(cx - rOuter, cy)
                    lineTo(cx - rInner, cy - rInner)
                    close()
                }
                drawPath(star, color = color, style = stroke)
                drawCircle(color = color, radius = 1.4.dp.toPx(), center = Offset(cx, cy))
            }

            CartaviaDockTab.READING -> {
                // Tarot card frame with central six-point star
                val cardW = w * 0.62f
                val cardH = h * 0.86f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - cardW / 2f, cy - cardH / 2f),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = stroke
                )
                val r = w * 0.18f
                val t1 = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r * 0.86f, cy + r * 0.5f)
                    lineTo(cx - r * 0.86f, cy + r * 0.5f)
                    close()
                }
                val t2 = Path().apply {
                    moveTo(cx, cy + r)
                    lineTo(cx + r * 0.86f, cy - r * 0.5f)
                    lineTo(cx - r * 0.86f, cy - r * 0.5f)
                    close()
                }
                drawPath(t1, color = color, style = Stroke(width = (strokeWidth * 0.8f).dp.toPx()))
                drawPath(t2, color = color, style = Stroke(width = (strokeWidth * 0.8f).dp.toPx()))
            }

            CartaviaDockTab.COLLECTION -> {
                // Celestial concentric orbit / archive emblem
                drawCircle(
                    color = color,
                    radius = w * 0.40f,
                    center = Offset(cx, cy),
                    style = stroke
                )
                drawCircle(
                    color = color,
                    radius = w * 0.18f,
                    center = Offset(cx, cy),
                    style = stroke
                )
                drawCircle(
                    color = color,
                    radius = 1.6.dp.toPx(),
                    center = Offset(cx + w * 0.28f, cy - h * 0.28f)
                )
            }

            CartaviaDockTab.JOURNAL -> {
                // Archival folio / scroll emblem
                val folioW = w * 0.66f
                val folioH = h * 0.80f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - folioW / 2f, cy - folioH / 2f),
                    size = Size(folioW, folioH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = stroke
                )
                drawLine(
                    color = color,
                    start = Offset(cx - folioW * 0.24f, cy - folioH * 0.18f),
                    end = Offset(cx + folioW * 0.24f, cy - folioH * 0.18f),
                    strokeWidth = (strokeWidth * 0.85f).dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(cx - folioW * 0.24f, cy + folioH * 0.04f),
                    end = Offset(cx + folioW * 0.24f, cy + folioH * 0.04f),
                    strokeWidth = (strokeWidth * 0.85f).dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(cx - folioW * 0.24f, cy + folioH * 0.24f),
                    end = Offset(cx + folioW * 0.08f, cy + folioH * 0.24f),
                    strokeWidth = (strokeWidth * 0.85f).dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
