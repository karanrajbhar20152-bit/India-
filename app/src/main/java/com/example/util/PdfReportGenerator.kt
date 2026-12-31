package com.example.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.domain.CurrencyCalculator
import com.example.model.CounterSummary
import com.example.model.Denomination
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595  // A4 width in points (72 dpi)
    private const val PAGE_HEIGHT = 842 // A4 height in points (72 dpi)
    private const val MARGIN = 40f

    private val SAFFRON = Color.rgb(0xFF, 0x99, 0x33)
    private val INDIA_GREEN = Color.rgb(0x13, 0x88, 0x08)
    private val ASHOKA_NAVY = Color.rgb(0x00, 0x00, 0x80)
    private val NAVY_SOFT = Color.rgb(0xEC, 0xEF, 0xFA)
    private val TEXT_DARK = Color.rgb(0x10, 0x18, 0x30)
    private val TEXT_MUTED = Color.rgb(0x52, 0x60, 0x7A)
    private val LINE_LIGHT = Color.rgb(0xD8, 0xDF, 0xEC)
    private val ROW_ALT = Color.rgb(0xF6, 0xF7, 0xFB)

    fun writePdfToStream(
        label: String,
        timestampMillis: Long,
        summary: CounterSummary,
        outputStream: OutputStream
    ): Boolean {
        var document: PdfDocument? = null
        return try {
            document = createReportDocument(label, timestampMillis, summary)
            document.writeTo(outputStream)
            true
        } catch (_: Exception) {
            false
        } finally {
            try {
                document?.close()
            } catch (_: Exception) {
                // Ignore close errors
            }
        }
    }

    fun printReport(
        context: Context,
        label: String,
        timestampMillis: Long,
        summary: CounterSummary
    ): Boolean {
        return try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return false
            val jobName = "MoneyCounterIndia_${CurrencyCalculator.formatDateForFile(timestampMillis)}"
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("$jobName.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(1)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    if (destination == null) {
                        callback?.onWriteFailed("Invalid output destination")
                        return
                    }
                    val document = createReportDocument(label, timestampMillis, summary)
                    try {
                        FileOutputStream(destination.fileDescriptor).use { out ->
                            document.writeTo(out)
                        }
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    } finally {
                        document.close()
                    }
                }
            }
            printManager.print(jobName, adapter, PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .build()
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun createReportDocument(
        label: String,
        timestampMillis: Long,
        summary: CounterSummary
    ): PdfDocument {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        val contentWidth = PAGE_WIDTH - MARGIN * 2f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = LINE_LIGHT
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ASHOKA_NAVY
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_MUTED
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ASHOKA_NAVY
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 11f
        }
        val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TEXT_DARK
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Top Tricolor bar
        val bandWidth = PAGE_WIDTH / 3f
        fillPaint.color = SAFFRON
        canvas.drawRect(0f, 0f, bandWidth, 8f, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawRect(bandWidth, 0f, bandWidth * 2f, 8f, fillPaint)
        fillPaint.color = INDIA_GREEN
        canvas.drawRect(bandWidth * 2f, 0f, PAGE_WIDTH.toFloat(), 8f, fillPaint)

        // Header with Ashoka Chakra emblem
        drawMiniAshokaChakra(canvas, MARGIN + 22f, 52f, 18f)
        canvas.drawText("MONEY COUNTER INDIA", MARGIN + 50f, 49f, titlePaint)
        canvas.drawText("Official Offline Currency Counting Report", MARGIN + 50f, 65f, subtitlePaint)

        val dateStr = CurrencyCalculator.formatDateTime(timestampMillis)
        val rightDatePaint = Paint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText(dateStr, PAGE_WIDTH - MARGIN, 49f, rightDatePaint)
        if (label.isNotBlank()) {
            val rightLabelPaint = Paint(cellBoldPaint).apply {
                textAlign = Paint.Align.RIGHT
                color = TEXT_DARK
            }
            canvas.drawText(label.take(32), PAGE_WIDTH - MARGIN, 65f, rightLabelPaint)
        }

        // Divider
        strokePaint.color = LINE_LIGHT
        canvas.drawLine(MARGIN, 84f, PAGE_WIDTH - MARGIN, 84f, strokePaint)

        // Grand Total Summary Banner
        val heroRect = RectF(MARGIN, 98f, PAGE_WIDTH - MARGIN, 186f)
        fillPaint.color = ASHOKA_NAVY
        canvas.drawRoundRect(heroRect, 10f, 10f, fillPaint)

        val heroLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(205, 255, 255, 255)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val heroTotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val heroWordsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 10f
        }
        canvas.drawText("GRAND TOTAL AMOUNT", MARGIN + 18f, 120f, heroLabelPaint)
        canvas.drawText(CurrencyCalculator.formatInr(summary.grandTotalAmount), MARGIN + 18f, 152f, heroTotalPaint)
        canvas.drawText(
            CurrencyCalculator.toIndianWords(summary.grandTotalAmount).take(68),
            MARGIN + 18f,
            172f,
            heroWordsPaint
        )

        val heroRightLabel = Paint(heroLabelPaint).apply { textAlign = Paint.Align.RIGHT }
        val heroRightVal = Paint(heroWordsPaint).apply {
            textAlign = Paint.Align.RIGHT
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = Color.WHITE
        }
        canvas.drawText("TOTAL PIECES", PAGE_WIDTH - MARGIN - 18f, 120f, heroRightLabel)
        canvas.drawText(
            "${CurrencyCalculator.formatIndianNumber(summary.totalPieces)} pcs",
            PAGE_WIDTH - MARGIN - 18f,
            138f,
            heroRightVal
        )
        canvas.drawText(
            "Notes: ${CurrencyCalculator.formatInr(summary.notesTotalAmount)}",
            PAGE_WIDTH - MARGIN - 18f,
            156f,
            Paint(heroWordsPaint).apply { textAlign = Paint.Align.RIGHT }
        )
        canvas.drawText(
            "Coins: ${CurrencyCalculator.formatInr(summary.coinsTotalAmount)}",
            PAGE_WIDTH - MARGIN - 18f,
            172f,
            Paint(heroWordsPaint).apply { textAlign = Paint.Align.RIGHT }
        )

        // Notes Table
        var cursorY = 216f
        cursorY = drawSectionTable(
            canvas = canvas,
            title = "BANKNOTES BREAKDOWN",
            accentColor = SAFFRON,
            denominations = Denomination.NOTES,
            summary = summary,
            sectionTotal = summary.notesTotalAmount,
            sectionCount = summary.notesCount,
            startY = cursorY,
            contentWidth = contentWidth,
            fillPaint = fillPaint,
            strokePaint = strokePaint,
            sectionPaint = sectionPaint,
            cellPaint = cellPaint,
            cellBoldPaint = cellBoldPaint
        )

        cursorY += 26f

        // Coins Table
        drawSectionTable(
            canvas = canvas,
            title = "COINS BREAKDOWN",
            accentColor = INDIA_GREEN,
            denominations = Denomination.COINS,
            summary = summary,
            sectionTotal = summary.coinsTotalAmount,
            sectionCount = summary.coinsCount,
            startY = cursorY,
            contentWidth = contentWidth,
            fillPaint = fillPaint,
            strokePaint = strokePaint,
            sectionPaint = sectionPaint,
            cellPaint = cellPaint,
            cellBoldPaint = cellBoldPaint
        )

        // Footer
        val footerY = PAGE_HEIGHT - 36f
        strokePaint.color = LINE_LIGHT
        canvas.drawLine(MARGIN, footerY - 14f, PAGE_WIDTH - MARGIN, footerY - 14f, strokePaint)
        canvas.drawText(
            "Generated 100% offline by Money Counter India • No online database used",
            MARGIN,
            footerY,
            subtitlePaint
        )
        val pageLabelPaint = Paint(subtitlePaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Page 1 of 1", PAGE_WIDTH - MARGIN, footerY, pageLabelPaint)

        // Bottom Tricolor stripe
        fillPaint.color = SAFFRON
        canvas.drawRect(0f, PAGE_HEIGHT - 6f, bandWidth, PAGE_HEIGHT.toFloat(), fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawRect(bandWidth, PAGE_HEIGHT - 6f, bandWidth * 2f, PAGE_HEIGHT.toFloat(), fillPaint)
        fillPaint.color = INDIA_GREEN
        canvas.drawRect(bandWidth * 2f, PAGE_HEIGHT - 6f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), fillPaint)

        document.finishPage(page)
        return document
    }

    private fun drawSectionTable(
        canvas: Canvas,
        title: String,
        accentColor: Int,
        denominations: List<Denomination>,
        summary: CounterSummary,
        sectionTotal: Long,
        sectionCount: Long,
        startY: Float,
        contentWidth: Float,
        fillPaint: Paint,
        strokePaint: Paint,
        sectionPaint: Paint,
        cellPaint: Paint,
        cellBoldPaint: Paint
    ): Float {
        var y = startY
        // Accent bar + section heading
        fillPaint.color = accentColor
        canvas.drawRect(MARGIN, y - 11f, MARGIN + 4f, y + 2f, fillPaint)
        canvas.drawText(title, MARGIN + 10f, y, sectionPaint)
        y += 12f

        val col1X = MARGIN + 12f
        val col2X = MARGIN + contentWidth * 0.48f
        val col3X = PAGE_WIDTH - MARGIN - 12f

        val rightCellPaint = Paint(cellPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightBoldPaint = Paint(cellBoldPaint).apply { textAlign = Paint.Align.RIGHT }
        val centerHeaderPaint = Paint(cellBoldPaint).apply {
            textAlign = Paint.Align.CENTER
            color = ASHOKA_NAVY
        }
        val rightHeaderPaint = Paint(cellBoldPaint).apply {
            textAlign = Paint.Align.RIGHT
            color = ASHOKA_NAVY
        }

        // Table header
        fillPaint.color = NAVY_SOFT
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, fillPaint)
        canvas.drawText("Denomination", col1X, y + 16f, Paint(cellBoldPaint).apply { color = ASHOKA_NAVY })
        canvas.drawText("Quantity", col2X, y + 16f, centerHeaderPaint)
        canvas.drawText("Amount (₹)", col3X, y + 16f, rightHeaderPaint)
        y += 24f

        val centerCellPaint = Paint(cellPaint).apply { textAlign = Paint.Align.CENTER }

        denominations.forEachIndexed { index, denom ->
            if (index % 2 == 1) {
                fillPaint.color = ROW_ALT
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 24f, fillPaint)
            }
            val qty = summary.quantityOf(denom)
            val subtotal = summary.subtotalOf(denom)

            canvas.drawText(denom.description, col1X, y + 16f, cellPaint)
            canvas.drawText(CurrencyCalculator.formatIndianNumber(qty), col2X, y + 16f, centerCellPaint)
            canvas.drawText(CurrencyCalculator.formatInr(subtotal), col3X, y + 16f, if (qty > 0) rightBoldPaint else rightCellPaint)

            strokePaint.color = LINE_LIGHT
            canvas.drawLine(MARGIN, y + 24f, PAGE_WIDTH - MARGIN, y + 24f, strokePaint)
            y += 24f
        }

        // Subtotal row
        fillPaint.color = NAVY_SOFT
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f, fillPaint)
        canvas.drawText("Subtotal", col1X, y + 17f, cellBoldPaint)
        canvas.drawText(
            "${CurrencyCalculator.formatIndianNumber(sectionCount)} pcs",
            col2X,
            y + 17f,
            Paint(cellBoldPaint).apply { textAlign = Paint.Align.CENTER }
        )
        canvas.drawText(
            CurrencyCalculator.formatInr(sectionTotal),
            col3X,
            y + 17f,
            rightBoldPaint
        )
        return y + 26f
    }

    private fun drawMiniAshokaChakra(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ASHOKA_NAVY
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ASHOKA_NAVY
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, stroke)
        canvas.drawCircle(cx, cy, radius * 0.16f, fill)

        val inner = radius - 1.5f
        for (i in 0 until 24) {
            val angle = i * 15.0 * PI / 180.0
            val p = Path().apply {
                moveTo(cx, cy)
                lineTo(cx + inner * cos(angle).toFloat(), cy + inner * sin(angle).toFloat())
            }
            stroke.strokeWidth = 1f
            canvas.drawPath(p, stroke)
        }
    }
}
