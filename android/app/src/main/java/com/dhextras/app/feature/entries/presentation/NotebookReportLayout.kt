package com.dhextras.app.feature.entries.presentation

import com.dhextras.app.core.domain.NotebookReportData
import kotlin.math.ceil

data class ComputedNotebookRow(
    val dateDisplay: String,
    val lotLines: List<String>,
    val height: Float,
)

data class ComputedNotebookLayout(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val headerBlockHeight: Float,
    val workerNameLines: List<String>,
    val rows: List<ComputedNotebookRow>,
    val holeYPositions: List<Float>,
)

object NotebookReportLayout {
    const val CANVAS_WIDTH: Int = 1080
    const val MARGIN_LINE_X: Float = 92f
    const val CONTENT_LEFT: Float = 122f
    const val CONTENT_RIGHT: Float = 1032f
    const val TABLE_WIDTH: Float = CONTENT_RIGHT - CONTENT_LEFT
    const val DATE_COL_WIDTH: Float = 320f
    const val LOT_COL_WIDTH: Float = TABLE_WIDTH - DATE_COL_WIDTH

    const val TABLE_HEADER_HEIGHT: Float = 96f
    const val TOTAL_ROW_HEIGHT: Float = 76f
    const val BOTTOM_PADDING: Float = 58f
    const val MIN_CANVAS_HEIGHT: Int = 660
    const val MAX_PREVIEW_TEXTURE_DIM: Int = 4096
    const val MAX_EXPORT_TEXTURE_DIM: Int = 8192

    fun wrapWords(
        text: String,
        maxWidth: Float,
        measureWidth: (String) -> Float,
    ): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return listOf("")
        val words = trimmed.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (measureWidth(candidate) <= maxWidth || current.isEmpty()) {
                current = candidate
            } else {
                lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        return lines
    }

    fun wrapWorkerName(
        workerNameUpper: String,
        maxWidth: Float,
        measureWidth: (String) -> Float,
    ): List<String> {
        val rawLines = wrapWords(workerNameUpper, maxWidth, measureWidth)
        if (rawLines.size <= 2) return rawLines
        val first = rawLines[0]
        var second = rawLines.drop(1).joinToString(" ")
        while (second.length > 3 && measureWidth("$second…") > maxWidth) {
            second = second.dropLast(1).trimEnd()
        }
        return listOf(first, "$second…")
    }

    fun computeHoleYPositions(height: Float): List<Float> {
        if (height <= 820f) {
            return listOf(128f, height / 2f, height - 128f)
        }
        val result = mutableListOf<Float>()
        var y = 128f
        while (y <= height - 104f) {
            result.add(y)
            y += 310f
        }
        return result
    }

    fun computeLayout(
        data: NotebookReportData,
        measureLotWidth: (String) -> Float,
        measureNameWidth: (String) -> Float,
    ): ComputedNotebookLayout {
        val workerNameLines = wrapWorkerName(
            workerNameUpper = data.workerNameUpper,
            maxWidth = TABLE_WIDTH - 24f,
            measureWidth = measureNameWidth,
        )
        val headerBlockHeight = if (workerNameLines.size > 1) 256f else 216f
        val maxLotLineWidth = LOT_COL_WIDTH - 40f

        val rows = data.rows.map { row ->
            val wrapped = wrapWords(row.lotsDisplay, maxLotLineWidth, measureLotWidth)
            val rowHeight = maxOf(76f, wrapped.size * 44f + 32f)
            ComputedNotebookRow(
                dateDisplay = row.dateDisplay,
                lotLines = wrapped,
                height = rowHeight,
            )
        }

        val rowsTotalHeight = rows.sumOf { it.height.toDouble() }.toFloat()
        val computedHeight = ceil(
            (headerBlockHeight + TABLE_HEADER_HEIGHT + rowsTotalHeight + TOTAL_ROW_HEIGHT + BOTTOM_PADDING).toDouble(),
        ).toInt()
        val canvasHeight = maxOf(MIN_CANVAS_HEIGHT, computedHeight)

        return ComputedNotebookLayout(
            canvasWidth = CANVAS_WIDTH,
            canvasHeight = canvasHeight,
            headerBlockHeight = headerBlockHeight,
            workerNameLines = workerNameLines,
            rows = rows,
            holeYPositions = computeHoleYPositions(canvasHeight.toFloat()),
        )
    }

    fun computeScaleFactor(width: Int, height: Int, maxDimension: Int): Float {
        val largest = maxOf(width, height)
        if (largest <= maxDimension || largest <= 0) return 1f
        return maxDimension.toFloat() / largest.toFloat()
    }
}
