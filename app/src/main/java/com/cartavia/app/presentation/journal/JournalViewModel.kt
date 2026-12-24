package com.cartavia.app.presentation.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cartavia.app.core.database.JournalEntryEntity
import com.cartavia.app.domain.engine.JournalPersonalizationAnalyzer
import com.cartavia.app.domain.engine.JournalReflectionSummary
import com.cartavia.app.domain.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class JournalTopicFilter(
    val labelVi: String,
    val queryTopicVi: String?
) {
    ALL("Tất cả", null),
    GENERAL("Tổng quan", "Tổng quan"),
    LOVE("Tình cảm", "Tình cảm"),
    CAREER("Sự nghiệp", "Sự nghiệp")
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
    private val reflectionAnalyzer: JournalPersonalizationAnalyzer
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(JournalTopicFilter.ALL)
    val selectedFilter: StateFlow<JournalTopicFilter> = _selectedFilter.asStateFlow()

    val entries: StateFlow<List<JournalEntryEntity>> = _selectedFilter
        .flatMapLatest { filter ->
            journalRepository.observeEntries(filter.queryTopicVi)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val reflectionSummary: StateFlow<JournalReflectionSummary> = journalRepository.observeEntries(null)
        .map { allEntries ->
            reflectionAnalyzer.buildReflectionSummary(allEntries.take(20))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = JournalReflectionSummary()
        )

    fun selectFilter(filter: JournalTopicFilter) {
        _selectedFilter.value = filter
    }

    fun observeEntry(id: Long): Flow<JournalEntryEntity?> =
        journalRepository.observeEntryById(id)

    fun updatePersonalNote(
        id: Long,
        noteVi: String,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            journalRepository.updatePersonalNote(id = id, personalNoteVi = noteVi.trim())
            onSaved()
        }
    }

    fun deleteEntry(
        id: Long,
        onDeleted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            journalRepository.deleteEntry(id)
            onDeleted()
        }
    }
}
