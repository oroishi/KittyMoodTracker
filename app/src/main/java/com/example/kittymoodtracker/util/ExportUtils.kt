package com.example.kittymoodtracker.util

import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.kittymoodtracker.data.local.account.AccountFiles
import com.example.kittymoodtracker.domain.model.Emotion
import com.example.kittymoodtracker.domain.model.Entry
import java.io.File

/**
 * Текстовое представление эмоции для экспорта (markdown/pdf): для эмоций
 * с собственной иллюстрацией Unicode-emoji уже не отражает фактический значок,
 * поэтому в текст пишем только название.
 */
private fun Emotion.textLabel(): String =
    if (drawableRes == null) "$emoji $title" else title

/**
 * Экспортирует записи в каталог текущего аккаунта (files.exportsDir()).
 * Раньше путь был общим (filesDir/exports), что в многопользовательском режиме
 * привело бы к утечке между аккаунтами.
 */
object ExportUtils {

    fun exportMarkdown(files: AccountFiles, entries: List<Entry>): File {
        val file = File(files.exportsDir(), "kitty_diary_${System.currentTimeMillis()}.md")
        val sb = StringBuilder()
        sb.appendLine("# Kitty Mood Tracker — экспорт")
        sb.appendLine()
        sb.appendLine("Записей: ${entries.size}")
        sb.appendLine()
        entries.sortedByDescending { it.createdAt }.forEach { e ->
            sb.appendLine("---")
            sb.appendLine()
            sb.appendLine("## ${e.title.ifBlank { "Без названия" }}")
            sb.appendLine()
            sb.appendLine("- **Дата:** ${DateUtils.formatDayTime(e.createdAt)}")
            sb.appendLine("- **Эмоция:** ${e.emotion.textLabel()}")
            if (e.attachments.isNotEmpty()) {
                sb.appendLine("- **Вложения:**")
                e.attachments.forEach { a ->
                    sb.appendLine("  - ${a.type.name}: ${a.name ?: "(no name)"} — ${a.remoteUrl ?: a.localUri ?: ""}")
                }
            }
            sb.appendLine()
            sb.appendLine(e.text.ifBlank { "_(текста нет)_" })
            sb.appendLine()
        }
        file.writeText(sb.toString())
        return file
    }

    fun exportPdf(files: AccountFiles, entries: List<Entry>): File {
        val file = File(files.exportsDir(), "kitty_diary_${System.currentTimeMillis()}.pdf")

        val pdf = PdfDocument()
        val pageWidth = 595  // A4 ~ 595x842
        val pageHeight = 842
        val margin = 36
        val titlePaint = Paint().apply {
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = Paint().apply { textSize = 12f }
        val labelPaint = Paint().apply {
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas
        var y = margin + 20
        canvas.drawText("Kitty Mood Tracker — Дневник", margin.toFloat(), y.toFloat(), titlePaint)
        y += 26
        canvas.drawText("Записей: ${entries.size}", margin.toFloat(), y.toFloat(), textPaint)
        y += 20

        fun newPage() {
            pdf.finishPage(page)
            pageNumber++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = pdf.startPage(pageInfo)
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(needed: Int) {
            if (y + needed > pageHeight - margin) newPage()
        }

        fun drawWrapped(text: String, paint: Paint, lineHeight: Int = 16) {
            val words = text.split(" ")
            var line = StringBuilder()
            val maxWidth = pageWidth - 2 * margin
            for (w in words) {
                val candidate = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(candidate) > maxWidth) {
                    ensureSpace(lineHeight + 2)
                    canvas.drawText(line.toString(), margin.toFloat(), y.toFloat(), paint)
                    y += lineHeight
                    line = StringBuilder(w)
                } else {
                    line = StringBuilder(candidate)
                }
            }
            if (line.isNotEmpty()) {
                ensureSpace(lineHeight + 2)
                canvas.drawText(line.toString(), margin.toFloat(), y.toFloat(), paint)
                y += lineHeight
            }
        }

        entries.sortedByDescending { it.createdAt }.forEach { e ->
            ensureSpace(60)
            y += 8
            val titlePrefix = if (e.emotion.drawableRes == null) "${e.emotion.emoji} " else ""
            drawWrapped("${titlePrefix}${e.title.ifBlank { "Без названия" }}", titlePaint, 22)
            drawWrapped(
                "${DateUtils.formatDayTime(e.createdAt)}  •  ${e.emotion.title}",
                labelPaint, 14
            )
            y += 4
            drawWrapped(e.text.ifBlank { "(текста нет)" }, textPaint, 16)
            if (e.attachments.isNotEmpty()) {
                drawWrapped("Вложения: " +
                    e.attachments.joinToString { "${it.type.name}:${it.name ?: ""}" },
                    labelPaint, 14
                )
            }
            y += 12
        }

        pdf.finishPage(page)
        file.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        return file
    }
}
