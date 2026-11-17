package com.colourmatch.app.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.colourmatch.app.core.color.ColorConverter
import com.colourmatch.app.core.color.RgbColor
import com.colourmatch.app.data.model.PaintSwatch
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exports color palettes and paint specifications as PNG cards, PDF spec sheets, and Adobe ASE files.
 */
@Singleton
class PaletteExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private fun exportsDir(): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    fun exportPngPaletteCard(
        title: String,
        colors: List<Pair<String, RgbColor>>
    ): File {
        val width = 1200
        val height = 800
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Studio warm-paper background
        canvas.drawColor(Color.parseColor("#F7F5F0"))

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E6A63")
            textSize = 20f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C1B1F")
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E6A63")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2DDD5")
            strokeWidth = 2f
        }

        val padX = 64f
        canvas.drawText("COLOURMATCH STUDIO", padX, 74f, headerPaint)
        val safeTitle = title.ifBlank { "Untitled Palette" }
        canvas.drawText(safeTitle, padX, 128f, titlePaint)
        val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        canvas.drawText("${colors.size} curated colors  •  $dateLabel", padX, 166f, subtitlePaint)
        canvas.drawLine(padX, 194f, width - padX, 194f, dividerPaint)

        if (colors.isNotEmpty()) {
            val displayColors = colors.take(8)
            val cols = displayColors.size.coerceAtMost(4)
            val rows = (displayColors.size + cols - 1) / cols
            val gridTop = 228f
            val gridBottom = 716f
            val gap = 24f
            val cardWidth = (width - padX * 2 - gap * (cols - 1)) / cols
            val cardHeight = (gridBottom - gridTop - gap * (rows - 1)) / rows

            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E5E0D8")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            val swatchPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1C1B1F")
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6E6A63")
                textSize = 18f
                typeface = Typeface.MONOSPACE
            }

            displayColors.forEachIndexed { index, (name, rgb) ->
                val col = index % cols
                val row = index / cols
                val left = padX + col * (cardWidth + gap)
                val top = gridTop + row * (cardHeight + gap)
                val cardRect = RectF(left, top, left + cardWidth, top + cardHeight)

                canvas.drawRoundRect(cardRect, 20f, 20f, cardBgPaint)
                canvas.drawRoundRect(cardRect, 20f, 20f, borderPaint)

                val swatchBottom = top + cardHeight * 0.64f
                val swatchRect = RectF(left + 12f, top + 12f, left + cardWidth - 12f, swatchBottom)
                swatchPaint.color = Color.rgb(rgb.r, rgb.g, rgb.b)
                canvas.drawRoundRect(swatchRect, 14f, 14f, swatchPaint)

                val hex = ColorConverter.rgbToHex(rgb)
                val labelMaxWidth = cardWidth - 36f
                val truncatedName = ellipsize(name, namePaint, labelMaxWidth)
                canvas.drawText(truncatedName, left + 18f, swatchBottom + 38f, namePaint)
                canvas.drawText(
                    "$hex  •  ${rgb.r},${rgb.g},${rgb.b}",
                    left + 18f,
                    swatchBottom + 66f,
                    metaPaint
                )
            }
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8C867E")
            textSize = 18f
        }
        canvas.drawText("Generated with ColourMatch", padX, 762f, footerPaint)

        val outFile = File(exportsDir(), "${sanitizeFileName(safeTitle)}_palette.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        return outFile
    }

    fun exportPdfSpecSheet(
        title: String,
        swatches: List<PaintSwatch>,
        customColors: List<Pair<String, RgbColor>>
    ): File {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val safeTitle = title.ifBlank { "ColourMatch Specification" }

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = 52f

        val brandHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E6A63")
            textSize = 10f
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val docTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C1B1F")
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C1B1F")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C1B1F")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val itemBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#54504A")
            textSize = 10f
            typeface = Typeface.MONOSPACE
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0DBD2")
            strokeWidth = 1f
        }
        val chipPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val chipStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D0CAC0")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        fun ensureSpace(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - 44f) {
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = 48f
            }
        }

        // Document Header
        canvas.drawText("COLOURMATCH PAINT & PALETTE SPECIFICATION", margin, y, brandHeaderPaint)
        y += 26f
        canvas.drawText(safeTitle, margin, y, docTitlePaint)
        y += 16f
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        canvas.drawText("Generated: $dateStr", margin, y, itemBodyPaint)
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 22f

        if (swatches.isNotEmpty()) {
            ensureSpace(30f)
            canvas.drawText("Matched Paint Swatches (${swatches.size})", margin, y, sectionPaint)
            y += 18f

            for (swatch in swatches) {
                ensureSpace(56f)
                val rgb = swatch.rgb
                chipPaint.color = Color.rgb(rgb.r, rgb.g, rgb.b)
                val chipRect = RectF(margin, y, margin + 36f, y + 36f)
                canvas.drawRoundRect(chipRect, 6f, 6f, chipPaint)
                canvas.drawRoundRect(chipRect, 6f, 6f, chipStrokePaint)

                val textX = margin + 48f
                canvas.drawText(
                    "${swatch.brand}  •  ${swatch.code}  —  ${swatch.name}",
                    textX,
                    y + 14f,
                    itemTitlePaint
                )
                canvas.drawText(
                    "HEX ${swatch.hex}  |  RGB(${rgb.r}, ${rgb.g}, ${rgb.b})  |  LRV ${swatch.lrv}  |  ${swatch.family}",
                    textX,
                    y + 30f,
                    itemBodyPaint
                )
                y += 46f
                canvas.drawLine(margin, y - 4f, pageWidth - margin, y - 4f, linePaint)
            }
            y += 12f
        }

        if (customColors.isNotEmpty()) {
            ensureSpace(30f)
            canvas.drawText("Custom Palette Colors (${customColors.size})", margin, y, sectionPaint)
            y += 18f

            for ((name, rgb) in customColors) {
                ensureSpace(56f)
                chipPaint.color = Color.rgb(rgb.r, rgb.g, rgb.b)
                val chipRect = RectF(margin, y, margin + 36f, y + 36f)
                canvas.drawRoundRect(chipRect, 6f, 6f, chipPaint)
                canvas.drawRoundRect(chipRect, 6f, 6f, chipStrokePaint)

                val hex = ColorConverter.rgbToHex(rgb)
                val hsl = ColorConverter.rgbToHsl(rgb)
                val cmyk = ColorConverter.rgbToCmyk(rgb)
                val textX = margin + 48f
                canvas.drawText(name, textX, y + 14f, itemTitlePaint)
                canvas.drawText(
                    "HEX $hex  |  RGB(${rgb.r}, ${rgb.g}, ${rgb.b})  |  HSL(${hsl.h.toInt()}°, ${hsl.s.toInt()}%, ${hsl.l.toInt()}%)  |  CMYK(${cmyk.c},${cmyk.m},${cmyk.y},${cmyk.k})",
                    textX,
                    y + 30f,
                    itemBodyPaint
                )
                y += 46f
                canvas.drawLine(margin, y - 4f, pageWidth - margin, y - 4f, linePaint)
            }
        }

        pdf.finishPage(page)

        val outFile = File(exportsDir(), "${sanitizeFileName(safeTitle)}_spec.pdf")
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        pdf.close()
        return outFile
    }

    fun exportAseSwatchFile(
        title: String,
        colors: List<Pair<String, RgbColor>>
    ): File {
        val safeTitle = title.ifBlank { "ColourMatch Palette" }
        val bytes = AseWriter.write(safeTitle, colors)
        val outFile = File(exportsDir(), "${sanitizeFileName(safeTitle)}.ase")
        outFile.writeBytes(bytes)
        return outFile
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun sanitizeFileName(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]+"), "_")
            .trim('_')
            .ifEmpty { "palette" }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
