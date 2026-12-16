package com.dhextras.app.feature.entries.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhextras.app.R
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkDatePolicy
import com.dhextras.app.core.domain.WorkerSummary
import com.dhextras.app.core.ui.components.DhIcons
import com.dhextras.app.core.ui.components.ErrorAlertBox
import com.dhextras.app.core.ui.components.PrimaryActionButton
import com.dhextras.app.core.ui.theme.AppWorld
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhExtrasTheme
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidedEntryEditorSheet(
    state: GuidedEditorState,
    today: LocalDate,
    actorRole: UserRole,
    availableWorkers: List<WorkerSummary> = emptyList(),
    externalErrorMessage: String? = null,
    onClose: () -> Unit,
    onToggleDateDrawer: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onSelectWorker: (WorkerSummary) -> Unit = {},
    onSelectEntryType: (EntryType) -> Unit = {},
    onSelectLetter: (Char) -> Unit,
    onClearLetter: () -> Unit,
    onAppendDigit: (Char) -> Unit,
    onEraseDigit: () -> Unit,
    onCommitLot: () -> Unit,
    onRemoveLot: (LotCode) -> Unit,
    onSave: () -> Unit,
) {
    val world = if (state.entryType == EntryType.HOURS) AppWorld.HOURS else AppWorld.DAYS
    var showDatePicker by remember { mutableStateOf(false) }

    BackHandler(enabled = !showDatePicker) {
        if (state.isSaving) return@BackHandler
        when (GuidedEditorReducer.resolveBackAction(state)) {
            EditorBackAction.CLOSE_DATE_DRAWER -> onToggleDateDrawer()
            EditorBackAction.CLEAR_DRAFT_LETTER -> onClearLetter()
            EditorBackAction.CLOSE_EDITOR -> onClose()
        }
    }

    DhExtrasTheme(world = world) {
        val palette = LocalWorldPalette.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.ground)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Fixed top header: back button + section title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DhColors.SurfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceLow)
                        .border(2.dp, palette.outline, RoundedCornerShape(12.dp))
                        .clickable(onClick = onClose)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = DhIcons.ArrowBack,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.action_back),
                        style = DhTextStyles.LabelLarge,
                        color = palette.ink,
                    )
                }

                Text(
                    text = stringResource(
                        if (state.entryType == EntryType.HOURS) R.string.title_hours else R.string.title_days,
                    ),
                    style = DhTextStyles.TitleLarge,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(thickness = 1.5.dp, color = palette.outlineSubtle)

            // Optional Superadmin deep-slate ownership banner
            if (actorRole == UserRole.SUPERADMIN) {
                AdminEditorBanner(
                    state = state,
                    workers = availableWorkers,
                    onSelectWorker = onSelectWorker,
                    onSelectEntryType = onSelectEntryType,
                )
            }

            // Pinned fixed-height 50dp single-line live preview (ZERO vertical shift!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DhColors.SurfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                val previewShape = RoundedCornerShape(12.dp)
                val dateText = LotCode.formatDateDisplay(state.workDate)
                val previewText = if (state.selectedLots.isEmpty()) {
                    stringResource(R.string.editor_preview_placeholder, dateText)
                } else {
                    LotCode.formatEntryLiteral(state.workDate, state.selectedLots)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(previewShape)
                        .background(palette.accentContainer)
                        .border(2.dp, palette.accent, previewShape)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = previewText,
                        style = DhTextStyles.LedgerPreview,
                        color = palette.onAccentContainer,
                        maxLines = 1,
                        softWrap = false,
                    )
                    val draftCode = state.draftPreviewCode
                    if (draftCode != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(DhColors.SurfaceContainer)
                                .border(1.5.dp, palette.accent, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.editor_preview_draft, draftCode),
                                style = DhTextStyles.LabelCompact.copy(fontFeatureSettings = "tnum"),
                                color = palette.onAccentContainer,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.5.dp, color = palette.outlineSubtle)

            // Compact scrollable body with zero-shift keypad geometry
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Single-line 48dp Date Row with inline editing tag
                SingleDateRow(
                    workDate = state.workDate,
                    today = today,
                    isEditingExisting = state.isEditingExistingDate,
                    isDrawerOpen = state.isDateDrawerOpen,
                    onClick = onToggleDateDrawer,
                )

                if (state.isDateDrawerOpen) {
                    val yesterday = today.minusDays(1)
                    val yesterdayAllowed = WorkDatePolicy.canMutateDate(yesterday, actorRole, today)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DhColors.SurfaceContainer)
                            .border(2.dp, palette.accent, RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DateQuickChoice(
                            label = stringResource(R.string.editor_date_today),
                            selected = state.workDate == today,
                            onClick = { onSelectDate(today) },
                            modifier = Modifier.weight(1f),
                        )
                        if (yesterdayAllowed) {
                            DateQuickChoice(
                                label = stringResource(R.string.editor_date_yesterday),
                                selected = state.workDate == yesterday,
                                onClick = { onSelectDate(yesterday) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        DateQuickChoice(
                            label = stringResource(R.string.editor_date_other),
                            selected = state.workDate != today && state.workDate != yesterday,
                            onClick = { showDatePicker = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Single-row horizontal scrollable lot strip (never wraps to push keypad down!)
                if (state.selectedLots.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(state.selectedLots, key = { it.value }) { lot ->
                            SelectedLotChip(
                                lot = lot,
                                onRemove = { onRemoveLot(lot) },
                            )
                        }
                    }
                }

                // Direct lot builder section
                Text(
                    text = stringResource(R.string.editor_add_lot_heading),
                    style = DhTextStyles.TitleMedium,
                    color = palette.ink,
                )

                if (state.draftLetter == null) {
                    LetterGrid(onSelectLetter = onSelectLetter)
                } else {
                    NumericLotBuilder(
                        draftLetter = state.draftLetter,
                        draftDigits = state.draftDigits,
                        readyLot = state.readyDraftLot,
                        onClearLetter = onClearLetter,
                        onAppendDigit = onAppendDigit,
                        onEraseDigit = onEraseDigit,
                        onCommitLot = onCommitLot,
                    )
                }

                // Validation messages strictly BELOW keypad so 0px shift happens
                val builderErrorText = state.lotError?.let { resolveLotBuilderError(it) }
                if (builderErrorText != null) {
                    ErrorAlertBox(message = builderErrorText)
                }
                if (externalErrorMessage != null) {
                    ErrorAlertBox(message = externalErrorMessage)
                }
            }

            // Fixed 64dp Save footer
            HorizontalDivider(thickness = 1.5.dp, color = palette.outlineSubtle)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DhColors.SurfaceContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                PrimaryActionButton(
                    text = stringResource(
                        if (state.isSaving) R.string.editor_saving else R.string.editor_save,
                    ),
                    icon = DhIcons.Check,
                    onClick = onSave,
                    enabled = state.canSave,
                    height = 60.dp,
                )
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = state.workDate
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val selectableDates = remember(today, actorRole) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val candidate = Instant.ofEpochMilli(utcTimeMillis)
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()
                    return WorkDatePolicy.canMutateDate(candidate, actorRole, today)
                }

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = selectableDates,
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = pickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val picked = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onSelectDate(picked)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.editor_save),
                        style = DhTextStyles.LabelLarge,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = DhTextStyles.LabelLarge,
                    )
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun AdminEditorBanner(
    state: GuidedEditorState,
    workers: List<WorkerSummary>,
    onSelectWorker: (WorkerSummary) -> Unit,
    onSelectEntryType: (EntryType) -> Unit,
) {
    var workerDropdownOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DhColors.AdminHeader)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.allowWorkerSelection) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DhColors.SurfaceContainer)
                        .border(2.dp, DhColors.AdminOutlineSubtle, RoundedCornerShape(8.dp))
                        .clickable { workerDropdownOpen = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = state.targetWorkerName
                            ?: stringResource(R.string.admin_editor_select_worker),
                        style = DhTextStyles.LabelLarge,
                        color = DhColors.AdminInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = DhIcons.ChevronRight,
                        contentDescription = null,
                        tint = DhColors.AdminInk,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded = workerDropdownOpen,
                    onDismissRequest = { workerDropdownOpen = false },
                ) {
                    workers.forEach { worker ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${worker.fullName} (${worker.username})",
                                    style = DhTextStyles.Body,
                                    color = DhColors.AdminInk,
                                )
                            },
                            onClick = {
                                workerDropdownOpen = false
                                onSelectWorker(worker)
                            },
                        )
                    }
                }
            }
        } else if (state.targetWorkerName != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = DhIcons.User,
                    contentDescription = null,
                    tint = DhColors.AdminOnHeader,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.admin_editor_banner_worker, state.targetWorkerName),
                    style = DhTextStyles.LabelLarge,
                    color = DhColors.AdminOnHeader,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (state.allowTypeSelection) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdminTypeToggleChip(
                    label = stringResource(R.string.admin_chip_hours),
                    selected = state.entryType == EntryType.HOURS,
                    selectedColor = DhColors.Primary,
                    onClick = { onSelectEntryType(EntryType.HOURS) },
                    modifier = Modifier.weight(1f),
                )
                AdminTypeToggleChip(
                    label = stringResource(R.string.admin_chip_days),
                    selected = state.entryType == EntryType.DAYS,
                    selectedColor = DhColors.Secondary,
                    onClick = { onSelectEntryType(EntryType.DAYS) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AdminTypeToggleChip(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (selected) selectedColor else DhColors.SurfaceContainer)
            .border(2.dp, if (selected) DhColors.AdminOnHeader else DhColors.AdminOutlineSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = DhIcons.Check,
                contentDescription = null,
                tint = DhColors.OnPrimary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = DhTextStyles.LabelMedium,
            color = if (selected) DhColors.OnPrimary else DhColors.AdminInk,
            maxLines = 1,
        )
    }
}

