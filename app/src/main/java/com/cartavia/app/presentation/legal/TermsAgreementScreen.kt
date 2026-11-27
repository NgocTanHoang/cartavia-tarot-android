package com.cartavia.app.presentation.legal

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
import com.cartavia.app.core.designsystem.theme.Nero

@Composable
fun TermsAgreementScreen(
    onConfirmAccepted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    var isDisclaimerChecked by rememberSaveable { mutableStateOf(false) }
    var isAge16Confirmed by rememberSaveable { mutableStateOf(false) }
    val canProceed = isDisclaimerChecked && isAge16Confirmed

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

            Text(
                text = "Chào mừng bạn đến với Cartavia. Trước khi bắt đầu hành trình chiêm nghiệm qua những lá bài, xin vui lòng đọc và xác nhận các nguyên tắc sau:",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            EditorialCard(
                modifier = Modifier.fillMaxWidth(),
                showInnerFrame = true
            ) {
                LegalPrincipleItem(
                    title = "Mục đích tham khảo & Giải trí tinh thần",
                    body = "Cartavia được thiết kế như một không gian nghệ thuật và giải trí tâm lý nhẹ nhàng, hỗ trợ bạn tự quan sát cảm xúc và suy ngẫm cá nhân. Các thông điệp trong ứng dụng không phải là lời tiên tri hay sự khẳng định tuyệt đối về tương lai."
                )
                Spacer(modifier = Modifier.height(tokens.spaceMd))
                LegalPrincipleItem(
                    title = "Không thay thế chuyên gia",
                    body = "Nội dung từ Cartavia (bao gồm cả phần luận giải tự động và AI) không mang tính chất tư vấn, chẩn đoán hay điều trị y tế, tâm lý, pháp lý hoặc tài chính, và không thể thay thế lời khuyên của bác sĩ, chuyên gia tâm lý hay các cơ quan chuyên môn."
                )
                Spacer(modifier = Modifier.height(tokens.spaceMd))
                LegalPrincipleItem(
                    title = "Quyền tự quyết của người dùng",
                    body = "Bạn hoàn toàn tự chịu trách nhiệm đối với mọi suy nghĩ, lựa chọn và quyết định trong cuộc sống của mình."
                )
                Spacer(modifier = Modifier.height(tokens.spaceMd))
                LegalPrincipleItem(
                    title = "Cam kết an toàn cộng đồng",
                    body = "Nghiêm cấm sử dụng ứng dụng cho các mục đích kích động bạo lực, tự làm tổn thương bản thân, truyền bá mê tín dị đoan hoặc các hành vi vi phạm pháp luật và trật tự an toàn xã hội."
                )
            }

            AgreementCheckboxRow(
                checked = isDisclaimerChecked,
                onCheckedChange = { isDisclaimerChecked = it },
                label = "Tôi đã đọc, hiểu rõ và đồng ý rằng Cartavia chỉ mang tính chất tham khảo, giải trí tinh thần nhẹ nhàng và không thay thế ý kiến chuyên gia."
            )

            AgreementCheckboxRow(
                checked = isAge16Confirmed,
                onCheckedChange = { isAge16Confirmed = it },
                label = "Tôi xác nhận mình từ 16 tuổi trở lên (hoặc đã có sự đồng ý của người giám hộ hợp pháp)."
            )

            Spacer(modifier = Modifier.height(tokens.spaceSm))

            Button(
                onClick = onConfirmAccepted,
                enabled = canProceed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(tokens.radiusEditorial),
                border = BorderStroke(
                    width = tokens.borderHairline,
                    color = if (canProceed) AntiqueGold else MutedStone.copy(alpha = 0.4f)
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
private fun LegalPrincipleItem(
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

@Composable
private fun AgreementCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String
) {
    val tokens = CartaviaTheme.tokens
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) },
        shape = RoundedCornerShape(tokens.radiusEditorial),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = tokens.borderHairline,
            color = if (checked) AntiqueGold else CartaviaTheme.extendedColors.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.spaceSm, vertical = tokens.spaceSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = Bordeaux,
                    uncheckedColor = AntiqueGold,
                    checkmarkColor = Ivory
                )
            )
            Spacer(modifier = Modifier.width(tokens.spaceXs))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun TermsAgreementScreenDarkPreview() {
    CartaviaTheme(darkTheme = true) {
        TermsAgreementScreen(onConfirmAccepted = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun TermsAgreementScreenLightPreview() {
    CartaviaTheme(darkTheme = false) {
        TermsAgreementScreen(onConfirmAccepted = {})
    }
}
