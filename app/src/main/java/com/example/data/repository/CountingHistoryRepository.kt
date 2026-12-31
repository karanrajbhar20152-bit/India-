package com.example.data.repository

import com.example.data.local.CountingHistoryDao
import com.example.data.local.CountingRecordEntity
import com.example.model.CounterSummary
import com.example.model.SavedCountingRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CountingHistoryRepository(
    private val dao: CountingHistoryDao
) {
    val allRecords: Flow<List<SavedCountingRecord>> = dao.observeAll()
        .map { entities -> entities.map { it.toDomain() } }

    suspend fun saveRecord(
        label: String,
        summary: CounterSummary,
        timestampMillis: Long = System.currentTimeMillis()
    ): Long {
        val entity = CountingRecordEntity.fromDomain(
            label = label.trim().ifEmpty { "Cash Count" },
            timestampMillis = timestampMillis,
            summary = summary
        )
        return dao.insert(entity)
    }

    suspend fun restoreRecord(record: SavedCountingRecord) {
        dao.insert(CountingRecordEntity.fromRecord(record))
    }

    suspend fun deleteRecord(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
