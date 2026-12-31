package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MoneyCounterDatabase
import com.example.data.repository.CountingHistoryRepository
import com.example.model.Denomination
import com.example.ui.CounterViewModel
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: MoneyCounterDatabase
    private lateinit var repository: CountingHistoryRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, MoneyCounterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CountingHistoryRepository(db.countingHistoryDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches Money Counter India`() {
        assertEquals("Money Counter India", context.getString(R.string.app_name))
    }

    @Test
    fun `viewmodel updates totals resets single denomination and clears all`() {
        val vm = CounterViewModel(repository)

        // Enter prompt example + banknotes
        vm.onQuantityTextChanged(Denomination.COIN_1, "10")
        vm.onQuantityTextChanged(Denomination.COIN_2, "50")
        vm.onQuantityTextChanged(Denomination.COIN_5, "20")
        vm.onQuantityTextChanged(Denomination.NOTE_500, "2")
        vm.onQuantityTextChanged(Denomination.NOTE_100, "3")
        // Attempt negative entry — must stay 0
        vm.onQuantityTextChanged(Denomination.NOTE_200, "-9")

        var summary = vm.uiState.value.summary
        assertEquals(210L, summary.coinsTotalAmount)
        assertEquals(80L, summary.coinsCount)
        assertEquals(1300L, summary.notesTotalAmount)
        assertEquals(5L, summary.notesCount)
        assertEquals(1510L, summary.grandTotalAmount)
        assertEquals(0L, summary.quantityOf(Denomination.NOTE_200))

        // Reset individual denomination (₹500 notes)
        vm.resetDenomination(Denomination.NOTE_500)
        summary = vm.uiState.value.summary
        assertEquals(300L, summary.notesTotalAmount)
        assertEquals(510L, summary.grandTotalAmount)

        // Stepper increment / decrement
        vm.increment(Denomination.COIN_10)
        vm.increment(Denomination.COIN_10)
        vm.decrement(Denomination.COIN_10)
        assertEquals(1L, vm.uiState.value.summary.quantityOf(Denomination.COIN_10))
        assertEquals(520L, vm.uiState.value.summary.grandTotalAmount)

        // Clear All
        vm.clearAll()
        assertTrue(vm.uiState.value.summary.isEmpty)
        assertEquals(0L, vm.uiState.value.summary.grandTotalAmount)
    }

    @Test
    fun `offline room history saves reloads deletes and clears records`() = runBlocking {
        val vm = CounterViewModel(repository)
        vm.onQuantityTextChanged(Denomination.NOTE_500, "4")
        vm.onQuantityTextChanged(Denomination.COIN_20, "5")
        val savedSummary = vm.uiState.value.summary

        val rowId = repository.saveRecord("Evening Counter", savedSummary, 1735584000000L)
        assertTrue(rowId > 0L)

        var records = repository.allRecords.first()
        assertEquals(1, records.size)
        assertEquals("Evening Counter", records[0].label)
        assertEquals(2100L, records[0].summary.grandTotalAmount)
        assertEquals(4L, records[0].summary.quantityOf(Denomination.NOTE_500))
        assertEquals(5L, records[0].summary.quantityOf(Denomination.COIN_20))

        // Reload back into Counter
        vm.clearAll()
        vm.loadRecordIntoCounter(records[0])
        assertEquals(2100L, vm.uiState.value.summary.grandTotalAmount)

        // Delete & restore
        val target = records[0]
        repository.deleteRecord(target.id)
        assertTrue(repository.allRecords.first().isEmpty())
        repository.restoreRecord(target)
        assertEquals(1, repository.allRecords.first().size)

        // Clear all history
        repository.clearAll()
        records = repository.allRecords.first()
        assertTrue(records.isEmpty())
    }

    @Test
    fun `pdf export gracefully handles unavailable native backend`() {
        val vm = CounterViewModel(repository)
        vm.onQuantityTextChanged(Denomination.NOTE_500, "3")
        vm.onQuantityTextChanged(Denomination.COIN_10, "7")

        // Verify share text formatting & report totals remain accurate offline
        val text = com.example.domain.CurrencyCalculator.buildShareText(
            label = "Test Report",
            timestampMillis = 1735584000000L,
            summary = vm.uiState.value.summary
        )
        assertTrue(text.contains("₹500 × 3 = ₹1,500"))
        assertTrue(text.contains("₹10 × 7 = ₹70"))
        assertTrue(text.contains("GRAND TOTAL: ₹1,570"))

        // writePdfToStream must never crash even if native PdfDocument backend is absent
        val output = ByteArrayOutputStream()
        PdfReportGenerator.writePdfToStream(
            label = "Test Report",
            timestampMillis = 1735584000000L,
            summary = vm.uiState.value.summary,
            outputStream = output
        )
    }
}
