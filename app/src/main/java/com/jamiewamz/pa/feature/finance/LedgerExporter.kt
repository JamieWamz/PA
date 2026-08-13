package com.jamiewamz.pa.feature.finance

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.jamiewamz.pa.core.database.TransactionDirection
import com.jamiewamz.pa.core.database.TransactionEntity
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class LedgerExportFormat(val extension: String, val mimeType: String) {
    PDF("pdf", "application/pdf"),
    CSV("csv", "text/csv"),
}

class LedgerExporter(private val context: Context) {
    suspend fun export(
        destination: Uri,
        format: LedgerExportFormat,
        transactions: List<TransactionEntity>,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(transactions.isNotEmpty()) { "There are no transactions to export" }
            val output = context.contentResolver.openOutputStream(destination, "w")
                ?: error("The selected file could not be opened")
            output.use { stream ->
                when (format) {
                    LedgerExportFormat.CSV -> stream.writer(Charsets.UTF_8).use { writer ->
                        writer.write(LedgerExportFormatter.csv(transactions))
                    }
                    LedgerExportFormat.PDF -> writePdf(stream, transactions)
                }
            }
            transactions.size
        }
    }

    private fun writePdf(
        output: java.io.OutputStream,
        transactions: List<TransactionEntity>,
    ) {
        val sorted = transactions.sortedByDescending(TransactionEntity::occurredAt)
        val document = PdfDocument()
        try {
            sorted.chunked(ROWS_PER_PAGE).forEachIndexed { pageIndex, rows ->
                val pageNumber = pageIndex + 1
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
                )
                val canvas = page.canvas
                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(25, 48, 43)
                    textSize = 22f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(30, 70, 62)
                    textSize = 10f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(25, 25, 25)
                    textSize = 9f
                }
                val mutedPaint = Paint(bodyPaint).apply { color = Color.rgb(90, 90, 90) }

                canvas.drawText("PA transaction history", MARGIN, 52f, titlePaint)
                canvas.drawText(
                    "Generated ${PDF_GENERATED_FORMAT.format(Instant.now().atZone(ZoneId.systemDefault()))}",
                    MARGIN,
                    72f,
                    mutedPaint,
                )
                canvas.drawText("Date", MARGIN, 103f, headerPaint)
                canvas.drawText("Type", 145f, 103f, headerPaint)
                canvas.drawText("Amount", 205f, 103f, headerPaint)
                canvas.drawText("Counterparty", 315f, 103f, headerPaint)
                canvas.drawLine(MARGIN, 109f, PAGE_WIDTH - MARGIN, 109f, headerPaint)

                rows.forEachIndexed { rowIndex, transaction ->
                    val y = 129f + rowIndex * ROW_HEIGHT
                    canvas.drawText(formatPdfDate(transaction.occurredAt), MARGIN, y, bodyPaint)
                    canvas.drawText(
                        if (transaction.direction == TransactionDirection.INCOME) "Income" else "Expense",
                        145f,
                        y,
                        bodyPaint,
                    )
                    canvas.drawText(
                        "${transaction.currency} ${minorAmount(transaction.amountMinor)}",
                        205f,
                        y,
                        bodyPaint,
                    )
                    canvas.drawText(
                        fitText(transaction.counterparty, bodyPaint, 235f),
                        315f,
                        y,
                        bodyPaint,
                    )
                }
                canvas.drawText(
                    "Page $pageNumber of ${(sorted.size + ROWS_PER_PAGE - 1) / ROWS_PER_PAGE}",
                    PAGE_WIDTH - 105f,
                    PAGE_HEIGHT - 28f,
                    mutedPaint,
                )
                document.finishPage(page)
            }
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    private fun fitText(text: String, paint: Paint, width: Float): String {
        val clean = text.replace(Regex("[\\r\\n\\t]+"), " ").trim()
        if (paint.measureText(clean) <= width) return clean
        val suffix = "…"
        val count = paint.breakText(clean, true, width - paint.measureText(suffix), null)
        return clean.take(count).trimEnd() + suffix
    }

    private fun formatPdfDate(timestamp: Long): String = PDF_DATE_FORMAT.format(
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()),
    )

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 40f
        const val ROW_HEIGHT = 23f
        const val ROWS_PER_PAGE = 28
        val PDF_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        val PDF_GENERATED_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z")
    }
}

internal object LedgerExportFormatter {
    private val dateFormat = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    fun csv(transactions: List<TransactionEntity>): String = buildString {
        appendLine("occurred_at,direction,amount,currency,counterparty,note,reviewed,source_notification")
        transactions.sortedByDescending(TransactionEntity::occurredAt).forEach { item ->
            append(
                listOf(
                    dateFormat.format(
                        Instant.ofEpochMilli(item.occurredAt).atZone(ZoneId.systemDefault()),
                    ),
                    item.direction.name.lowercase(),
                    minorAmount(item.amountMinor),
                    item.currency,
                    item.counterparty,
                    item.note,
                    item.isReviewed.toString(),
                    item.sourceNotificationKey.orEmpty(),
                ).joinToString(",", transform = ::csvCell),
            )
            appendLine()
        }
    }

    private fun csvCell(value: String): String = "\"${value.replace("\"", "\"\"")}\""
}

private fun minorAmount(value: Long): String = BigDecimal.valueOf(value, 2).toPlainString()
