package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.CounterSummary
import com.example.model.Denomination
import com.example.model.SavedCountingRecord

@Entity(tableName = "counting_history")
data class CountingRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val label: String,
    val timestampMillis: Long,
    val coin1: Long,
    val coin2: Long,
    val coin5: Long,
    val coin10: Long,
    val coin20: Long,
    val note10: Long,
    val note20: Long,
    val note50: Long,
    val note100: Long,
    val note200: Long,
    val note500: Long,
    val coinsCount: Long,
    val notesCount: Long,
    val totalPieces: Long,
    val coinsTotalAmount: Long,
    val notesTotalAmount: Long,
    val grandTotalAmount: Long
) {
    fun toDomain(): SavedCountingRecord {
        val quantities = mapOf(
            Denomination.COIN_1 to coin1,
            Denomination.COIN_2 to coin2,
            Denomination.COIN_5 to coin5,
            Denomination.COIN_10 to coin10,
            Denomination.COIN_20 to coin20,
            Denomination.NOTE_10 to note10,
            Denomination.NOTE_20 to note20,
            Denomination.NOTE_50 to note50,
            Denomination.NOTE_100 to note100,
            Denomination.NOTE_200 to note200,
            Denomination.NOTE_500 to note500
        )
        return SavedCountingRecord(
            id = id,
            label = label,
            timestampMillis = timestampMillis,
            summary = CounterSummary(
                quantities = quantities,
                coinsCount = coinsCount,
                notesCount = notesCount,
                totalPieces = totalPieces,
                coinsTotalAmount = coinsTotalAmount,
                notesTotalAmount = notesTotalAmount,
                grandTotalAmount = grandTotalAmount
            )
        )
    }

    companion object {
        fun fromDomain(
            label: String,
            timestampMillis: Long,
            summary: CounterSummary
        ): CountingRecordEntity = CountingRecordEntity(
            label = label,
            timestampMillis = timestampMillis,
            coin1 = summary.quantityOf(Denomination.COIN_1),
            coin2 = summary.quantityOf(Denomination.COIN_2),
            coin5 = summary.quantityOf(Denomination.COIN_5),
            coin10 = summary.quantityOf(Denomination.COIN_10),
            coin20 = summary.quantityOf(Denomination.COIN_20),
            note10 = summary.quantityOf(Denomination.NOTE_10),
            note20 = summary.quantityOf(Denomination.NOTE_20),
            note50 = summary.quantityOf(Denomination.NOTE_50),
            note100 = summary.quantityOf(Denomination.NOTE_100),
            note200 = summary.quantityOf(Denomination.NOTE_200),
            note500 = summary.quantityOf(Denomination.NOTE_500),
            coinsCount = summary.coinsCount,
            notesCount = summary.notesCount,
            totalPieces = summary.totalPieces,
            coinsTotalAmount = summary.coinsTotalAmount,
            notesTotalAmount = summary.notesTotalAmount,
            grandTotalAmount = summary.grandTotalAmount
        )

        fun fromRecord(record: SavedCountingRecord): CountingRecordEntity =
            fromDomain(record.label, record.timestampMillis, record.summary).copy(id = record.id)
    }
}
