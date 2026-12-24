package com.cartavia.app.presentation.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cartavia.app.core.designsystem.component.CartaviaSecondaryButton
import com.cartavia.app.core.designsystem.component.CartaviaTextAction
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.BurnishedBronzeGold
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.ChampagneGold
import com.cartavia.app.core.designsystem.theme.FlorentineVellum
import com.cartavia.app.core.designsystem.theme.LocalCartaviaColors
import com.cartavia.app.core.designsystem.theme.WarmObsidian
import com.cartavia.app.core.theme.AiRoutingMode
import com.cartavia.app.core.theme.ThemeMode
import com.cartavia.app.data.local.slm.SlmModelCatalog
import com.cartavia.app.data.local.slm.SlmRamTier

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenLegalDisclaimer: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val currentMode by viewModel.themeMode.collectAsState()
    val useAiInterpretation by viewModel.useAiInterpretation.collectAsState()
    val customGeminiApiKey by viewModel.customGeminiApiKey.collectAsState()
    val useLocalSlm by viewModel.useLocalSlm.collectAsState()
    val selectedSlmModelId by viewModel.selectedSlmModelId.collectAsState()
    val slmUseGpuBackend by viewModel.slmUseGpuBackend.collectAsState()
    val isRunningSlmCheck by viewModel.isRunningSlmCheck.collectAsState()
    val slmBenchmarkReport by viewModel.slmBenchmarkReport.collectAsState()
    val aiRoutingMode by viewModel.aiRoutingMode.collectAsState()
    val enableJournalPersonalization by viewModel.enableJournalPersonalization.collectAsState()
    var showApiKey by remember { mutableStateOf(false) }
    val tokens = CartaviaTheme.tokens
    val extended = LocalCartaviaColors.current

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    CartaviaTextAction(
                        text = "Quay lại",
                        onClick = onBack
                    )
                }

                RenaissanceDivider()

                // Theme Switcher Section
                Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)) {
                    Text(
                        text = "Chế độ hiển thị",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Lựa chọn sắc thái nền tối dịu mắt hoặc giấy cổ điển phù hợp với ánh sáng xung quanh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ThemeOptionCard(
                        title = "Tối · Warm Obsidian",
                        subtitle = "Nền than trầm ấm kết hợp họa tiết vàng sâm-panh sáng dịu",
                        swatchBackground = WarmObsidian,
                        swatchAccent = ChampagneGold,
                        isSelected = currentMode == ThemeMode.DARK,
                        onClick = { viewModel.selectThemeMode(ThemeMode.DARK) }
                    )

                    ThemeOptionCard(
                        title = "Sáng · Florentine Vellum",
                        subtitle = "Giấy vellum ấm không chói cùng họa tiết đồng khắc nét đậm",
                        swatchBackground = FlorentineVellum,
                        swatchAccent = BurnishedBronzeGold,
                        isSelected = currentMode == ThemeMode.LIGHT,
                        onClick = { viewModel.selectThemeMode(ThemeMode.LIGHT) }
                    )

                    ThemeOptionCard(
                        title = "Theo hệ thống",
                        subtitle = "Tự động chuyển đổi theo cài đặt sáng/tối của thiết bị",
                        swatchBackground = MaterialTheme.colorScheme.surfaceContainerHigh,
                        swatchAccent = extended.ornamentAccent,
                        isSelected = currentMode == ThemeMode.SYSTEM,
                        onClick = { viewModel.selectThemeMode(ThemeMode.SYSTEM) }
                    )
                }

                RenaissanceDivider()

                // Interpretation & Privacy Section
                val visibleModes = remember(viewModel.isDeepReadingConfigured, viewModel.isExperimentalSlmAvailable) {
                    AiRoutingMode.entries.filter { mode ->
                        when (mode) {
                            AiRoutingMode.ONLINE_DEEP -> viewModel.isDeepReadingConfigured
                            AiRoutingMode.LOCAL_SLM -> viewModel.isExperimentalSlmAvailable
                            AiRoutingMode.AUTO, AiRoutingMode.OFFLINE_RULES -> true
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)) {
                    Text(
                        text = "Chế độ luận giải & Quyền riêng tư",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Trải bài tiêu chuẩn vận hành hoàn toàn ngoại tuyến trên thiết bị, không cần kết nối mạng hay tải mô hình.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(visibleModes, key = { it.name }) { mode ->
                            val isSelected = aiRoutingMode == mode ||
                                (mode == AiRoutingMode.AUTO && aiRoutingMode == AiRoutingMode.LOCAL_SLM && !viewModel.isExperimentalSlmAvailable)
                            val displayLabel = when (mode) {
                                AiRoutingMode.AUTO -> "Luận giải tiêu chuẩn"
                                AiRoutingMode.OFFLINE_RULES -> "Xử lý hoàn toàn trên thiết bị"
                                AiRoutingMode.ONLINE_DEEP -> "Luận giải chuyên sâu"
                                AiRoutingMode.LOCAL_SLM -> "AI Thiết bị (Thử nghiệm)"
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectAiRoutingMode(mode) },
                                label = {
                                    Text(
                                        text = displayLabel,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                shape = RoundedCornerShape(tokens.radiusEditorial),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = extended.hairlineBorder,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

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
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(tokens.spaceMd),
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Cá nhân hóa từ nhật ký",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Sử dụng những trải bài đã lưu trên thiết bị để điều chỉnh gợi ý chiêm nghiệm và hạn chế nội dung lặp lại.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(tokens.spaceSm))
                                Switch(
                                    checked = enableJournalPersonalization,
                                    onCheckedChange = viewModel::setEnableJournalPersonalization,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }

                            if (viewModel.isDeepReadingConfigured) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Cho phép Luận giải chuyên sâu (Đám mây)",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Chỉ kích hoạt khi chọn chế độ Luận giải chuyên sâu; tự động chuyển về Offline nếu mất mạng.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(tokens.spaceSm))
                                    Switch(
                                        checked = useAiInterpretation,
                                        onCheckedChange = viewModel::setUseAiInterpretation,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }

                            if (viewModel.isExperimentalSlmAvailable) {
                                OutlinedTextField(
                                    value = customGeminiApiKey,
                                    onValueChange = viewModel::updateCustomGeminiApiKey,
                                    singleLine = true,
                                    label = {
                                        Text(
                                            text = "Khóa Gemini API (Developer Debug)",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    placeholder = {
                                        Text(
                                            text = "Để trống để dùng cấu hình mặc định",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    visualTransformation = if (showApiKey) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        CartaviaTextAction(
                                            text = if (showApiKey) "Ẩn" else "Hiện",
                                            onClick = { showApiKey = !showApiKey }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(tokens.radiusEditorial),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = extended.ornamentAccent,
                                        unfocusedBorderColor = extended.hairlineBorder,
                                        focusedContainerColor = MaterialTheme.colorScheme.background,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                                    )
                                )
                            }
                        }
                    }
                }

                if (viewModel.isExperimentalSlmAvailable) {
                    RenaissanceDivider()

                    // Experimental Tier 2 Local SLM Section (Debug / Developer only)
                    val ramProfile = viewModel.ramProfile
                    val tierLabel = if (ramProfile.tier == SlmRamTier.LOW_RAM) {
                        "Tiết kiệm RAM (≤4GB)"
                    } else {
                        "Hiệu năng cao (6GB+)"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)) {
                        Text(
                            text = "Thử nghiệm Developer: Local SLM",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "LiteRT-LM trên thiết bị ($tierLabel · ${ramProfile.maxContextTokens} ngữ cảnh · ${ramProfile.maxOutputTokens} đầu ra · 1 yêu cầu đồng thời). RAM thiết bị: ${viewModel.deviceTotalRamMb} MB.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(tokens.spaceMd),
                                verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Bật Local SLM thử nghiệm",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Tự giải phóng bộ nhớ nếu PSS vượt ${ramProfile.hardPssCeilingMb} MB",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = useLocalSlm,
                                        onCheckedChange = viewModel::setUseLocalSlm,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                                    contentPadding = PaddingValues(vertical = 2.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(SlmModelCatalog.candidates, key = { it.id }) { spec ->
                                        val isSupported = ramProfile.isModelSupported(spec.id)
                                        val isSelected = selectedSlmModelId == spec.id
                                        val isReady = viewModel.isModelFilePresent(spec)
                                        FilterChip(
                                            selected = isSelected,
                                            enabled = isSupported,
                                            onClick = { viewModel.selectSlmModel(spec.id) },
                                            label = {
                                                Text(
                                                    text = if (isReady) "${spec.displayName} ✓" else spec.displayName,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            shape = RoundedCornerShape(tokens.radiusEditorial),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                                containerColor = MaterialTheme.colorScheme.background,
                                                labelColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = isSupported,
                                                selected = isSelected,
                                                borderColor = extended.hairlineBorder,
                                                selectedBorderColor = MaterialTheme.colorScheme.primary
                                            )
                                        )
                                    }
                                }

                                if (ramProfile.tier == SlmRamTier.LOW_RAM) {
                                    Text(
                                        text = "Cần thiết bị từ 6GB RAM để chọn Qwen3-1.7B (Q4).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    text = "Thư mục chép model (.litertlm): ${viewModel.externalModelsDirPath}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Tăng tốc GPU Delegate (Thử nghiệm)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!ramProfile.allowGpuDelegate) {
                                            Text(
                                                text = "Mặc định CPU để tránh tăng đột biến RAM trên thiết bị ≤ 4GB RAM",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = slmUseGpuBackend && ramProfile.allowGpuDelegate,
                                        enabled = ramProfile.allowGpuDelegate,
                                        onCheckedChange = viewModel::setSlmUseGpuBackend
                                    )
                                }

                                CartaviaSecondaryButton(
                                    text = if (isRunningSlmCheck) "Đang kiểm tra model..." else "Tải / Kiểm tra model Offline",
                                    enabled = !isRunningSlmCheck,
                                    onClick = viewModel::checkAndBenchmarkSlm
                                )

                                slmBenchmarkReport?.let { report ->
                                    Text(
                                        text = report.statusMessageVi,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (report.memoryGuardTriggered) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            extended.ornamentAccent
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                RenaissanceDivider()

                // Legal & Support Section
                Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)) {
                    Text(
                        text = "Pháp lý & Hỗ trợ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenLegalDisclaimer),
                        shape = RoundedCornerShape(tokens.radiusSheet),
                        color = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = tokens.elevationFlat,
                        shadowElevation = tokens.elevationFlat,
                        border = BorderStroke(tokens.borderHairline, extended.hairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(tokens.spaceMd),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Nguyên tắc trải nghiệm & Miễn trừ trách nhiệm",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Xem lại cam kết an toàn và giới hạn tham khảo (16+)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(tokens.spaceSm))
                            Text(
                                text = "Xem",
                                style = MaterialTheme.typography.labelLarge,
                                color = extended.ornamentAccent
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    swatchBackground: Color,
    swatchAccent: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val tokens = CartaviaTheme.tokens
    val extended = LocalCartaviaColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(tokens.radiusSheet),
        color = if (isSelected) extended.surfaceElevated else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(
            width = if (isSelected) tokens.borderAccent else tokens.borderHairline,
            color = if (isSelected) extended.ornamentAccent else extended.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live Dual-Tone Swatch Preview
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(swatchBackground)
                    .border(1.dp, extended.hairlineBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(swatchAccent)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
