package com.cartavia.app.presentation.journal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cartavia.app.core.database.JournalDrawnCardSnapshot
import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.CartaviaTextAction
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.LocalCartaviaColors
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val journalJson = Json { ignoreUnknownKeys = true }

@Composable
fun JournalScreen(
    onBack: () -> Unit,
    onEntryClick: (Long) -> Unit,
    onStartReading: () -> Unit,
    nestedScrollConnection: NestedScrollConnection? = null,
    modifier: Modifier = Modifier,
    viewModel: JournalViewModel = hiltViewModel()
) {
    val entries by viewModel.entries.collectAsState()
    val selectedFilter by viewModel.selectedFilter.collectAsState()
    val reflectionSummary by viewModel.reflectionSummary.collectAsState()
    val tokens = CartaviaTheme.tokens
    val extended = LocalCartaviaColors.current

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        BoxWithConstraints(
            modifier = Modifier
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
                        .fillMaxSize()
                        .padding(horizontal = tokens.spaceLg)
                ) {
                    Spacer(modifier = Modifier.height(tokens.spaceMd))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "The Journal",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        CartaviaTextAction(
                            text = "Quay lại",
                            onClick = onBack
                        )
                    }

                    Text(
                        text = "Không gian lưu giữ những lần chiêm nghiệm và ghi chú riêng tư",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(tokens.spaceSm))
                    RenaissanceDivider()
                    Spacer(modifier = Modifier.height(tokens.spaceSm))

                    // Topic Filter Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                        contentPadding = PaddingValues(vertical = tokens.spaceXs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(JournalTopicFilter.entries) { filter ->
                            val isSelected = selectedFilter == filter
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectFilter(filter) },
                                label = {
                                    Text(
                                        text = filter.labelVi,
                                        style = MaterialTheme.typography.labelMedium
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
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(tokens.spaceSm))

                    if (entries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(tokens.radiusSheet),
                                color = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                tonalElevation = tokens.elevationFlat,
                                shadowElevation = tokens.elevationFlat,
                                border = BorderStroke(
                                    tokens.borderHairline,
                                    MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(tokens.spaceLg),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
                                ) {
                                    Text(
                                        text = if (selectedFilter == JournalTopicFilter.ALL) {
                                            "Nhật ký của bạn hiện còn trống"
                                        } else {
                                            "Chưa có trải bài nào thuộc chủ đề ${selectedFilter.labelVi}"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Mỗi lần trải bài là một khoảng lặng để quan sát tâm thế. " +
                                            "Hãy lưu lại kết quả bạn muốn giữ cho riêng mình.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    CartaviaPrimaryButton(
                                        text = "Bắt đầu trải bài đầu tiên",
                                        onClick = onStartReading,
                                        isTablet = isTablet
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .then(
                                    if (nestedScrollConnection != null) {
                                        Modifier.nestedScroll(nestedScrollConnection)
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentPadding = PaddingValues(
                                bottom = if (nestedScrollConnection != null) 96.dp else tokens.spaceXl
                            ),
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
                        ) {
                            if (reflectionSummary.weeklyReadingCount > 0 || reflectionSummary.insightCopyVi != null) {
                                item(key = "journal_reflection_summary") {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(tokens.radiusSheet),
                                        color = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        tonalElevation = tokens.elevationFlat,
                                        shadowElevation = tokens.elevationFlat,
                                        border = BorderStroke(
                                            tokens.borderHairline,
                                            MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(tokens.spaceMd),
                                            verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Nhịp chiêm nghiệm (${reflectionSummary.weeklyReadingCount} lần tuần này)",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = extended.ornamentAccent
                                                )
                                                reflectionSummary.latestEntryId?.let { latestId ->
                                                    CartaviaTextAction(
                                                        text = "Xem lại gần nhất",
                                                        onClick = { onEntryClick(latestId) }
                                                    )
                                                }
                                            }
                                            reflectionSummary.insightCopyVi?.let { insight ->
                                                Text(
                                                    text = insight,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (reflectionSummary.recentTopics.isNotEmpty()) {
                                                Text(
                                                    text = "Chủ đề gần đây: ${reflectionSummary.recentTopics.joinToString(" · ")}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            items(entries, key = { it.id }) { entry ->
                                JournalEntryTimelineCard(
                                    entry = entry,
                                    ornamentColor = extended.ornamentAccent,
                                    onClick = { onEntryClick(entry.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalEntryTimelineCard(
    entry: JournalEntryEntity,
    ornamentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val tokens = CartaviaTheme.tokens
    val formattedDate = remember(entry.createdAtEpochMillis) {
        SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault())
            .format(Date(entry.createdAtEpochMillis))
    }
    val cards = remember(entry.drawnCardsJson) {
        runCatching {
            journalJson.decodeFromString<List<JournalDrawnCardSnapshot>>(entry.drawnCardsJson)
        }.getOrDefault(emptyList())
    }
    val previewText = entry.personalNoteVi.ifBlank { entry.overallSynthesisVi }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(tokens.radiusSheet),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = tokens.elevationFlat,
        shadowElevation = tokens.elevationFlat,
        border = BorderStroke(tokens.borderHairline, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(tokens.spaceMd),
            verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.topicLabelVi,
                    style = MaterialTheme.typography.labelSmall,
                    color = ornamentColor
                )
            }

            Text(
                text = entry.spreadTitleEn,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (cards.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cards.forEach { card ->
                        val orientation = if (card.isReversed) "Reversed" else "Upright"
                        Surface(
                            shape = RoundedCornerShape(tokens.radiusEditorial),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = tokens.elevationFlat,
                            shadowElevation = tokens.elevationFlat,
                            border = BorderStroke(
                                tokens.borderHairline,
                                MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Text(
                                text = "${card.cardNameEn} · $orientation",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            val probe = entry.emotionalProbeLabelVi
            if (!probe.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = tokens.elevationFlat,
                    shadowElevation = tokens.elevationFlat
                ) {
                    Text(
                        text = "Tâm thế: $probe",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = previewText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
