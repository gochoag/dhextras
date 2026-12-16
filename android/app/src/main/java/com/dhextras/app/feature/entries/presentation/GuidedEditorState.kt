package com.dhextras.app.feature.entries.presentation

import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import java.time.LocalDate

sealed interface LotBuilderError {
    data object ZeroNumberNotAllowed : LotBuilderError
    data class DuplicateLot(val code: String) : LotBuilderError
    data object IncompleteLot : LotBuilderError
    data object MaxLotsReached : LotBuilderError
    data object EmptyLotsOnSave : LotBuilderError
    data object DateNotAllowed : LotBuilderError
}

enum class EditorBackAction {
    CLOSE_DATE_DRAWER,
    CLEAR_DRAFT_LETTER,
    CLOSE_EDITOR,
}

data class GuidedEditorState(
    val entryType: EntryType,
    val workDate: LocalDate,
    val isEditingExistingDate: Boolean = false,
    val isDateDrawerOpen: Boolean = false,
    val selectedLots: List<LotCode> = emptyList(),
    val draftLetter: Char? = null,
    val draftDigits: String = "",
    val lotError: LotBuilderError? = null,
    val isSaving: Boolean = false,
    val targetWorkerId: String? = null,
    val targetWorkerName: String? = null,
    val allowWorkerSelection: Boolean = false,
    val allowTypeSelection: Boolean = false,
) {
    val draftPreviewCode: String?
        get() {
            val letter = draftLetter ?: return null
            if (draftDigits.isEmpty()) return "${letter}_"
            return "$letter$draftDigits"
        }

    val readyDraftLot: LotCode?
        get() {
            val letter = draftLetter ?: return null
            if (draftDigits.isEmpty()) return null
            return when (val parsed = LotCode.parse("$letter$draftDigits")) {
                is AppResult.Success -> parsed.value
                is AppResult.Failure -> null
            }
        }

    val canSave: Boolean
        get() = !isSaving && (selectedLots.isNotEmpty() || readyDraftLot != null)
}

object GuidedEditorReducer {

    fun selectLetter(state: GuidedEditorState, letter: Char): GuidedEditorState {
        if (letter !in LotCode.ALLOWED_LETTERS) return state
        return state.copy(
            draftLetter = letter,
            draftDigits = "",
            lotError = null,
        )
    }

    fun clearLetter(state: GuidedEditorState): GuidedEditorState =
        state.copy(
            draftLetter = null,
            draftDigits = "",
            lotError = null,
        )

    fun appendDigit(state: GuidedEditorState, digit: Char): GuidedEditorState {
        if (state.draftLetter == null) return state
        if (digit !in '0'..'9') return state
        if (state.draftDigits.length >= 2) return state
        if (state.draftDigits.isEmpty() && digit == '0') {
            return state.copy(lotError = LotBuilderError.ZeroNumberNotAllowed)
        }
        return state.copy(
            draftDigits = state.draftDigits + digit,
            lotError = null,
        )
    }

    fun eraseDigit(state: GuidedEditorState): GuidedEditorState {
        if (state.draftDigits.isEmpty()) {
            return state.copy(draftLetter = null, lotError = null)
        }
        return state.copy(
            draftDigits = state.draftDigits.dropLast(1),
            lotError = null,
        )
    }

    fun commitDraftLot(state: GuidedEditorState): GuidedEditorState {
        val letter = state.draftLetter ?: return state.copy(lotError = LotBuilderError.IncompleteLot)
        if (state.draftDigits.isEmpty()) {
            return state.copy(lotError = LotBuilderError.IncompleteLot)
        }
        if (state.draftDigits.startsWith("0")) {
            return state.copy(lotError = LotBuilderError.ZeroNumberNotAllowed)
        }
        val parsed = when (val result = LotCode.parse("$letter${state.draftDigits}")) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> {
                return state.copy(lotError = LotBuilderError.IncompleteLot)
            }
        }
        if (state.selectedLots.contains(parsed)) {
            return state.copy(lotError = LotBuilderError.DuplicateLot(parsed.value))
        }
        if (state.selectedLots.size >= LotCode.MAX_LOTS_PER_ENTRY) {
            return state.copy(lotError = LotBuilderError.MaxLotsReached)
        }
        return state.copy(
            selectedLots = state.selectedLots + parsed,
            draftLetter = null,
            draftDigits = "",
            lotError = null,
        )
    }

    fun removeLot(state: GuidedEditorState, lot: LotCode): GuidedEditorState =
        state.copy(
            selectedLots = state.selectedLots.filterNot { it == lot },
            lotError = null,
        )

    fun resolveBackAction(state: GuidedEditorState): EditorBackAction = when {
        state.isDateDrawerOpen -> EditorBackAction.CLOSE_DATE_DRAWER
        state.draftLetter != null -> EditorBackAction.CLEAR_DRAFT_LETTER
        else -> EditorBackAction.CLOSE_EDITOR
    }

    /**
     * Resolves final lots when the user taps the Save action.
     * Auto-commits any valid 1- or 2-digit draft lot (e.g. A5 or A15) so users never lose
     * a ready code if they tap Save without tapping the add-lot action first.
     */
    fun prepareForSave(state: GuidedEditorState): Pair<GuidedEditorState, List<LotCode>?> {
        var working = state
        if (working.draftLetter != null && working.draftDigits.isNotEmpty()) {
            if (working.draftDigits.startsWith("0")) {
                return working.copy(lotError = LotBuilderError.ZeroNumberNotAllowed) to null
            }
            val ready = working.readyDraftLot
                ?: return working.copy(lotError = LotBuilderError.IncompleteLot) to null
            if (working.selectedLots.contains(ready)) {
                return working.copy(lotError = LotBuilderError.DuplicateLot(ready.value)) to null
            }
            if (working.selectedLots.size >= LotCode.MAX_LOTS_PER_ENTRY) {
                return working.copy(lotError = LotBuilderError.MaxLotsReached) to null
            }
            working = working.copy(
                selectedLots = working.selectedLots + ready,
                draftLetter = null,
                draftDigits = "",
                lotError = null,
            )
        } else if (working.draftLetter != null && working.selectedLots.isEmpty()) {
            return working.copy(lotError = LotBuilderError.IncompleteLot) to null
        }

        if (working.selectedLots.isEmpty()) {
            return working.copy(lotError = LotBuilderError.EmptyLotsOnSave) to null
        }
        return working.copy(lotError = null) to working.selectedLots
    }
}
