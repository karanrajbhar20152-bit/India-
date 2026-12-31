package com.example.model

enum class CurrencyType {
    COIN,
    NOTE
}

enum class Denomination(
    val key: String,
    val type: CurrencyType,
    val value: Long,
    val label: String,
    val description: String
) {
    // Coins: ₹1, ₹2, ₹5, ₹10, ₹20
    COIN_1("coin_1", CurrencyType.COIN, 1L, "₹1", "₹1 Coin"),
    COIN_2("coin_2", CurrencyType.COIN, 2L, "₹2", "₹2 Coin"),
    COIN_5("coin_5", CurrencyType.COIN, 5L, "₹5", "₹5 Coin"),
    COIN_10("coin_10", CurrencyType.COIN, 10L, "₹10", "₹10 Coin"),
    COIN_20("coin_20", CurrencyType.COIN, 20L, "₹20", "₹20 Coin"),

    // Banknotes: ₹10, ₹20, ₹50, ₹100, ₹200, ₹500
    NOTE_10("note_10", CurrencyType.NOTE, 10L, "₹10", "₹10 Note"),
    NOTE_20("note_20", CurrencyType.NOTE, 20L, "₹20", "₹20 Note"),
    NOTE_50("note_50", CurrencyType.NOTE, 50L, "₹50", "₹50 Note"),
    NOTE_100("note_100", CurrencyType.NOTE, 100L, "₹100", "₹100 Note"),
    NOTE_200("note_200", CurrencyType.NOTE, 200L, "₹200", "₹200 Note"),
    NOTE_500("note_500", CurrencyType.NOTE, 500L, "₹500", "₹500 Note");

    companion object {
        val COINS: List<Denomination> = entries.filter { it.type == CurrencyType.COIN }
        val NOTES: List<Denomination> = entries.filter { it.type == CurrencyType.NOTE }
    }
}

data class CounterSummary(
    val quantities: Map<Denomination, Long> = emptyMap(),
    val coinsCount: Long = 0L,
    val notesCount: Long = 0L,
    val totalPieces: Long = 0L,
    val coinsTotalAmount: Long = 0L,
    val notesTotalAmount: Long = 0L,
    val grandTotalAmount: Long = 0L
) {
    fun quantityOf(denomination: Denomination): Long = quantities[denomination] ?: 0L

    fun subtotalOf(denomination: Denomination): Long = quantityOf(denomination) * denomination.value

    val isEmpty: Boolean get() = totalPieces == 0L
}

data class SavedCountingRecord(
    val id: Long = 0L,
    val label: String,
    val timestampMillis: Long,
    val summary: CounterSummary
)
