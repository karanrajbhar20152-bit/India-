package com.example.domain

import com.example.model.CounterSummary
import com.example.model.CurrencyType
import com.example.model.Denomination
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CurrencyCalculator {

    const val MAX_QUANTITY: Long = 999_999L

    /**
     * Strictly sanitizes user quantity input:
     * - Negative values (e.g. "-5") safely resolve to 0.
     * - Non-digit characters are ignored.
     * - Values are clamped to [0, MAX_QUANTITY] to prevent overflow.
     */
    fun sanitizeQuantityInput(raw: String): Long {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("-")) return 0L
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return 0L
        return digitsOnly.toLongOrNull()?.coerceIn(0L, MAX_QUANTITY) ?: MAX_QUANTITY
    }

    /**
     * Formats an editable input string from raw typing, disallowing minus signs,
     * leading redundant zeros (except empty), and values exceeding MAX_QUANTITY.
     */
    fun cleanQuantityText(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.contains("-")) return ""
        val digitsOnly = trimmed.filter { it.isDigit() }.trimStart('0')
        if (digitsOnly.isEmpty()) return ""
        val parsed = digitsOnly.toLongOrNull() ?: MAX_QUANTITY
        return parsed.coerceAtMost(MAX_QUANTITY).toString()
    }

    fun calculateSummary(quantities: Map<Denomination, Long>): CounterSummary {
        var coinsCount = 0L
        var notesCount = 0L
        var coinsTotal = 0L
        var notesTotal = 0L
        val normalized = HashMap<Denomination, Long>(Denomination.entries.size)

        for (denom in Denomination.entries) {
            val safeQty = (quantities[denom] ?: 0L).coerceIn(0L, MAX_QUANTITY)
            normalized[denom] = safeQty
            val amount = safeQty * denom.value
            if (denom.type == CurrencyType.COIN) {
                coinsCount += safeQty
                coinsTotal += amount
            } else {
                notesCount += safeQty
                notesTotal += amount
            }
        }

        return CounterSummary(
            quantities = normalized,
            coinsCount = coinsCount,
            notesCount = notesCount,
            totalPieces = coinsCount + notesCount,
            coinsTotalAmount = coinsTotal,
            notesTotalAmount = notesTotal,
            grandTotalAmount = coinsTotal + notesTotal
        )
    }

    /**
     * Formats a non-negative integer using the Indian Numbering System (e.g. 12,34,567).
     */
    fun formatIndianNumber(value: Long): String {
        val safe = value.coerceAtLeast(0L)
        val raw = safe.toString()
        if (raw.length <= 3) return raw

        val lastThree = raw.takeLast(3)
        val remaining = raw.dropLast(3)
        val grouped = remaining.reversed()
            .chunked(2)
            .joinToString(",")
            .reversed()
        return "$grouped,$lastThree"
    }

    fun formatInr(amount: Long): String = "₹${formatIndianNumber(amount)}"

    private val ONES = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )

    private val TENS = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    private fun twoDigitWords(n: Int): String {
        return when {
            n == 0 -> ""
            n < 20 -> ONES[n]
            else -> {
                val ten = TENS[n / 10]
                val one = ONES[n % 10]
                if (one.isEmpty()) ten else "$ten $one"
            }
        }
    }

    private fun threeDigitWords(n: Int): String {
        val hundred = n / 100
        val rest = n % 100
        val parts = mutableListOf<String>()
        if (hundred > 0) parts.add("${ONES[hundred]} Hundred")
        if (rest > 0) parts.add(twoDigitWords(rest))
        return parts.joinToString(" ")
    }

    /**
     * Converts an amount in Indian Rupees to words using Crore, Lakh, Thousand, Hundred.
     */
    fun toIndianWords(amount: Long): String {
        val safe = amount.coerceAtLeast(0L)
        if (safe == 0L) return "Zero Rupees Only"

        val parts = mutableListOf<String>()
        var remaining = safe

        val crores = (remaining / 10_000_000L)
        if (crores > 0L) {
            parts.add("${convertPositiveAmount(crores)} Crore")
            remaining %= 10_000_000L
        }

        val lakhs = (remaining / 100_000L).toInt()
        if (lakhs > 0) {
            parts.add("${twoDigitWords(lakhs)} Lakh")
            remaining %= 100_000L
        }

        val thousands = (remaining / 1_000L).toInt()
        if (thousands > 0) {
            parts.add("${twoDigitWords(thousands)} Thousand")
            remaining %= 1_000L
        }

        val hundreds = remaining.toInt()
        if (hundreds > 0) {
            parts.add(threeDigitWords(hundreds))
        }

        val unit = if (safe == 1L) "Rupee" else "Rupees"
        return "${parts.joinToString(" ")} $unit Only"
    }

    private fun convertPositiveAmount(value: Long): String {
        if (value < 100L) return twoDigitWords(value.toInt())
        if (value < 1000L) return threeDigitWords(value.toInt())
        val thousands = value / 1000L
        val rest = (value % 1000L).toInt()
        val parts = mutableListOf<String>()
        parts.add("${convertPositiveAmount(thousands)} Thousand")
        if (rest > 0) parts.add(threeDigitWords(rest))
        return parts.joinToString(" ")
    }

    fun formatDateTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.ENGLISH)
        return sdf.format(Date(epochMillis))
    }

    fun formatDateForFile(epochMillis: Long): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH)
        return sdf.format(Date(epochMillis))
    }

    fun buildShareText(label: String, timestampMillis: Long, summary: CounterSummary): String {
        val sb = StringBuilder()
        sb.appendLine("🇮🇳 *MONEY COUNTER INDIA*")
        if (label.isNotBlank()) {
            sb.appendLine("Record: $label")
        }
        sb.appendLine("Date: ${formatDateTime(timestampMillis)}")
        sb.appendLine("------------------------")

        val activeNotes = Denomination.NOTES.filter { summary.quantityOf(it) > 0L }
        if (activeNotes.isNotEmpty()) {
            sb.appendLine("*BANKNOTES*")
            for (note in activeNotes) {
                val qty = summary.quantityOf(note)
                sb.appendLine("${note.label} × ${formatIndianNumber(qty)} = ${formatInr(summary.subtotalOf(note))}")
            }
            sb.appendLine("Notes Subtotal: ${formatInr(summary.notesTotalAmount)} (${formatIndianNumber(summary.notesCount)} notes)")
            sb.appendLine()
        }

        val activeCoins = Denomination.COINS.filter { summary.quantityOf(it) > 0L }
        if (activeCoins.isNotEmpty()) {
            sb.appendLine("*COINS*")
            for (coin in activeCoins) {
                val qty = summary.quantityOf(coin)
                sb.appendLine("${coin.label} × ${formatIndianNumber(qty)} = ${formatInr(summary.subtotalOf(coin))}")
            }
            sb.appendLine("Coins Subtotal: ${formatInr(summary.coinsTotalAmount)} (${formatIndianNumber(summary.coinsCount)} coins)")
            sb.appendLine()
        }

        sb.appendLine("------------------------")
        sb.appendLine("Total Pieces: ${formatIndianNumber(summary.totalPieces)}")
        sb.appendLine("*GRAND TOTAL: ${formatInr(summary.grandTotalAmount)}*")
        sb.appendLine("(${toIndianWords(summary.grandTotalAmount)})")
        sb.appendLine()
        sb.append("Counted offline with Money Counter India")
        return sb.toString()
    }
}
