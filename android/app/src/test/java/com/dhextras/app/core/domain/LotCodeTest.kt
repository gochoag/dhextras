package com.dhextras.app.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LotCodeTest {

    @Test
    fun allowedLettersContainsExactly26AsciiLettersWithoutNTilde() {
        assertEquals(26, LotCode.ALLOWED_LETTERS.size)
        assertEquals('A', LotCode.ALLOWED_LETTERS.first())
        assertEquals('Z', LotCode.ALLOWED_LETTERS.last())
        assertFalse(LotCode.ALLOWED_LETTERS.contains('\u00D1'))
        assertFalse(LotCode.ALLOWED_LETTERS.contains('\u00F1'))
    }

    @Test
    fun parseNormalizesValidNaturalCodesFrom1To99WithoutLeadingZeros() {
        val validInputs = listOf(
            "A1" to "A1",
            "a4" to "A4",
            " A5 " to "A5",
            "a7" to "A7",
            "d12" to "D12",
            " b10 " to "B10",
            "Z99" to "Z99",
        )
        for ((raw, expected) in validInputs) {
            val result = LotCode.parse(raw)
            assertTrue("Expected success for $raw", result is AppResult.Success)
            assertEquals(expected, (result as AppResult.Success).value.value)
        }
    }

    @Test
    fun parseRejectsZeroLeadingZerosNTildeAndMalformedCodes() {
        val invalidInputs = listOf(
            "",
            "   ",
            "A0",
            "A00",
            "A01",
            "A05",
            "Z09",
            "Z00",
            "\u00D15",
            "\u00F112",
            "A100",
            "12A",
            "AB1",
            "A-1",
            "A 1",
            "\u00C11",
        )
        for (raw in invalidInputs) {
            val result = LotCode.parse(raw)
            assertEquals("Expected InvalidLotCode for '$raw'", AppResult.Failure(AppError.InvalidLotCode), result)
            assertFalse(LotCode.isValid(raw))
        }
    }

    @Test
    fun parseListPreservesOrderForUniqueCodesAndRejectsDuplicatesCaseInsensitively() {
        val uniqueResult = LotCode.parseList(listOf("D12", "a2", "B4"))
        assertTrue(uniqueResult is AppResult.Success)
        val codes = (uniqueResult as AppResult.Success).value.map { it.value }
        assertEquals(listOf("D12", "A2", "B4"), codes)

        // Case-insensitive duplicates must be rejected (matching backend & DB constraints)
        assertEquals(
            AppResult.Failure(AppError.InvalidLotCode),
            LotCode.parseList(listOf("D12", "a2", "d12")),
        )
        assertEquals(
            AppResult.Failure(AppError.InvalidLotCode),
            LotCode.parseList(listOf("A5", " A5 ")),
        )
    }

    @Test
    fun parseListRejectsEmptyListAndOverThirtyLots() {
        assertEquals(AppResult.Failure(AppError.EmptyLots), LotCode.parseList(emptyList()))

        val thirtyLots = (1..30).map { index -> "A$index" }
        val okResult = LotCode.parseList(thirtyLots)
        assertTrue(okResult is AppResult.Success)
        assertEquals(30, (okResult as AppResult.Success).value.size)

        val thirtyOneLots = thirtyLots + "B1"
        assertEquals(AppResult.Failure(AppError.TooManyLots), LotCode.parseList(thirtyOneLots))

        // 31 items with a duplicate still fails fast with TooManyLots
        val thirtyOneWithDup = thirtyLots + "A1"
        assertEquals(AppResult.Failure(AppError.TooManyLots), LotCode.parseList(thirtyOneWithDup))
    }

    @Test
    fun formatEntryLiteralJoinsLotsWithYAndHandlesSingleLot() {
        val multiLots = (LotCode.parseList(listOf("A1", "B5", "C15")) as AppResult.Success).value
        assertEquals("14/12/2026 LOTE A1 y B5 y C15", LotCode.formatEntryLiteral(LocalDate.of(2026, 12, 14), multiLots))

        val singleLot = (LotCode.parseList(listOf("A4")) as AppResult.Success).value
        assertEquals("14/12/2026 LOTE A4", LotCode.formatEntryLiteral(LocalDate.of(2026, 12, 14), singleLot))
    }
}
