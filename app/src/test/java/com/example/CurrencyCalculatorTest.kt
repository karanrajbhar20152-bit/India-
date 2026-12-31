package com.example

import com.example.domain.CurrencyCalculator
import com.example.model.Denomination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyCalculatorTest {

    @Test
    fun `prompt example calculation matches exact expected totals`() {
        // Prompt example: ₹1 coin = 10, ₹2 coin = 50, ₹5 coin = 20
        val summary = CurrencyCalculator.calculateSummary(
            mapOf(
                Denomination.COIN_1 to 10L,
                Denomination.COIN_2 to 50L,
                Denomination.COIN_5 to 20L
            )
        )
        assertEquals(10L, summary.subtotalOf(Denomination.COIN_1))
        assertEquals(100L, summary.subtotalOf(Denomination.COIN_2))
        assertEquals(100L, summary.subtotalOf(Denomination.COIN_5))
        assertEquals(210L, summary.coinsTotalAmount)
        assertEquals(80L, summary.coinsCount)
        assertEquals(0L, summary.notesTotalAmount)
        assertEquals(0L, summary.notesCount)
        assertEquals(80L, summary.totalPieces)
        assertEquals(210L, summary.grandTotalAmount)
        assertFalse(summary.isEmpty)
    }

    @Test
    fun `all eleven denominations calculate independently without collisions`() {
        val quantities = mapOf(
            // Coins
            Denomination.COIN_1 to 5L,     // 5
            Denomination.COIN_2 to 4L,     // 8
            Denomination.COIN_5 to 3L,     // 15
            Denomination.COIN_10 to 2L,    // 20
            Denomination.COIN_20 to 1L,    // 20  => Coins total = 68, count = 15
            // Notes
            Denomination.NOTE_10 to 6L,    // 60
            Denomination.NOTE_20 to 5L,    // 100
            Denomination.NOTE_50 to 4L,    // 200
            Denomination.NOTE_100 to 3L,   // 300
            Denomination.NOTE_200 to 2L,   // 400
            Denomination.NOTE_500 to 1L    // 500 => Notes total = 1560, count = 21
        )
        val summary = CurrencyCalculator.calculateSummary(quantities)

        // Verify ₹10 and ₹20 coins vs notes stay distinct
        assertEquals(2L, summary.quantityOf(Denomination.COIN_10))
        assertEquals(6L, summary.quantityOf(Denomination.NOTE_10))
        assertEquals(1L, summary.quantityOf(Denomination.COIN_20))
        assertEquals(5L, summary.quantityOf(Denomination.NOTE_20))

        assertEquals(68L, summary.coinsTotalAmount)
        assertEquals(15L, summary.coinsCount)
        assertEquals(1560L, summary.notesTotalAmount)
        assertEquals(21L, summary.notesCount)
        assertEquals(36L, summary.totalPieces)
        assertEquals(1628L, summary.grandTotalAmount)
    }

    @Test
    fun `negative and invalid inputs are rejected safely`() {
        assertEquals(0L, CurrencyCalculator.sanitizeQuantityInput("-10"))
        assertEquals(0L, CurrencyCalculator.sanitizeQuantityInput(" -5 "))
        assertEquals(0L, CurrencyCalculator.sanitizeQuantityInput("abc"))
        assertEquals(0L, CurrencyCalculator.sanitizeQuantityInput(""))
        assertEquals("", CurrencyCalculator.cleanQuantityText("-15"))
        assertEquals("42", CurrencyCalculator.cleanQuantityText("0042"))
        assertEquals(
            CurrencyCalculator.MAX_QUANTITY,
            CurrencyCalculator.sanitizeQuantityInput("999999999")
        )

        val negativeSummary = CurrencyCalculator.calculateSummary(
            mapOf(Denomination.NOTE_500 to -5L, Denomination.COIN_10 to -2L)
        )
        assertEquals(0L, negativeSummary.grandTotalAmount)
        assertEquals(0L, negativeSummary.totalPieces)
        assertTrue(negativeSummary.isEmpty)
    }

    @Test
    fun `indian number formatting groups lakhs and crores correctly`() {
        assertEquals("₹0", CurrencyCalculator.formatInr(0L))
        assertEquals("₹999", CurrencyCalculator.formatInr(999L))
        assertEquals("₹1,000", CurrencyCalculator.formatInr(1_000L))
        assertEquals("₹12,540", CurrencyCalculator.formatInr(12_540L))
        assertEquals("₹1,23,456", CurrencyCalculator.formatInr(123_456L))
        assertEquals("₹1,23,45,678", CurrencyCalculator.formatInr(12_345_678L))
    }

    @Test
    fun `indian rupee words conversion covers edge cases`() {
        assertEquals("Zero Rupees Only", CurrencyCalculator.toIndianWords(0L))
        assertEquals("One Rupee Only", CurrencyCalculator.toIndianWords(1L))
        assertEquals("Two Hundred Ten Rupees Only", CurrencyCalculator.toIndianWords(210L))
        assertEquals(
            "One Lakh Twenty Three Thousand Four Hundred Fifty Six Rupees Only",
            CurrencyCalculator.toIndianWords(123_456L)
        )
        assertEquals(
            "Two Crore Five Lakh Ten Rupees Only",
            CurrencyCalculator.toIndianWords(20_500_010L)
        )
    }

    @Test
    fun `share text includes all active denominations and grand total`() {
        val summary = CurrencyCalculator.calculateSummary(
            mapOf(
                Denomination.COIN_5 to 10L,
                Denomination.NOTE_500 to 2L
            )
        )
        val text = CurrencyCalculator.buildShareText("Shop Counter", 1735584000000L, summary)
        assertTrue(text.contains("MONEY COUNTER INDIA"))
        assertTrue(text.contains("Shop Counter"))
        assertTrue(text.contains("₹500 × 2 = ₹1,000"))
        assertTrue(text.contains("₹5 × 10 = ₹50"))
        assertTrue(text.contains("GRAND TOTAL: ₹1,050"))
    }
}
