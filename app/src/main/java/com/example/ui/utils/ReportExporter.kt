package com.example.ui.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.PrintWriter

object ReportExporter {

    fun shareCsvReport(
        context: Context,
        filename: String,
        headers: List<String>,
        rows: List<List<String>>,
        subject: String
    ) {
        try {
            val file = File(context.cacheDir, filename)
            PrintWriter(FileOutputStream(file)).use { writer ->
                // Write headers
                writer.println(headers.joinToString(","))
                // Write rows
                for (row in rows) {
                    val escapedRow = row.map { field ->
                        val clean = field.replace("\"", "\"\"")
                        if (clean.contains(",") || clean.contains("\n") || clean.contains("\"")) {
                            "\"$clean\""
                        } else {
                            clean
                        }
                    }
                    writer.println(escapedRow.joinToString(","))
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share CSV via"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun sharePdfReport(
        context: Context,
        filename: String,
        title: String,
        headers: List<String>,
        rows: List<List<String>>,
        subject: String
    ) {
        try {
            val file = File(context.cacheDir, filename)
            val pdfDocument = PdfDocument()
            
            val width = 595
            val height = 842
            var pageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(width, height, pageNum).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas: Canvas = page.canvas
            val paint = Paint()

            // Header Section
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 15f
            paint.color = android.graphics.Color.BLACK
            canvas.drawText(title, 40f, 50f, paint)

            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.color = android.graphics.Color.GRAY
            val todayStr = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            canvas.drawText("Generated secure offline report: $todayStr", 40f, 65f, paint)

            // Draw line
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = android.graphics.Color.LTGRAY
            canvas.drawLine(40f, 75f, 555f, 75f, paint)

            paint.style = Paint.Style.FILL
            paint.color = android.graphics.Color.BLACK

            // Write Headers
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 9f
            
            val colsCount = headers.size
            val availableWidth = 515f
            val colWidth = availableWidth / colsCount
            var y = 100f

            for (i in headers.indices) {
                val x = 40f + (i * colWidth)
                canvas.drawText(headers[i], x, y, paint)
            }

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            y += 15f

            // Write items
            for (row in rows) {
                if (y > 780f) {
                    pdfDocument.finishPage(page)
                    pageNum++
                    pageInfo = PdfDocument.PageInfo.Builder(width, height, pageNum).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    y = 50f

                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    paint.textSize = 11f
                    canvas.drawText("$title (Page $pageNum)", 40f, 40f, paint)
                    
                    paint.style = Paint.Style.STROKE
                    paint.color = android.graphics.Color.LTGRAY
                    canvas.drawLine(40f, 48f, 555f, 48f, paint)
                    paint.style = Paint.Style.FILL
                    paint.color = android.graphics.Color.BLACK

                    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                    paint.textSize = 9f
                    y = 70f
                }

                for (i in row.indices) {
                    if (i < colsCount) {
                        val text = row[i]
                        val x = 40f + (i * colWidth)
                        val maxChars = (colWidth / 5.5).toInt().coerceAtLeast(4)
                        val truncated = if (text.length > maxChars) text.take(maxChars - 2) + ".." else text
                        canvas.drawText(truncated, x, y, paint)
                    }
                }

                // Subtly outline row boundary
                paint.style = Paint.Style.STROKE
                paint.color = android.graphics.Color.parseColor("#EAEAEA")
                canvas.drawLine(40f, y + 4f, 555f, y + 4f, paint)
                paint.style = Paint.Style.FILL
                paint.color = android.graphics.Color.BLACK

                y += 20f
            }

            pdfDocument.finishPage(page)

            FileOutputStream(file).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF via"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
