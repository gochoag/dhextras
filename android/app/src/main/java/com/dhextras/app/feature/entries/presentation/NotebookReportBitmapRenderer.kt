package com.dhextras.app.feature.entries.presentation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.dhextras.app.BuildConfig
import com.dhextras.app.R
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.NotebookReportData
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.roundToInt

object NotebookReportBitmapRenderer {

    fun renderPreviewBitmap(context: Context, data: NotebookReportData): Bitmap =
        renderScaledBitmap(context, data, NotebookReportLayout.MAX_PREVIEW_TEXTURE_DIM)

    fun renderExportBitmap(context: Context, data: NotebookReportData): Bitmap =
        renderScaledBitmap(context, data, NotebookReportLayout.MAX_EXPORT_TEXTURE_DIM)

    private fun renderScaledBitmap(
        context: Context,
        data: NotebookReportData,
        maxDimension: Int,
    ): Bitmap {
        val boldTypeface = ResourcesCompat.getFont(context, R.font.atkinson_hyperlegible_bold)
            ?: Typeface.DEFAULT_BOLD

        val isHours = data.entryType == EntryType.HOURS
        val accentColor = if (isHours) Color.parseColor("#14532D") else Color.parseColor("#7C3F00")
        val headerFillColor = if (isHours) Color.parseColor("#E4F1E7") else Color.parseColor("#FBEAD6")
        val borderColor = if (isHours) Color.parseColor("#344736") else Color.parseColor("#5C432D")
        val inkColor = Color.parseColor("#111C12")

        val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = boldTypeface
            textSize = 32f
            fontFeatureSettings = "tnum"
        }

