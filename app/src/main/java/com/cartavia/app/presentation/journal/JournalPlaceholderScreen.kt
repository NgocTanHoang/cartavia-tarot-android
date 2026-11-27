package com.cartavia.app.presentation.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.cartavia.app.core.designsystem.component.EditorialCard
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.CartaviaTheme

@Composable
fun JournalPlaceholderScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(tokens.spaceLg),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EditorialCard(
            modifier = Modifier.fillMaxWidth(),
            showInnerFrame = true
        ) {
            Text(text = "Reading Journal", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(tokens.spaceSm))
            RenaissanceDivider()
            Spacer(modifier = Modifier.height(tokens.spaceSm))
            Text(
                text = "Nhật ký chiêm nghiệm lưu trữ cục bộ bằng Room sẽ được triển khai ở Gate G3.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(tokens.spaceMd))
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Quay lại", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
