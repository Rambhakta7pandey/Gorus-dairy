package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportCsvAndShare(
        context: Context,
        fileBaseName: String,
        headers: List<String>,
        rows: List<List<String>>,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val safeName = fileBaseName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(exportsDir(context), "$safeName.csv")
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel properly renders Nepali Devanagari script
        sb.append('\uFEFF')
        sb.append(headers.joinToString(",") { escapeCsv(it) }).append("\n")
        rows.forEach { row ->
            sb.append(row.joinToString(",") { escapeCsv(it) }).append("\n")
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", chooserTitle)
    }

    fun exportPdfAndShare(
        context: Context,
        fileBaseName: String,
        businessName: String,
        reportTitle: String,
        subtitle: String,
        headers: List<String>,
        rows: List<List<String>>,
        summaryLines: List<String>,
        chooserTitle: String
    ): Result<Unit> = runCatching {
        val safeName = fileBaseName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(exportsDir(context), "$safeName.pdf")
        val pdf = PdfDocument()

        val pageWidth = 595 // A4 portrait width in pt
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val titlePaint = Paint().apply {
            color = Color.rgb(13, 110, 100)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(65, 82, 79)
            textSize = 11f
        }
        val headerBgPaint = Paint().apply {
            color = Color.rgb(13, 110, 100)
        }
        val headerTextPaint = Paint().apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowTextPaint = Paint().apply {
            color = Color.rgb(20, 30, 28)
            textSize = 9.5f
        }
        val zebraPaint = Paint().apply {
            color = Color.rgb(242, 247, 245)
        }
        val linePaint = Paint().apply {
            color = Color.rgb(205, 220, 215)
            strokeWidth = 0.8f
        }
        val summaryPaint = Paint().apply {
            color = Color.rgb(13, 110, 100)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 12f

        fun drawHeaderBlock() {
            canvas.drawText(businessName, margin, y, titlePaint)
            y += 18f
            canvas.drawText(reportTitle, margin, y, summaryPaint)
            y += 14f
            canvas.drawText(subtitle, margin, y, subtitlePaint)
            y += 16f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 12f
        }

        fun drawTableHeader() {
            val colCount = headers.size.coerceAtLeast(1)
            val colWidth = contentWidth / colCount
            canvas.drawRect(margin, y, pageWidth - margin, y + 22f, headerBgPaint)
            headers.forEachIndexed { i, h ->
                val x = margin + i * colWidth + 4f
                canvas.drawText(h.take(26), x, y + 14f, headerTextPaint)
            }
            y += 22f
        }

        drawHeaderBlock()
        if (headers.isNotEmpty()) {
            drawTableHeader()
        }

        val colCount = headers.size.coerceAtLeast(1)
        val colWidth = contentWidth / colCount

        rows.forEachIndexed { rowIndex, row ->
            if (y > pageHeight - 80f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin + 12f
                drawHeaderBlock()
                if (headers.isNotEmpty()) drawTableHeader()
            }
            if (rowIndex % 2 == 1) {
                canvas.drawRect(margin, y, pageWidth - margin, y + 20f, zebraPaint)
            }
            row.forEachIndexed { i, cell ->
                if (i < colCount) {
                    val x = margin + i * colWidth + 4f
                    canvas.drawText(cell.take(30), x, y + 13f, rowTextPaint)
                }
            }
            canvas.drawLine(margin, y + 20f, pageWidth - margin, y + 20f, linePaint)
            y += 20f
        }

        if (summaryLines.isNotEmpty()) {
            y += 14f
            if (y > pageHeight - (summaryLines.size * 16f + 40f)) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin + 20f
            }
            summaryLines.forEach { line ->
                canvas.drawText(line, margin, y, summaryPaint)
                y += 16f
            }
        }

        pdf.finishPage(page)
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()

        shareFile(context, file, "application/pdf", chooserTitle)
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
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
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
