package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.Expense
import java.io.File
import java.io.FileOutputStream

object ExportUtils {

    fun generatePdfReport(
        context: Context,
        reportTitle: String,
        dateRangeText: String,
        currencySymbol: String,
        expenses: List<Expense>
    ): File? {
        return try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 page
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val titlePaint = Paint().apply {
                color = AndroidColor.parseColor("#1E1B4B")
                textSize = 20f
                isFakeBoldText = true
            }

            val subtitlePaint = Paint().apply {
                color = AndroidColor.parseColor("#475569")
                textSize = 12f
            }

            val headerPaint = Paint().apply {
                color = AndroidColor.parseColor("#0F172A")
                textSize = 11f
                isFakeBoldText = true
            }

            val bodyPaint = Paint().apply {
                color = AndroidColor.parseColor("#334155")
                textSize = 10f
            }

            val linePaint = Paint().apply {
                color = AndroidColor.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            var yPos = 40f

            // Document Title
            canvas.drawText("Personal Expense Tracker Report", 40f, yPos, titlePaint)
            yPos += 25f

            // Subtitles
            canvas.drawText("Type: $reportTitle", 40f, yPos, subtitlePaint)
            yPos += 18f
            canvas.drawText("Period: $dateRangeText", 40f, yPos, subtitlePaint)
            yPos += 18f

            val totalAmount = expenses.sumOf { it.amount }
            canvas.drawText("Total Expenses: ${FormatUtils.formatAmount(totalAmount, currencySymbol)}", 40f, yPos, subtitlePaint)
            yPos += 25f

            // Table Line
            canvas.drawLine(40f, yPos, 555f, yPos, linePaint)
            yPos += 20f

            // Table Headers
            canvas.drawText("Date & Time", 40f, yPos, headerPaint)
            canvas.drawText("Category", 150f, yPos, headerPaint)
            canvas.drawText("Payment", 260f, yPos, headerPaint)
            canvas.drawText("Description", 350f, yPos, headerPaint)
            canvas.drawText("Amount", 480f, yPos, headerPaint)
            yPos += 10f

            canvas.drawLine(40f, yPos, 555f, yPos, linePaint)
            yPos += 18f

            // Items
            for (expense in expenses.take(35)) { // First 35 items on page 1
                canvas.drawText("${expense.date} ${expense.time}", 40f, yPos, bodyPaint)
                canvas.drawText(expense.category, 150f, yPos, bodyPaint)
                canvas.drawText(expense.paymentMethod, 260f, yPos, bodyPaint)

                val desc = if (expense.description.length > 20) expense.description.take(17) + "..." else expense.description
                canvas.drawText(if (desc.isBlank()) "-" else desc, 350f, yPos, bodyPaint)

                val amountStr = FormatUtils.formatAmount(expense.amount, currencySymbol)
                canvas.drawText(amountStr, 480f, yPos, bodyPaint)

                yPos += 18f
                if (yPos > 800f) break
            }

            pdfDocument.finishPage(page)

            val exportDir = File(context.cacheDir, "reports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val pdfFile = File(exportDir, "Expense_Report_${System.currentTimeMillis()}.pdf")
            val outputStream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()
            outputStream.close()

            pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun generateCsvReport(
        context: Context,
        reportTitle: String,
        currencySymbol: String,
        expenses: List<Expense>
    ): File? {
        return try {
            val exportDir = File(context.cacheDir, "reports")
            if (!exportDir.exists()) exportDir.mkdirs()

            val csvFile = File(exportDir, "Expense_Report_${System.currentTimeMillis()}.csv")
            val writer = csvFile.bufferedWriter()

            // Header
            writer.write("ID,Date,Time,Category,Payment Method,Description,Amount ($currencySymbol)\n")

            // Rows
            for (e in expenses) {
                val cleanDesc = e.description.replace("\"", "\"\"")
                writer.write("${e.id},\"${e.date}\",\"${e.time}\",\"${e.category}\",\"${e.paymentMethod}\",\"$cleanDesc\",${e.amount}\n")
            }

            // Summary row
            val total = expenses.sumOf { it.amount }
            writer.write("\n Total Expenses,,,,,$total\n")

            writer.flush()
            writer.close()

            csvFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun shareReportFile(context: Context, file: File, mimeType: String) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(intent, "Share Expense Report"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
