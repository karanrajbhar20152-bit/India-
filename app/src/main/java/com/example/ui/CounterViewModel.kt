package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.CountingHistoryRepository
import com.example.domain.CurrencyCalculator
import com.example.model.CounterSummary
import com.example.model.Denomination
import com.example.model.SavedCountingRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CounterFilter {
    ALL,
    COINS,
    NOTES
}

enum class AppTab {
    COUNTER,
    HISTORY
}

data class CounterUiState(
    val activeTab: AppTab = AppTab.COUNTER,
    val selectedFilter: CounterFilter = CounterFilter.ALL,
    val quantityTexts: Map<Denomination, String> = Denomination.entries.associateWith { "" },
    val summary: CounterSummary = CurrencyCalculator.calculateSummary(emptyMap()),
    val searchQuery: String = "",
    val chakraRotation: Float = 0f,
    val activeSaveCountForAds: Int = 0
)

class CounterViewModel(
    private val repository: CountingHistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CounterUiState())
    val uiState: StateFlow<CounterUiState> = _uiState.asStateFlow()

    val historyRecords: StateFlow<List<SavedCountingRecord>> = repository.allRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private var lastDeletedRecord: SavedCountingRecord? = null

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectFilter(filter: CounterFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onQuantityTextChanged(denomination: Denomination, rawText: String) {
        val cleanedText = CurrencyCalculator.cleanQuantityText(rawText)
        applyQuantityUpdate(denomination, cleanedText)
    }

    fun increment(denomination: Denomination) {
        val currentQty = _uiState.value.summary.quantityOf(denomination)
        if (currentQty >= CurrencyCalculator.MAX_QUANTITY) return
        applyQuantityUpdate(denomination, (currentQty + 1L).toString())
    }

    fun decrement(denomination: Denomination) {
        val currentQty = _uiState.value.summary.quantityOf(denomination)
        if (currentQty <= 0L) return
        val next = currentQty - 1L
        applyQuantityUpdate(denomination, if (next == 0L) "" else next.toString())
    }

    fun resetDenomination(denomination: Denomination) {
        applyQuantityUpdate(denomination, "")
    }

    fun clearAll() {
        _uiState.update { state ->
            state.copy(
                quantityTexts = Denomination.entries.associateWith { "" },
                summary = CurrencyCalculator.calculateSummary(emptyMap()),
                chakraRotation = state.chakraRotation - 30f
            )
        }
    }

    fun loadRecordIntoCounter(record: SavedCountingRecord) {
        val texts = Denomination.entries.associateWith { denom ->
            val qty = record.summary.quantityOf(denom)
            if (qty > 0L) qty.toString() else ""
        }
        val recalculated = CurrencyCalculator.calculateSummary(
            texts.mapValues { CurrencyCalculator.sanitizeQuantityInput(it.value) }
        )
        _uiState.update { state ->
            state.copy(
                activeTab = AppTab.COUNTER,
                selectedFilter = CounterFilter.ALL,
                quantityTexts = texts,
                summary = recalculated,
                chakraRotation = state.chakraRotation + 15f
            )
        }
    }

    fun saveCurrentCount(label: String, onSaved: () -> Unit) {
        val currentSummary = _uiState.value.summary
        if (currentSummary.isEmpty) return

        viewModelScope.launch {
            repository.saveRecord(
                label = label.ifBlank { "Cash Count" },
                summary = currentSummary,
                timestampMillis = System.currentTimeMillis()
            )
            _uiState.update { state ->
                state.copy(
                    chakraRotation = state.chakraRotation + 45f,
                    activeSaveCountForAds = state.activeSaveCountForAds + 1
                )
            }
            onSaved()
        }
    }

    fun deleteHistoryRecord(record: SavedCountingRecord) {
        lastDeletedRecord = record
        viewModelScope.launch {
            repository.deleteRecord(record.id)
        }
    }

    fun undoDeleteRecord() {
        val record = lastDeletedRecord ?: return
        lastDeletedRecord = null
        viewModelScope.launch {
            repository.restoreRecord(record)
        }
    }

    fun clearAllHistory() {
        lastDeletedRecord = null
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    private fun applyQuantityUpdate(denomination: Denomination, cleanedText: String) {
        _uiState.update { state ->
            val updatedTexts = state.quantityTexts.toMutableMap().apply {
                put(denomination, cleanedText)
            }
            val parsedQuantities = updatedTexts.mapValues { (_, text) ->
                CurrencyCalculator.sanitizeQuantityInput(text)
            }
            state.copy(
                quantityTexts = updatedTexts,
                summary = CurrencyCalculator.calculateSummary(parsedQuantities)
            )
        }
    }

    class Factory(
        private val repository: CountingHistoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CounterViewModel::class.java)) {
                return CounterViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
