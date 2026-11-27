package com.cartavia.app.presentation.library

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cartavia.app.core.designsystem.component.RenaissanceDivider
import com.cartavia.app.core.designsystem.component.TarotCardFrame
import com.cartavia.app.core.designsystem.theme.AntiqueGold
import com.cartavia.app.core.designsystem.theme.Bordeaux
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.core.designsystem.theme.Ivory
import com.cartavia.app.core.designsystem.theme.MutedStone

@Composable
fun LibraryScreen(
    onBack: () -> Unit,
    onCardSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val tokens = CartaviaTheme.tokens

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = tokens.spaceMd)
        ) {
            Spacer(modifier = Modifier.height(tokens.spaceMd))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "The Collection",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "78 nguyên mẫu Tarot · Chạm vào lá bài để xem Card Anatomy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.height(tokens.minTouchTarget),
                    shape = RoundedCornerShape(tokens.radiusEditorial),
                    border = BorderStroke(
                        tokens.borderHairline,
                        CartaviaTheme.extendedColors.hairlineBorder
                    )
                ) {
                    Text(text = "Quay lại", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(tokens.spaceSm))
            RenaissanceDivider()
            Spacer(modifier = Modifier.height(tokens.spaceSm))

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Tìm theo tên Việt, Anh hoặc từ khóa...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedStone
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(tokens.radiusEditorial),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AntiqueGold,
                    unfocusedBorderColor = CartaviaTheme.extendedColors.hairlineBorder,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(modifier = Modifier.height(tokens.spaceSm))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceSm),
                contentPadding = PaddingValues(vertical = tokens.spaceXs)
            ) {
                items(CollectionFilter.entries) { filter ->
                    val selected = uiState.selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.onFilterSelected(filter) },
                        label = {
                            Text(
                                text = filter.labelVi,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        shape = RoundedCornerShape(tokens.radiusEditorial),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Bordeaux,
                            selectedLabelColor = Ivory,
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = CartaviaTheme.extendedColors.hairlineBorder,
                            selectedBorderColor = AntiqueGold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(tokens.spaceSm))

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CartaviaTheme.extendedColors.goldAccent)
                    }
                }

                uiState.errorMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "Không thể tải bộ bài",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                uiState.cards.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Không tìm thấy lá bài phù hợp với bộ lọc hiện tại.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        contentPadding = PaddingValues(bottom = tokens.spaceXl),
                        horizontalArrangement = Arrangement.spacedBy(tokens.spaceMd),
                        verticalArrangement = Arrangement.spacedBy(tokens.spaceMd),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = uiState.cards,
                            key = { it.id }
                        ) { card ->
                            TarotCardFrame(
                                romanNumeral = card.romanNumeral,
                                titleVi = card.nameVi,
                                titleEn = card.nameEn,
                                assetPath = card.thumbnailPath,
                                useThumbnailBudget = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCardSelected(card.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
