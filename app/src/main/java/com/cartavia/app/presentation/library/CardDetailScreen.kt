package com.cartavia.app.presentation.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cartavia.app.core.designsystem.component.CartaviaSecondaryButton
import com.cartavia.app.core.designsystem.component.CartaviaTextAction
import com.cartavia.app.core.designsystem.component.EditorialInsetPanel
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.component.TarotCardFrame
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.Olive
import com.cartavia.app.domain.model.Arcana

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardDetailScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CardDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val tokens = CartaviaTheme.tokens
    val extended = CartaviaTheme.extendedColors
    var isReversed by rememberSaveable { mutableStateOf(false) }
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val domainTabs = listOf("Tổng quan", "Tình cảm", "Sự nghiệp")

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = extended.goldAccent)
                }
            }

            uiState.card == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(tokens.spaceLg),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Không tìm thấy thông tin lá bài.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceMd))
                    CartaviaSecondaryButton(
                        text = "Quay lại",
                        onClick = onBack,
                        isTablet = true
                    )
                }
            }

            else -> {
                val card = uiState.card!!
                val activeMeaning = if (isReversed) card.reversed else card.upright
                val activeKeywords = if (isReversed) card.keywords.reversed else card.keywords.upright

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
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Card Anatomy",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            CartaviaTextAction(
                                text = "Quay lại",
                                onClick = onBack
                            )
                        }

                        TarotCardFrame(
                            romanNumeral = if (card.arcana == Arcana.MAJOR) card.romanNumeral else null,
                            titleEn = card.nameEn,
                            assetPath = card.imagePath,
                            isReversed = isReversed,
                            useThumbnailBudget = false,
                            isSelected = false,
                            modifier = Modifier
                                .width(192.dp)
                                .heightIn(max = 320.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                        ) {
                            OrientationToggleButton(
                                label = "Upright",
                                selected = !isReversed,
                                onClick = { isReversed = false },
                                modifier = Modifier.weight(1f)
                            )
                            OrientationToggleButton(
                                label = "Reversed",
                                selected = isReversed,
                                onClick = { isReversed = true },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            activeKeywords.forEach { keyword ->
                                Surface(
                                    shape = RoundedCornerShape(tokens.radiusEditorial),
                                    color = MaterialTheme.colorScheme.surface,
                                    tonalElevation = tokens.elevationFlat,
                                    shadowElevation = tokens.elevationFlat,
                                    border = BorderStroke(
                                        tokens.borderHairline,
                                        extended.hairlineBorder
                                    )
                                ) {
                                    Text(
                                        text = keyword,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 5.dp
                                        )
                                    )
                                }
                            }
                        }

                        RenaissanceDivider()

                        // Symbolism Open Editorial Band (softened heading weight)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)
                        ) {
                            Text(
                                text = "Biểu tượng học (Symbolism)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = extended.goldAccent
                            )
                            Text(
                                text = card.symbolism,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        RenaissanceDivider()

                        TabRow(
                            selectedTabIndex = selectedTabIndex,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            indicator = { tabPositions ->
                                if (selectedTabIndex < tabPositions.size) {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(
                                            tabPositions[selectedTabIndex]
                                        ),
                                        color = AntiqueGold
                                    )
                                }
                            }
                        ) {
                            domainTabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTabIndex == index,
                                    onClick = { selectedTabIndex = index },
                                    text = {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                )
                            }
                        }

                        val domainText = when (selectedTabIndex) {
                            0 -> activeMeaning.general
                            1 -> activeMeaning.love
                            else -> activeMeaning.career
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                        ) {
                            Text(
                                text = domainTabs[selectedTabIndex],
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = domainText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        EditorialInsetPanel {
                            Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)) {
                                Text(
                                    text = "Gợi ý bước nhỏ",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Olive
                                )
                                Text(
                                    text = activeMeaning.suggestedAction,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extended.onEditorialInset
                                )
                                Spacer(modifier = Modifier.height(tokens.spaceSm))
                                Text(
                                    text = "Câu hỏi tự vấn",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = AntiqueGold
                                )
                                Text(
                                    text = activeMeaning.reflectionPrompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extended.onEditorialInset.copy(alpha = 0.88f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(tokens.spaceLg))
                    }
                }
            }
        }
    }
}

@Composable
private fun OrientationToggleButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CartaviaTheme.tokens
    Button(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(tokens.radiusEditorial),
        border = if (selected) {
            null
        } else {
            BorderStroke(tokens.borderHairline, CartaviaTheme.extendedColors.hairlineBorder)
        },
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = tokens.elevationFlat,
            pressedElevation = tokens.elevationFlat
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Bordeaux else MaterialTheme.colorScheme.surface,
            contentColor = if (selected) Ivory else MaterialTheme.colorScheme.onSurface
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium
        )
    }
}
