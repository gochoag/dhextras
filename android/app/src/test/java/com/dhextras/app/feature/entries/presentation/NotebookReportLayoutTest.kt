package com.dhextras.app.feature.entries.presentation

import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.NotebookReportData
import com.dhextras.app.core.domain.NotebookReportRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class NotebookReportLayoutTest {

    // Deterministic fixed-width measurement: 20px per character (matching typical 33px bold monospace/sans ratio)
    private val fixedCharWidth: (String) -> Float = { text -> text.length * 20f }

    @Test
    fun wrapWordsSplitsRespectingMaxWidthAndHandlesEmptyAndLongSingleWord() {
        assertEquals(listOf(""), NotebookReportLayout.wrapWords("   ", 200f, fixedCharWidth))

        val wrapped = NotebookReportLayout.wrapWords("A1 y B5 y C15 y D20", 160f, fixedCharWidth)
        assertTrue(wrapped.size >= 2)
        for (line in wrapped) {
            assertTrue("Line '$line' exceeded maxWidth", fixedCharWidth(line) <= 160f)
        }
        assertEquals("A1 y B5 y C15 y D20", wrapped.joinToString(" "))

        // Single unbreakable token wider than maxWidth stays intact on its own line
        val singleLong = NotebookReportLayout.wrapWords("SUPERLONGTOKEN", 100f, fixedCharWidth)
        assertEquals(listOf("SUPERLONGTOKEN"), singleLong)
    }

    @Test
    fun wrapWorkerNameCapsAtTwoLinesWithEllipsisForVeryLongNames() {
        val shortName = NotebookReportLayout.wrapWorkerName("CARLOS MENDEZ", 886f, fixedCharWidth)
        assertEquals(listOf("CARLOS MENDEZ"), shortName)

        val twoLineName = NotebookReportLayout.wrapWorkerName(
            "JUAN CARLOS MENDEZ RODRIGUEZ DE LA CRUZ",
            500f,
            fixedCharWidth,
        )
        assertEquals(2, twoLineName.size)
        assertTrue(twoLineName.all { fixedCharWidth(it) <= 500f })

        val ultraLongName = NotebookReportLayout.wrapWorkerName(
            "FRANCISCO ALEJANDRO DEL SAGRADO CORAZON DE JESUS VALDIVIESO MONTENEGRO Y SANTAMARIA",
            400f,
            fixedCharWidth,
        )
        assertEquals(2, ultraLongName.size)
        assertTrue("Second line must end with ellipsis", ultraLongName[1].endsWith("\u2026"))
        assertTrue(
            "Second line '${ultraLongName[1]}' must fit within maxWidth",
            fixedCharWidth(ultraLongName[1]) <= 400f,
        )
    }

    @Test
    fun computeHoleYPositionsProducesThreeHolesForShortSheetsAndScalesForTallSheets() {
        val shortHoles = NotebookReportLayout.computeHoleYPositions(660f)
        assertEquals(listOf(128f, 330f, 532f), shortHoles)

        val boundaryHoles = NotebookReportLayout.computeHoleYPositions(820f)
        assertEquals(3, boundaryHoles.size)

        val tallHoles = NotebookReportLayout.computeHoleYPositions(2400f)
        assertTrue("Expected > 5 punch holes on 2400px canvas, got ${tallHoles.size}", tallHoles.size >= 7)
        assertEquals(128f, tallHoles.first(), 0.01f)
        assertTrue(tallHoles.last() <= 2400f - 104f)
        for (i in 1 until tallHoles.size) {
            assertEquals(310f, tallHoles[i] - tallHoles[i - 1], 0.01f)
        }
    }

    @Test
    fun computeLayoutRespectsMinHeightForEmptyReportAndGrowsForFifteenRows() {
        val emptyData = NotebookReportData(
            entryType = EntryType.HOURS,
            workerNameUpper = "CARLOS MENDEZ",
            sectionMonthUpper = "HORAS EXTRAS - DICIEMBRE 2026",
            rows = emptyList(),
            totalLabel = "Total: 0",
        )
        val emptyLayout = NotebookReportLayout.computeLayout(emptyData, fixedCharWidth, fixedCharWidth)
        assertEquals(NotebookReportLayout.CANVAS_WIDTH, emptyLayout.canvasWidth)
        assertEquals(NotebookReportLayout.MIN_CANVAS_HEIGHT, emptyLayout.canvasHeight)
        assertEquals(216f, emptyLayout.headerBlockHeight, 0.01f)
        assertEquals(3, emptyLayout.holeYPositions.size)

        val fifteenRows = (1..15).map { day ->
            NotebookReportRow(
                dateDisplay = "%02d/12/2026".format(day),
                lotsDisplay = "A$day y B${day + 10} y C${day + 20}",
            )
        }
        val midData = emptyData.copy(rows = fifteenRows, totalLabel = "Total: 15")
        val midLayout = NotebookReportLayout.computeLayout(midData, fixedCharWidth, fixedCharWidth)
        assertEquals(15, midLayout.rows.size)
        assertTrue("15-row canvas must exceed 1400px, got ${midLayout.canvasHeight}", midLayout.canvasHeight > 1400)
        assertTrue("15-row canvas must produce > 3 punch holes", midLayout.holeYPositions.size > 3)
    }

    @Test
    fun computeLayoutAndScaleFactorPreventTextureOverflowOnDense31DayReports() {
        val thirtyLotsPerDay = (1..30).joinToString(" y ") { idx -> "A$idx" }
        val denseRows = (1..31).map { day ->
            NotebookReportRow(
                dateDisplay = "%02d/12/2026".format(day),
                lotsDisplay = thirtyLotsPerDay,
            )
        }
        val denseData = NotebookReportData(
            entryType = EntryType.HOURS,
            workerNameUpper = "MARIA GUADALUPE DEL CARMEN VELASQUEZ MONTOYA DE LOS SANTOS PEREZ",
            sectionMonthUpper = "HORAS EXTRAS - DICIEMBRE 2026",
            rows = denseRows,
            totalLabel = "Total: 31",
        )

        val layout = NotebookReportLayout.computeLayout(
            data = denseData,
            measureLotWidth = { it.length * 22f },
            measureNameWidth = { it.length * 26f },
        )

        assertEquals(2, layout.workerNameLines.size)
        assertEquals(256f, layout.headerBlockHeight, 0.01f)
        assertTrue("Dense 31-day report should exceed 4096px unscaled, got ${layout.canvasHeight}", layout.canvasHeight > 4096)

        val previewScale = NotebookReportLayout.computeScaleFactor(
            layout.canvasWidth,
            layout.canvasHeight,
            NotebookReportLayout.MAX_PREVIEW_TEXTURE_DIM,
        )
        assertTrue("Preview scale must downscale dense report", previewScale < 1f)
        val scaledPreviewHeight = (layout.canvasHeight * previewScale).roundToInt()
        val scaledPreviewWidth = (layout.canvasWidth * previewScale).roundToInt()
        assertTrue(scaledPreviewHeight <= NotebookReportLayout.MAX_PREVIEW_TEXTURE_DIM)
        assertTrue(scaledPreviewWidth in 1..NotebookReportLayout.CANVAS_WIDTH)

        val exportScale = NotebookReportLayout.computeScaleFactor(
            layout.canvasWidth,
            layout.canvasHeight,
            NotebookReportLayout.MAX_EXPORT_TEXTURE_DIM,
        )
        val scaledExportHeight = (layout.canvasHeight * exportScale).roundToInt()
        assertTrue(scaledExportHeight <= NotebookReportLayout.MAX_EXPORT_TEXTURE_DIM)

        // Normal sheet within limit keeps 1:1 scale
        assertEquals(
            1f,
            NotebookReportLayout.computeScaleFactor(1080, 1800, NotebookReportLayout.MAX_PREVIEW_TEXTURE_DIM),
            0.0001f,
        )
    }
}
