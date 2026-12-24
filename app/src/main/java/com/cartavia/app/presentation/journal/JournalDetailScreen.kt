package com.cartavia.app.presentation.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cartavia.app.core.database.JournalDrawnCardSnapshot
import com.cartavia.app.core.designsystem.component.CartaviaPrimaryButton
import com.cartavia.app.core.designsystem.component.CartaviaSecondaryButton
import com.cartavia.app.core.designsystem.component.CartaviaTextAction
import com.cartavia.app.core.designsystem.component.EditorialInsetPanel
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.component.TarotCardFrame
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.LocalCartaviaColors
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val detailJson = Json { ignoreUnknownKeys = true }

@Composable
fun JournalDetailScreen(
    entryId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: JournalViewModel = hiltViewModel()
) {
    val entry by viewModel.observeEntry(entryId).collectAsState(initial = null)
    val tokens = CartaviaTheme.tokens
    val extended = LocalCartaviaColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var noteText by rememberSaveable(entryId) { mutableStateOf("") }
    var hasInitializedNote by rememberSaveable(entryId) { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(entry?.id) {
        val loaded = entry
        if (loaded != null && !hasInitializedNote) {
            noteText = loaded.personalNoteVi
            hasInitializedNote = true
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val currentEntry = entry
        if (currentEntry == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(tokens.spaceLg),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceMd)
                ) {
                    Text(
                        text = "Không tìm thấy bản ghi nhật ký.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    CartaviaSecondaryButton(
                        text = "Quay lại",
                        onClick = onBack,
                        isTablet = true
                    )
                }
            }
        } else {
            val formattedDate = remember(currentEntry.createdAtEpochMillis) {
                SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.getDefault())
                    .format(Date(currentEntry.createdAtEpochMillis))
            }
            val cards = remember(currentEntry.drawnCardsJson) {
                runCatching {
                    detailJson.decodeFromString<List<JournalDrawnCardSnapshot>>(currentEntry.drawnCardsJson)
                }.getOrDefault(emptyList())
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isTablet = maxWidth >= 600.dp

                Box(
                    modifier = Modifier.fillMaxSize(),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentEntry.spreadTitleEn,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "$formattedDate · ${currentEntry.topicLabelVi}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extended.ornamentAccent
                                )
                                Text(
                                    text = "Nguồn luận giải: ${currentEntry.interpretationSourceLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            CartaviaTextAction(
                                text = "Quay lại",
                                onClick = onBack
                            )
                        }

                        if (currentEntry.userQuestionVi.isNotBlank()) {
                            Text(
                                text = "“${currentEntry.userQuestionVi}”",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!currentEntry.emotionalProbeLabelVi.isNullOrBlank()) {
                            Text(
                                text = "Tâm thế đã chọn: ${currentEntry.emotionalProbeLabelVi}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        RenaissanceDivider()

                        if (cards.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(tokens.spaceMd),
                                contentPadding = PaddingValues(vertical = tokens.spaceXs),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(cards) { card ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(120.dp)
                                    ) {
                                        TarotCardFrame(
                                            romanNumeral = card.romanNumeral,
                                            titleEn = card.cardNameEn,
                                            assetPath = "tarot/thumbnails/${card.cardId}.webp",
                                            isReversed = card.isReversed,
                                            useThumbnailBudget = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(tokens.spaceXs))
                                        Text(
                                            text = card.slotLabelVi,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Text(
                                            text = if (card.isReversed) "Reversed" else "Upright",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Archival Pergamena Editorial Inset Panel for saved synthesis
                        EditorialInsetPanel {
                            Column(verticalArrangement = Arrangement.spacedBy(tokens.spaceXs)) {
                                Text(
                                    text = "Tổng hợp chiêm nghiệm",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = extended.sageCalm
                                )
                                Text(
                                    text = currentEntry.overallSynthesisVi,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = extended.onEditorialInset
                                )
                            }
                        }

                        RenaissanceDivider()

                        // Personal Note Editor
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                        ) {
                            Text(
                                text = "Ghi chú chiêm nghiệm cá nhân",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                minLines = 4,
                                maxLines = 8,
                                placeholder = {
                                    Text(
                                        text = "Viết lại điều bạn nhận ra sau trải bài này...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp),
                                shape = RoundedCornerShape(tokens.radiusEditorial),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = extended.ornamentAccent,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                )
                            )

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(tokens.spaceSm)
                            ) {
                                CartaviaPrimaryButton(
                                    text = "Lưu ghi chú",
                                    onClick = {
                                        viewModel.updatePersonalNote(
                                            id = currentEntry.id,
                                            noteVi = noteText
                                        ) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Đã lưu ghi chú cá nhân")
                                            }
                                        }
                                    },
                                    isTablet = isTablet
                                )

                                CartaviaSecondaryButton(
                                    text = "Xóa bản ghi này",
                                    onClick = { showDeleteDialog = true },
                                    isTablet = isTablet
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(tokens.spaceLg))
                    }
                }
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    title = {
                        Text(
                            text = "Xóa bản ghi nhật ký?",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    text = {
                        Text(
                            text = "Bản ghi trải bài và ghi chú cá nhân này sẽ bị xóa vĩnh viễn khỏi thiết bị.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteDialog = false
                                viewModel.deleteEntry(currentEntry.id) {
                                    onBack()
                                }
                            }
                        ) {
                            Text(
                                text = "Xóa",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text(
                                text = "Hủy",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }
        }
    }
}
