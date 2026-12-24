package com.cartavia.app.presentation.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.sp
import com.cartavia.app.core.designsystem.component.CartaviaLogo
import com.cartavia.app.core.designsystem.component.CartaviaLogoVariant
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory

@Composable
fun LegalDisclaimerScreen(
    onConfirmAccepted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors
    var isAgreed by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            val isTablet = maxWidth >= 600.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Scrollable Legal Clauses
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceMd),
                        verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
                    ) {
                        CartaviaLogo(
                            variant = CartaviaLogoVariant.Compact,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )

                        RenaissanceDivider(modifier = Modifier.widthIn(max = 200.dp))

                        Text(
                            text = "Nguyên tắc trải nghiệm & Miễn trừ trách nhiệm",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )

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
                                verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
                            ) {
                                DisclaimerClause(
                                    title = "1. Mục đích tham khảo & Giải trí tinh thần",
                                    body = "Cartavia là không gian nghệ thuật và chiêm nghiệm tâm lý nhẹ nhàng, hỗ trợ tự quan sát cảm xúc; không phải lời tiên tri hay khẳng định tuyệt đối về tương lai."
                                )
                                DisclaimerClause(
                                    title = "2. Không thay thế chuyên gia",
                                    body = "Nội dung trong ứng dụng (bao gồm luận giải tự động và AI) không mang tính chất tư vấn, chẩn đoán hay điều trị y tế, tâm lý, pháp lý hoặc tài chính, và không thay thế ý kiến của bác sĩ hay chuyên gia."
                                )
                                DisclaimerClause(
                                    title = "3. Quyền tự quyết cá nhân",
                                    body = "Người dùng hoàn toàn tự chịu trách nhiệm đối với mọi lựa chọn và quyết định trong cuộc sống."
                                )
                                DisclaimerClause(
                                    title = "4. Cam kết an toàn",
                                    body = "Nghiêm cấm sử dụng ứng dụng cho mục đích kích động bạo lực, tự làm tổn thương bản thân, mê tín dị đoan hoặc vi phạm pháp luật."
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(tokens.spaceSm))
                    }
                }

                // Pinned Sticky Bottom Legal Consent Footer
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = tokens.elevationFlat,
                    shadowElevation = tokens.elevationFlat
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalDivider(
                            thickness = tokens.borderHairline,
                            color = extended.hairlineBorder
                        )
                        Column(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .padding(horizontal = tokens.spaceLg, vertical = tokens.spaceMd),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Checkbox) { isAgreed = !isAgreed }
                                    .padding(vertical = tokens.spaceXs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isAgreed,
                                    onCheckedChange = { isAgreed = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Bordeaux,
                                        uncheckedColor = extended.hairlineBorder,
                                        checkmarkColor = Ivory
                                    )
                                )
                                Spacer(modifier = Modifier.width(tokens.spaceXs))
                                Text(
                                    text = "Tôi xác nhận mình từ 16 tuổi trở lên, đã đọc và đồng ý rằng Cartavia chỉ mang tính chất tham khảo, giải trí tinh thần nhẹ nhàng và không thay thế lời khuyên chuyên gia.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            CartaviaPrimaryButton(
                                text = "Đồng ý & Bắt đầu trải nghiệm",
                                onClick = onConfirmAccepted,
                                enabled = isAgreed,
                                isTablet = isTablet
                            )
                        }
                    }
                }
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
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = CartaviaTheme.extendedColors.goldAccent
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
