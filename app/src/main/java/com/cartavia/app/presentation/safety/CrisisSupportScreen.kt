package com.cartavia.app.presentation.safety

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.EditorialCard
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.Olive

private data class SupportHotline(
    val title: String,
    val description: String,
    val displayNumber: String,
    val dialNumber: String
)

private val VietnamSupportHotlines = listOf(
    SupportHotline(
        title = "Tổng đài Quốc gia Bảo vệ Trẻ em & Hỗ trợ Tâm lý",
        description = "Miễn phí, 24/7 trên toàn quốc",
        displayNumber = "111",
        dialNumber = "111"
    ),
    SupportHotline(
        title = "Đường dây nóng Ngày Mai (Hỗ trợ tâm lý & trầm cảm)",
        description = "Lắng nghe an toàn và bảo mật",
        displayNumber = "096 306 1414",
        dialNumber = "0963061414"
    ),
    SupportHotline(
        title = "Cấp cứu Y tế khẩn cấp",
        description = "Hỗ trợ y tế khẩn cấp 24/7",
        displayNumber = "115",
        dialNumber = "115"
    )
)

@Composable
fun CrisisSupportScreen(
    onReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    val context = LocalContext.current

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceXl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
        ) {
            Text(
                text = "Bạn không đơn độc lúc này",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            RenaissanceDivider()

            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                showInnerFrame = true
            ) {
                Text(
                    text = "Có vẻ bạn đang trải qua một giai đoạn rất nặng nề. Những lá bài không thể gánh vác thay bạn lúc này, nhưng luôn có những người sẵn sàng lắng nghe một cách an toàn và bảo mật.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            VietnamSupportHotlines.forEach { hotline ->
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = hotline.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceXs))
                    Text(
                        text = hotline.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceMd))
                    Button(
                        onClick = {
                            val dialIntent = Intent(
                                Intent.ACTION_DIAL,
                                Uri.parse("tel:${hotline.dialNumber}")
                            )
                            context.startActivity(dialIntent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(tokens.radiusEditorial),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Olive,
                            contentColor = Ivory
                        )
                    ) {
                        Text(
                            text = "Gọi hỗ trợ: ${hotline.displayNumber}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(tokens.spaceSm))

            OutlinedButton(
                onClick = onReturnHome,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(tokens.radiusEditorial),
                border = BorderStroke(
                    width = tokens.borderHairline,
                    color = CartaviaTheme.extendedColors.hairlineBorder
                )
            ) {
                Text(
                    text = "Quay lại màn hình chính",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CrisisSupportScreenPreview() {
    CartaviaTheme(darkTheme = true) {
        CrisisSupportScreen(onReturnHome = {})
    }
}
