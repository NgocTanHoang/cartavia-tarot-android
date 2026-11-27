package com.cartavia.app.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.cartavia.app.core.designsystem.component.CartaviaLogo
import com.cartavia.app.core.designsystem.component.CartaviaLogoVariant
import com.cartavia.app.core.designsystem.component.EditorialCard
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.CartaviaTheme

@Composable
fun HomeScreen(
    onNavigateToLibrary: () -> Unit,
    onNavigateToReading: () -> Unit,
    onNavigateToQuickReading: () -> Unit = onNavigateToReading,
    onNavigateToJournal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceXl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(tokens.spaceLg)
    ) {
        CartaviaLogo(variant = CartaviaLogoVariant.Primary)

        RenaissanceDivider()

        EditorialCard(
            modifier = Modifier.fillMaxWidth(),
            showInnerFrame = true
        ) {
            Text(
                text = "Daily Draw",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(tokens.spaceSm))
            Text(
                text = "Không phải để đoán định tương lai, mà là một khoảng lặng " +
                    "để bạn đối thoại trung thực với chính mình qua biểu tượng của những lá bài.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(tokens.spaceMd))
            OutlinedButton(
                onClick = onNavigateToQuickReading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Rút nhanh một lá bài",
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(tokens.spaceSm))
            OutlinedButton(
                onClick = onNavigateToReading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Choose Your Spread · Bắt đầu trải bài",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "The Collection",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(tokens.spaceXs))
            Text(
                text = "Khám phá hệ thống 78 lá bài Tarot cùng nguyên mẫu và câu hỏi tự vấn.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(tokens.spaceMd))
            OutlinedButton(
                onClick = onNavigateToLibrary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Mở The Collection",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        EditorialCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Reading Journal",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(tokens.spaceXs))
            Text(
                text = "Lưu giữ những suy ngẫm riêng tư ngay trên thiết bị của bạn.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(tokens.spaceMd))
            OutlinedButton(
                onClick = onNavigateToJournal,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Mở Reading Journal (G3)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Text(
            text = "Gate G0 · Offline Foundation",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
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
