package com.cartavia.app.presentation.reading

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
fun ReadingPlaceholderScreen(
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
            Text(text = "Daily Reflection & Spread", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(tokens.spaceSm))
            RenaissanceDivider()
            Spacer(modifier = Modifier.height(tokens.spaceSm))
            Text(
                text = "Trải nghiệm xào bài, rút bài và tổng hợp chiêm nghiệm ngoại tuyến sẽ được triển khai ở Gate G2.",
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