        val nameTextSize = fitTextSize(
            data.workerNameUpper,
            boldTypeface,
            46f,
            30f,
            NotebookReportLayout.TABLE_WIDTH - 24f,
        )
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
            textSize = nameTextSize
        }

        val layout = NotebookReportLayout.computeLayout(
            data = data,
            measureLotWidth = { rowTextPaint.measureText(it) },
            measureNameWidth = { namePaint.measureText(it) },
        )

        val scale = NotebookReportLayout.computeScaleFactor(
            layout.canvasWidth,
            layout.canvasHeight,
            maxDimension,
        )
        val targetWidth = (layout.canvasWidth * scale).roundToInt().coerceAtLeast(1)
        val targetHeight = (layout.canvasHeight * scale).roundToInt().coerceAtLeast(1)

        val bitmap = try {
            Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        } catch (oom: OutOfMemoryError) {
            throw IOException("Insufficient memory to render notebook report image", oom)
        }
        val canvas = Canvas(bitmap)
        if (scale < 1f) {
            canvas.scale(scale, scale)
        }

        // Warm ruled notebook paper ground
        canvas.drawColor(Color.parseColor("#FFFDF7"))

        val ruledLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE7F5")
            strokeWidth = 2f
        }
        var ruleY = 64f
        while (ruleY < layout.canvasHeight - 18f) {
            canvas.drawLine(0f, ruleY, layout.canvasWidth.toFloat(), ruleY, ruledLinePaint)
            ruleY += 52f
        }

        // Classic vertical red left margin line
        val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5A0A0")
            strokeWidth = 3f
        }
        canvas.drawLine(
            NotebookReportLayout.MARGIN_LINE_X,
            0f,
            NotebookReportLayout.MARGIN_LINE_X,
            layout.canvasHeight.toFloat(),
            marginPaint,
        )

        // Left binding punch holes scaling cleanly with sheet height
        val holeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAE4D7")
            style = Paint.Style.FILL
        }
        val holeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9C0AE")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        for (hy in layout.holeYPositions) {
            canvas.drawCircle(44f, hy, 16f, holeFillPaint)
            canvas.drawCircle(44f, hy, 16f, holeStrokePaint)
        }

        // Centered uppercase worker name (1 or 2 lines) + section/month header
        val centerX = NotebookReportLayout.CONTENT_LEFT + NotebookReportLayout.TABLE_WIDTH / 2f
        if (layout.workerNameLines.size == 1) {
            canvas.drawText(layout.workerNameLines[0], centerX, 98f, namePaint)
        } else {
            canvas.drawText(layout.workerNameLines[0], centerX, 82f, namePaint)
            canvas.drawText(layout.workerNameLines[1], centerX, 126f, namePaint)
        }

        val subHeaderY = if (layout.workerNameLines.size > 1) 186f else 156f
        val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            typeface = boldTypeface
            textAlign = Paint.Align.CENTER
            textSize = fitTextSize(
                data.sectionMonthUpper,
                boldTypeface,
                33f,
                22f,
                NotebookReportLayout.TABLE_WIDTH - 24f,
            )
            fontFeatureSettings = "tnum"
        }
        canvas.drawText(data.sectionMonthUpper, centerX, subHeaderY, subHeaderPaint)

        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerFillColor
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val cellBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }

        // Table Header: FECHA (DD/MM/AAAA) | LOTE
        var cursorY = layout.headerBlockHeight
        val left = NotebookReportLayout.CONTENT_LEFT
        val right = NotebookReportLayout.CONTENT_RIGHT
        val colSplitX = left + NotebookReportLayout.DATE_COL_WIDTH
        val headerH = NotebookReportLayout.TABLE_HEADER_HEIGHT

        canvas.drawRect(left, cursorY, right, cursorY + headerH, headerBgPaint)
        canvas.drawRect(left, cursorY, right, cursorY + headerH, borderPaint)
        canvas.drawLine(colSplitX, cursorY, colSplitX, cursorY + headerH, borderPaint)

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = boldTypeface
            textSize = 29f
            textAlign = Paint.Align.CENTER
        }
        val headerFormatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            typeface = boldTypeface
            textSize = 21f
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = "tnum"
        }
        canvas.drawText("FECHA", left + NotebookReportLayout.DATE_COL_WIDTH / 2f, cursorY + 42f, headerTitlePaint)
        canvas.drawText("DD/MM/AAAA", left + NotebookReportLayout.DATE_COL_WIDTH / 2f, cursorY + 74f, headerFormatPaint)

        val lotHeaderPaint = Paint(headerTitlePaint).apply { textAlign = Paint.Align.LEFT }
        canvas.drawText("LOTE", colSplitX + 22f, cursorY + 58f, lotHeaderPaint)
        cursorY += headerH

        // Table data rows
        val evenRowBg = Paint().apply {
            color = Color.argb(200, 255, 255, 255)
            style = Paint.Style.FILL
        }
        val oddRowBg = Paint().apply {
            color = Color.argb(135, 250, 248, 240)
            style = Paint.Style.FILL
        }
        val dateTextPaint = Paint(rowTextPaint).apply { textAlign = Paint.Align.CENTER }
        val lotTextPaint = Paint(rowTextPaint).apply { textAlign = Paint.Align.LEFT }
        val fontMetrics = lotTextPaint.fontMetrics
        val baselineOffset = -(fontMetrics.ascent + fontMetrics.descent) / 2f

        layout.rows.forEachIndexed { index, row ->
            val bg = if (index % 2 == 0) evenRowBg else oddRowBg
            canvas.drawRect(left, cursorY, right, cursorY + row.height, bg)
            canvas.drawRect(left, cursorY, right, cursorY + row.height, cellBorderPaint)
            canvas.drawLine(colSplitX, cursorY, colSplitX, cursorY + row.height, cellBorderPaint)

            canvas.drawText(
                row.dateDisplay,
                left + NotebookReportLayout.DATE_COL_WIDTH / 2f,
                cursorY + row.height / 2f + baselineOffset,
                dateTextPaint,
            )

            val blockHeight = row.lotLines.size * 44f
            val firstLineCenterY = cursorY + (row.height - blockHeight) / 2f + 22f
            row.lotLines.forEachIndexed { lineIdx, line ->
                canvas.drawText(
                    line,
                    colSplitX + 22f,
                    firstLineCenterY + lineIdx * 44f + baselineOffset,
                    lotTextPaint,
                )
            }
            cursorY += row.height
        }

        // Footer Total Row ("Total: N")
        val totalH = NotebookReportLayout.TOTAL_ROW_HEIGHT
        canvas.drawRect(left, cursorY, right, cursorY + totalH, headerBgPaint)
        canvas.drawRect(left, cursorY, right, cursorY + totalH, borderPaint)
        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            typeface = boldTypeface
            textSize = 34f
            textAlign = Paint.Align.CENTER
            fontFeatureSettings = "tnum"
        }
        val totalFm = totalPaint.fontMetrics
        val totalBaseline = -(totalFm.ascent + totalFm.descent) / 2f
        canvas.drawText(data.totalLabel, centerX, cursorY + totalH / 2f + totalBaseline, totalPaint)

        return bitmap
    }

    fun writePngAndGetShareUri(context: Context, bitmap: Bitmap): Uri {
        if (bitmap.isRecycled) {
            throw IOException("Cannot export a recycled bitmap")
        }
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "dh_extras_hoja.png")
        FileOutputStream(file).use { out ->
            val encoded = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            if (!encoded) {
                throw IOException("Failed to encode notebook report PNG")
            }
            out.flush()
        }
        return FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file,
        )
    }

    private fun fitTextSize(
        text: String,
        typeface: Typeface,
        maxSize: Float,
        minSize: Float,
        maxWidth: Float,
    ): Float {
        val probe = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.typeface = typeface }
        var size = maxSize
        while (size > minSize) {
            probe.textSize = size
            if (probe.measureText(text) <= maxWidth) return size
            size -= 2f
        }
        return minSize
    }
}
