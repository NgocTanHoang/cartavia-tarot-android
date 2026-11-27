package com.cartavia.app.presentation.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.cartavia.app.core.designsystem.component.CartaviaLogo
import com.cartavia.app.core.designsystem.component.CartaviaLogoVariant
import com.cartavia.app.core.designsystem.component.EditorialCard
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.MutedStone

@Composable
fun LegalDisclaimerScreen(
    onConfirmAccepted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    var isAgreed by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceXl),
            verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
        ) {
            CartaviaLogo(
                variant = CartaviaLogoVariant.Compact,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            RenaissanceDivider()

            Text(
                text = "NGUYÊN TẮC TRẢI NGHIỆM & MIỄN TRỪ TRÁCH NHIỆM",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                showInnerFrame = true
            ) {
                DisclaimerClause(
                    title = "1. Mục đích tham khảo & Giải trí tinh thần",
                    body = "Cartavia là không gian nghệ thuật và chiêm nghiệm tâm lý nhẹ nhàng, hỗ trợ tự quan sát cảm xúc; không phải lời tiên tri hay khẳng định tuyệt đối về tương lai."
                )
                Spacer(modifier = Modifier.height(tokens.spaceMd))
                DisclaimerClause(
                    title = "2. Không thay thế chuyên gia",
                    body = "Nội dung trong ứng dụng (bao gồm luận giải tự động và AI) không mang tính chất tư vấn, chẩn đoán hay điều trị y tế, tâm lý, pháp lý hoặc tài chính, và không thay thế ý kiến của bác sĩ hay chuyên gia."
                )
                Spacer(modifier = Modifier.height(tokens.spaceMd))
                DisclaimerClause(
                    title = "3. Quyền tự quyết cá nhân",
                    body = "Người dùng hoàn toàn tự chịu trách nhiệm đối với mọi lựa chọn và quyết định trong cuộc sống."
                )
                Spacer(modifier = Modifier.height(tokens.spaceMd))
                DisclaimerClause(
                    title = "4. Cam kết an toàn",
                    body = "Nghiêm cấm sử dụng ứng dụng cho mục đích kích động bạo lực, tự làm tổn thương bản thân, mê tín dị đoan hoặc vi phạm pháp luật."
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Checkbox) { isAgreed = !isAgreed },
                shape = RoundedCornerShape(tokens.radiusEditorial),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = tokens.borderHairline,
                    color = if (isAgreed) AntiqueGold else CartaviaTheme.extendedColors.hairlineBorder
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tokens.spaceSm, vertical = tokens.spaceSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isAgreed,
                        onCheckedChange = { isAgreed = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Bordeaux,
                            uncheckedColor = AntiqueGold,
                            checkmarkColor = Ivory
                        )
                    )
                    Spacer(modifier = Modifier.width(tokens.spaceXs))
                    Text(
                        text = "Tôi xác nhận mình từ 16 tuổi trở lên, đã đọc và đồng ý rằng Cartavia chỉ mang tính chất tham khảo, giải trí tinh thần nhẹ nhàng và không thay thế lời khuyên chuyên gia.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(tokens.spaceXs))

            Button(
                onClick = onConfirmAccepted,
                enabled = isAgreed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(tokens.radiusEditorial),
                border = BorderStroke(
                    width = tokens.borderHairline,
                    color = if (isAgreed) AntiqueGold else MutedStone.copy(alpha = 0.4f)
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Bordeaux,
                    contentColor = Ivory,
                    disabledContainerColor = MaterialTheme.colorScheme.surface,
                    disabledContentColor = MutedStone
                )
            ) {
                Text(
                    text = "Đồng ý & Bắt đầu trải nghiệm",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun DisclaimerClause(
    title: String,
    body: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AntiqueGold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LegalDisclaimerScreenDarkPreview() {
    CartaviaTheme(darkTheme = true) {
        LegalDisclaimerScreen(onConfirmAccepted = {})
    }
}