@Composable
private fun SingleDateRow(
    workDate: LocalDate,
    today: LocalDate,
    isEditingExisting: Boolean,
    isDrawerOpen: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val dateLabel = when (workDate) {
        today -> stringResource(R.string.editor_date_today)
        today.minusDays(1) -> stringResource(R.string.editor_date_yesterday)
        else -> LotCode.formatDateDisplay(workDate)
    }
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(DhColors.SurfaceContainer)
            .border(2.dp, palette.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = DhIcons.Calendar,
            contentDescription = null,
            tint = palette.ink,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = dateLabel,
            style = DhTextStyles.LabelLarge.copy(fontFeatureSettings = "tnum"),
            color = palette.ink,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.weight(1f),
        )
        if (isEditingExisting) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(DhColors.WarningBg)
                    .border(1.5.dp, DhColors.WarningBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = stringResource(R.string.editor_date_editing_tag),
                    style = DhTextStyles.TagSmall,
                    color = DhColors.WarningInk,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(palette.accentContainer)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(
                    if (isDrawerOpen) R.string.editor_date_close else R.string.editor_date_change,
                ),
                style = DhTextStyles.LabelCompact,
                color = palette.onAccentContainer,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DateQuickChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (selected) palette.accent else DhColors.SurfaceContainer)
            .border(2.dp, if (selected) palette.accent else palette.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = DhTextStyles.LabelMedium,
            color = if (selected) palette.onAccent else palette.ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun SelectedLotChip(
    lot: LotCode,
    onRemove: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val chipShape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(chipShape)
            .background(palette.accent)
            .padding(start = 12.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = lot.value,
            style = DhTextStyles.LedgerPreview,
            color = palette.onAccent,
            maxLines = 1,
        )
        Row(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 42.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(1.5.dp, palette.onAccent, RoundedCornerShape(8.dp))
                .clickable(onClick = onRemove)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = DhIcons.Cross,
                contentDescription = null,
                tint = palette.onAccent,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.editor_remove_lot),
                style = DhTextStyles.LabelCompact,
                color = palette.onAccent,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LetterGrid(
    onSelectLetter: (Char) -> Unit,
) {
    val palette = LocalWorldPalette.current
    val rows = remember { LotCode.ALLOWED_LETTERS.chunked(5) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowLetters ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowLetters.forEach { letter ->
                    val shape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(shape)
                            .background(DhColors.SurfaceContainer)
                            .border(2.dp, palette.outline, shape)
                            .clickable { onSelectLetter(letter) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter.toString(),
                            style = DhTextStyles.TitleLarge,
                            color = palette.ink,
                        )
                    }
                }
                val remainder = 5 - rowLetters.size
                repeat(remainder) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun NumericLotBuilder(
    draftLetter: Char,
    draftDigits: String,
    readyLot: LotCode?,
    onClearLetter: () -> Unit,
    onAppendDigit: (Char) -> Unit,
    onEraseDigit: () -> Unit,
    onCommitLot: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Character slots [B][1][2] + change-letter reset button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.accent, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LotSlotBox(text = draftLetter.toString(), filled = true)
                LotSlotBox(
                    text = draftDigits.getOrNull(0)?.toString() ?: "_",
                    filled = draftDigits.isNotEmpty(),
                )
                LotSlotBox(
                    text = draftDigits.getOrNull(1)?.toString() ?: "_",
                    filled = draftDigits.length >= 2,
                    optionalDimmed = draftDigits.length == 1,
                )
            }

            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceLow)
                    .border(2.dp, palette.outline, RoundedCornerShape(10.dp))
                    .clickable(onClick = onClearLetter)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = DhIcons.Refresh,
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.editor_change_letter),
                    style = DhTextStyles.LabelMedium,
                    color = palette.ink,
                )
            }
        }

        // Compact 3x4 numeric keypad (48dp height per key)
        val numberRows = listOf(
            listOf('1', '2', '3'),
            listOf('4', '5', '6'),
            listOf('7', '8', '9'),
        )
        numberRows.forEach { digits ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                digits.forEach { digit ->
                    KeypadDigitButton(
                        digit = digit,
                        enabled = draftDigits.length < 2,
                        onClick = { onAppendDigit(digit) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Bottom keypad row: wide 2-col Erase + 1-col 0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val shape = RoundedCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .weight(2f)
                    .height(48.dp)
                    .clip(shape)
                    .background(palette.surfaceLow)
                    .border(2.dp, palette.outline, shape)
                    .clickable(onClick = onEraseDigit),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = DhIcons.Backspace,
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.editor_keypad_erase),
                    style = DhTextStyles.LabelLarge,
                    color = palette.ink,
                )
            }

            KeypadDigitButton(
                digit = '0',
                enabled = draftDigits.isNotEmpty() && draftDigits.length < 2,
                onClick = { onAppendDigit('0') },
                modifier = Modifier.weight(1f),
            )
        }

        // Full-width 50dp add-lot tonal action button
        val addEnabled = readyLot != null
        val addShape = RoundedCornerShape(12.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(addShape)
                .background(
                    if (addEnabled) palette.accentContainer else palette.surfaceLow,
                )
                .border(
                    2.dp,
                    if (addEnabled) palette.accent else palette.outlineSubtle,
                    addShape,
                )
                .clickable(enabled = addEnabled, onClick = onCommitLot)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = DhIcons.Plus,
                contentDescription = null,
                tint = if (addEnabled) palette.onAccentContainer else palette.inkVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (readyLot != null) {
                    stringResource(R.string.editor_add_lot_code, readyLot.value)
                } else {
                    stringResource(R.string.editor_add_lot_empty)
                },
                style = DhTextStyles.LabelLarge.copy(fontFeatureSettings = "tnum"),
                color = if (addEnabled) palette.onAccentContainer else palette.inkVariant.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun LotSlotBox(
    text: String,
    filled: Boolean,
    optionalDimmed: Boolean = false,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .size(width = 42.dp, height = 44.dp)
            .clip(shape)
            .background(if (filled) palette.accentContainer else palette.surfaceLow)
            .border(
                2.dp,
                when {
                    filled -> palette.accent
                    optionalDimmed -> palette.outlineSubtle
                    else -> palette.outline
                },
                shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = DhTextStyles.NumpadKey,
            color = when {
                filled -> palette.onAccentContainer
                optionalDimmed -> palette.inkVariant.copy(alpha = 0.55f)
                else -> palette.inkVariant
            },
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun KeypadDigitButton(
    digit: Char,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (enabled) DhColors.SurfaceContainer else palette.surfaceLow)
            .border(
                2.dp,
                if (enabled) palette.outline else palette.outlineSubtle,
                shape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digit.toString(),
            style = DhTextStyles.NumpadKey,
            color = if (enabled) palette.ink else palette.inkVariant.copy(alpha = 0.42f),
        )
    }
}

@Composable
private fun resolveLotBuilderError(error: LotBuilderError): String = when (error) {
    LotBuilderError.ZeroNumberNotAllowed -> stringResource(R.string.editor_lot_error_zero)
    is LotBuilderError.DuplicateLot -> stringResource(R.string.editor_lot_error_duplicate, error.code)
    LotBuilderError.IncompleteLot -> stringResource(R.string.editor_lot_error_incomplete)
    LotBuilderError.MaxLotsReached -> stringResource(R.string.editor_lot_error_max)
    LotBuilderError.EmptyLotsOnSave -> stringResource(R.string.editor_error_no_lots)
    LotBuilderError.DateNotAllowed -> stringResource(R.string.error_past_month_locked)
}
