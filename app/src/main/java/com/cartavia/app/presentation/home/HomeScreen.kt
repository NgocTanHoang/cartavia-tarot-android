package com.cartavia.app.presentation.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.CartaviaLogo
import com.cartavia.app.core.designsystem.component.CartaviaLogoVariant
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.CartaviaSecondaryButton
import com.cartavia.app.core.designsystem.component.CartaviaTextAction
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.CartaviaTheme

@Composable
fun HomeScreen(
    onNavigateToLibrary: () -> Unit,
    onNavigateToReading: () -> Unit,
    onNavigateToQuickReading: () -> Unit = onNavigateToReading,
    onNavigateToJournal: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    nestedScrollConnection: NestedScrollConnection? = null,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens

    BoxWithConstraints(
        modifier = modifier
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
                        bottom = if (nestedScrollConnection != null) 96.dp else tokens.spaceMd
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CartaviaLogo(variant = CartaviaLogoVariant.Compact)
                    CartaviaTextAction(
                        text = "Cài đặt",
                        onClick = onNavigateToSettings
                    )
                }

                RenaissanceDivider(modifier = Modifier.widthIn(max = 200.dp))

                // Daily Draw Hero Card (16.dp padding, consistent SurfaceContainer rhythm)
                HomeFeatureCard(
                    title = "Daily Draw",
                    description = "Không phải để đoán định tương lai, mà là một khoảng lặng " +
                        "để bạn đối thoại trung thực với chính mình qua biểu tượng của những lá bài."
                ) {
                    CartaviaPrimaryButton(
                        text = "Rút nhanh một lá bài",
                        onClick = onNavigateToQuickReading,
                        isTablet = isTablet
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceSm))
                    CartaviaSecondaryButton(
                        text = "Choose Your Spread · Chọn trải bài",
                        onClick = onNavigateToReading,
                        isTablet = isTablet
                    )
                }

                // The Collection Card (consistent SurfaceContainer rhythm)
                HomeFeatureCard(
                    title = "The Collection",
                    description = "Khám phá hệ thống 78 lá bài Tarot cùng nguyên mẫu và câu hỏi tự vấn."
                ) {
                    CartaviaSecondaryButton(
                        text = "Mở The Collection",
                        onClick = onNavigateToLibrary,
                        isTablet = isTablet
                    )
                }

                // The Journal Card (consistent SurfaceContainer rhythm)
                HomeFeatureCard(
                    title = "The Journal",
                    description = "Lưu giữ những suy ngẫm riêng tư ngay trên thiết bị của bạn."
                ) {
                    CartaviaSecondaryButton(
                        text = "Mở The Journal",
                        onClick = onNavigateToJournal,
                        isTablet = isTablet
                    )
                }

                Text(
                    text = "Offline-First · CARTAVIA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun HomeFeatureCard(
    title: String,
    description: String,
    actions: @Composable () -> Unit
) {
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(tokens.radiusSheet),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(tokens.borderHairline, extended.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(tokens.spaceMd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(tokens.spaceXs))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(tokens.spaceMd))
            actions()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenLightPreview() {
    CartaviaTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen(
                onNavigateToLibrary = {},
                onNavigateToReading = {},
                onNavigateToJournal = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenDarkPreview() {
    CartaviaTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeScreen(
                onNavigateToLibrary = {},
                onNavigateToReading = {},
                onNavigateToJournal = {}
            )
        }
    }
}
