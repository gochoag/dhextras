package com.dhextras.app.core.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@JvmInline
value class LotCode private constructor(val value: String) {

    override fun toString(): String = value

    companion object {
        const val MAX_LOTS_PER_ENTRY: Int = 30
        const val DISPLAY_SEPARATOR: String = " y "

        val ALLOWED_LETTERS: List<Char> = ('A'..'Z').toList()

        private val LOT_REGEX = Regex("^[A-Z][1-9][0-9]?$")
        private val DISPLAY_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)

        fun isValid(raw: String): Boolean = LOT_REGEX.matches(raw.trim().uppercase(Locale.ROOT))

        fun parse(raw: String): AppResult<LotCode> {
            val normalized = raw.trim().uppercase(Locale.ROOT)
            if (!LOT_REGEX.matches(normalized)) {
                return AppResult.Failure(AppError.InvalidLotCode)
            }
            return AppResult.Success(LotCode(normalized))
        }

        fun parseList(rawLots: List<String>): AppResult<List<LotCode>> {
            if (rawLots.isEmpty()) {
                return AppResult.Failure(AppError.EmptyLots)
            }
            if (rawLots.size > MAX_LOTS_PER_ENTRY) {
                return AppResult.Failure(AppError.TooManyLots)
            }
            val seen = HashSet<LotCode>(rawLots.size)
            val ordered = ArrayList<LotCode>(rawLots.size)
            for (raw in rawLots) {
                val parsed = when (val result = parse(raw)) {
                    is AppResult.Success -> result.value
                    is AppResult.Failure -> return result
                }
                if (!seen.add(parsed)) {
                    return AppResult.Failure(AppError.InvalidLotCode)
                }
                ordered.add(parsed)
            }
            return AppResult.Success(ordered)
        }

        fun formatDateDisplay(workDate: LocalDate): String =
            workDate.format(DISPLAY_DATE_FORMATTER)

        fun formatLotsJoined(lots: List<LotCode>): String =
            lots.joinToString(separator = DISPLAY_SEPARATOR) { it.value }

        fun formatEntryLiteral(workDate: LocalDate, lots: List<LotCode>): String {
            val dateText = formatDateDisplay(workDate)
            val lotsJoined = formatLotsJoined(lots)
            return "$dateText LOTE $lotsJoined"
        }
    }
}
