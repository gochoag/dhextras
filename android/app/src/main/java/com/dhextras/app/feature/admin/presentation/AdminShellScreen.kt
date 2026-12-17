package com.dhextras.app.feature.admin.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhextras.app.BuildConfig
import com.dhextras.app.R
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkDatePolicy
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.core.domain.WorkerSummary
import com.dhextras.app.core.ui.components.CalmStatusBadge
import com.dhextras.app.core.ui.components.DangerOutlinedButton
import com.dhextras.app.core.ui.components.DhIcons
import com.dhextras.app.core.ui.components.LabeledTextField
import com.dhextras.app.core.ui.components.MonthNavigatorBar
import com.dhextras.app.core.ui.components.OutlinedActionButton
import com.dhextras.app.core.ui.components.PrimaryActionButton
import com.dhextras.app.core.ui.components.SeniorConfirmDialog
import com.dhextras.app.core.ui.components.UndoSnackbarBanner
import com.dhextras.app.core.ui.components.formatSpanishWeekdayDate
import com.dhextras.app.core.ui.components.toSpanishMessageRes
import com.dhextras.app.core.ui.theme.AppWorld
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhExtrasTheme
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette
import com.dhextras.app.feature.entries.presentation.BottomNavTabItem
import com.dhextras.app.feature.entries.presentation.GuidedEntryEditorSheet
import java.time.LocalDate

@Composable
fun AdminShellScreen(
    viewModel: AdminViewModel,
    isCheckingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = viewModel.today()

    if (state.editorState != null) {
        GuidedEntryEditorSheet(
            state = state.editorState!!,
            today = today,
            actorRole = UserRole.SUPERADMIN,
            availableWorkers = state.workers,
            externalErrorMessage = state.editorExternalError?.let {
                stringResource(it.toSpanishMessageRes())
            },
            onClose = viewModel::closeEditor,
            onToggleDateDrawer = viewModel::toggleEditorDateDrawer,
            onSelectDate = viewModel::onEditorSelectDate,
            onSelectWorker = viewModel::onEditorSelectWorker,
            onSelectEntryType = viewModel::onEditorSelectEntryType,
            onSelectLetter = viewModel::onEditorSelectLetter,
            onClearLetter = viewModel::onEditorClearLetter,
            onAppendDigit = viewModel::onEditorAppendDigit,
            onEraseDigit = viewModel::onEditorEraseDigit,
            onCommitLot = viewModel::onEditorCommitLot,
            onRemoveLot = viewModel::onEditorRemoveLot,
            onSave = viewModel::saveEditorEntry,
        )
        return
    }

    DhExtrasTheme(world = AppWorld.ADMIN) {
        BackHandler(enabled = state.canNavigateBack) {
            viewModel.navigateBack()
        }
        val palette = LocalWorldPalette.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.ground)
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AdminTopAppBar(
                    state = state,
                    onClearWorkerFilter = { viewModel.selectWorkerFilter(null) },
                    onRefreshClick = viewModel::loadAll,
                )

                Box(modifier = Modifier.weight(1f)) {
                    when (state.activeTab) {
                        AdminTab.ENTRIES -> AdminEntriesContent(
                            state = state,
                            today = today,
                            onSelectWorker = viewModel::selectWorkerFilter,
                            onLotQueryChange = viewModel::onLotQueryChange,
                            onPreviousMonth = viewModel::previousMonth,
                            onNextMonth = viewModel::nextMonth,
                            onSelectType = viewModel::selectEntryTypeFilter,
                            onAddEntry = viewModel::openAddEntryEditor,
                            onEditEntry = viewModel::openEditEntryEditor,
                            onDeleteEntry = viewModel::requestDeleteEntry,
                        )
                        AdminTab.WORKERS -> AdminWorkersContent(
                            state = state,
                            onSearchChange = viewModel::onWorkerSearchChange,
                            onCreateWorker = viewModel::openCreateWorkerDialog,
                            onViewEntries = viewModel::viewWorkerEntries,
                            onResetPassword = viewModel::openResetPasswordDialog,
                        )
                        AdminTab.ACCOUNT -> AdminAccountContent(
                            state = state,
                            isCheckingUpdate = isCheckingUpdate,
                            onRefreshAll = viewModel::loadAll,
                            onCheckUpdate = onCheckUpdate,
                            onRequestLogout = viewModel::requestLogout,
                        )
                    }
                }

                AdminBottomBar(
                    activeTab = state.activeTab,
                    onSelectTab = viewModel::selectTab,
                )
            }

            val snackbar = state.snackbar
            if (snackbar != null) {
                UndoSnackbarBanner(
                    message = resolveAdminSnackbar(snackbar.message),
                    canUndo = snackbar.deletedEntryForUndo != null,
                    onUndo = viewModel::undoDeleteEntry,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 78.dp),
                )
            }
        }

        val pendingDelete = state.pendingDeleteEntry
        if (pendingDelete != null) {
            SeniorConfirmDialog(
                title = stringResource(R.string.delete_dialog_title),
                body = stringResource(R.string.delete_dialog_body, pendingDelete.literalFormat),
                confirmText = stringResource(R.string.action_confirm_delete),
                confirmIcon = DhIcons.Trash,
                isDestructive = true,
                onConfirm = viewModel::confirmDeleteEntry,
                onDismiss = viewModel::dismissDeleteDialog,
            )
        }

        val createDialog = state.createWorkerDialog
        if (createDialog != null) {
            CreateWorkerDialog(
                state = createDialog,
                onFullNameChange = viewModel::onCreateWorkerFullNameChange,
                onUsernameChange = viewModel::onCreateWorkerUsernameChange,
                onPasswordChange = viewModel::onCreateWorkerPasswordChange,
                onSubmit = viewModel::submitCreateWorker,
                onDismiss = viewModel::dismissCreateWorkerDialog,
            )
        }

        val resetDialog = state.resetPasswordDialog
        if (resetDialog != null) {
            ResetPasswordDialog(
                state = resetDialog,
                onPasswordChange = viewModel::onResetPasswordChange,
                onSubmit = viewModel::submitResetPassword,
                onDismiss = viewModel::dismissResetPasswordDialog,
            )
        }

        if (state.showLogoutDialog) {
            SeniorConfirmDialog(
                title = stringResource(R.string.logout_dialog_title),
                body = stringResource(R.string.logout_dialog_body),
                confirmText = stringResource(R.string.logout_dialog_confirm),
                confirmIcon = DhIcons.LogOut,
                isDestructive = true,
                onConfirm = viewModel::confirmLogout,
                onDismiss = viewModel::dismissLogoutDialog,
            )
        }
    }
}

@Composable
private fun AdminTopAppBar(
    state: AdminUiState,
    onClearWorkerFilter: () -> Unit,
    onRefreshClick: () -> Unit,
) {
    val titleRes = when (state.activeTab) {
        AdminTab.ENTRIES -> R.string.admin_title_entries
        AdminTab.WORKERS -> R.string.admin_title_workers
        AdminTab.ACCOUNT -> R.string.admin_title_account
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DhColors.AdminHeader)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = DhIcons.Shield,
                    contentDescription = null,
                    tint = DhColors.AdminOnHeader,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(titleRes),
                    style = DhTextStyles.HeadlineAdmin,
                    color = DhColors.AdminOnHeader,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            CalmStatusBadge(
                status = state.syncBadgeStatus,
                compact = true,
                onClick = onRefreshClick,
            )
        }

        // Conditional pinned worker ownership strip
        val focusedWorker = state.selectedWorker
        if (state.activeTab == AdminTab.ENTRIES && focusedWorker != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DhColors.AdminContainer)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = DhIcons.User,
                        contentDescription = null,
                        tint = DhColors.AdminOnContainer,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.admin_viewing_worker, focusedWorker.fullName),
                        style = DhTextStyles.LabelMedium,
                        color = DhColors.AdminOnContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(DhColors.SurfaceContainer)
                        .border(2.dp, DhColors.AdminPrimary, RoundedCornerShape(8.dp))
                        .clickable(onClick = onClearWorkerFilter)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.admin_view_all),
                        style = DhTextStyles.LabelCompact,
                        color = DhColors.AdminOnContainer,
                    )
                }
            }
            HorizontalDivider(thickness = 1.5.dp, color = DhColors.AdminOutlineSubtle)
        }
    }
}

@Composable
private fun AdminEntriesContent(
    state: AdminUiState,
    today: LocalDate,
    onSelectWorker: (String?) -> Unit,
    onLotQueryChange: (String) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectType: (EntryType?) -> Unit,
    onAddEntry: () -> Unit,
    onEditEntry: (WorkEntry) -> Unit,
    onDeleteEntry: (WorkEntry) -> Unit,
) {
    val palette = LocalWorldPalette.current
    var workerMenuOpen by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 12.dp,
            bottom = 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Multi-filter card
        item(key = "admin_filters") {
            val shape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(DhColors.SurfaceContainer)
                    .border(2.dp, palette.outlineSubtle, shape)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Worker dropdown filter
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.admin_filter_worker_label),
                        style = DhTextStyles.LabelCompact,
                        color = palette.inkVariant,
                    )
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(DhColors.SurfaceContainer)
                                .border(2.dp, palette.outline, RoundedCornerShape(12.dp))
                                .clickable { workerMenuOpen = true }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val selectedText = state.selectedWorker?.let {
                                "${it.fullName} (${it.username})"
                            } ?: stringResource(R.string.admin_filter_all_workers)
                            Text(
                                text = selectedText,
                                style = DhTextStyles.Body,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = DhIcons.ChevronRight,
                                contentDescription = null,
                                tint = palette.inkVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = workerMenuOpen,
                            onDismissRequest = { workerMenuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.admin_filter_all_workers),
                                        style = DhTextStyles.Body,
                                        color = DhColors.AdminInk,
                                    )
                                },
                                onClick = {
                                    workerMenuOpen = false
                                    onSelectWorker(null)
                                },
                            )
                            state.workers.forEach { worker ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${worker.fullName} (${worker.username})",
                                            style = DhTextStyles.Body,
                                            color = DhColors.AdminInk,
                                        )
                                    },
                                    onClick = {
                                        workerMenuOpen = false
                                        onSelectWorker(worker.id)
                                    },
                                )
                            }
                        }
                    }
                }

                // Lot search input
                LabeledTextField(
                    label = stringResource(R.string.admin_filter_lot_label),
                    value = state.lotQuery,
                    onValueChange = onLotQueryChange,
                    placeholder = stringResource(R.string.admin_filter_lot_placeholder),
                    compact = true,
                    leadingIcon = DhIcons.Search,
                )

                // Month navigator (next button hidden on current month)
                MonthNavigatorBar(
                    yearMonth = state.selectedMonth,
                    canGoNext = WorkDatePolicy.canNavigateNextMonth(state.selectedMonth, today),
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                )

                // 3-column FilterChip row: All / Hours / Days
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AdminFilterChip(
                        label = stringResource(R.string.admin_chip_all),
                        selected = state.selectedEntryType == null,
                        selectedBg = DhColors.AdminPrimary,
                        onClick = { onSelectType(null) },
                        modifier = Modifier.weight(1f),
                    )
                    AdminFilterChip(
                        label = stringResource(R.string.admin_chip_hours),
                        selected = state.selectedEntryType == EntryType.HOURS,
                        selectedBg = DhColors.Primary,
                        onClick = { onSelectType(EntryType.HOURS) },
                        modifier = Modifier.weight(1f),
                    )
                    AdminFilterChip(
                        label = stringResource(R.string.admin_chip_days),
                        selected = state.selectedEntryType == EntryType.DAYS,
                        selectedBg = DhColors.Secondary,
                        onClick = { onSelectType(EntryType.DAYS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Result count + add-entry primary CTA
        item(key = "admin_actions_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (state.entries.size == 1) {
                        stringResource(R.string.admin_results_one, state.entries.size)
                    } else {
                        stringResource(R.string.admin_results_many, state.entries.size)
                    },
                    style = DhTextStyles.TitleMedium.copy(fontFeatureSettings = "tnum"),
                    color = palette.ink,
                )
                PrimaryActionButton(
                    text = stringResource(R.string.admin_add_entry),
                    icon = DhIcons.Plus,
                    onClick = onAddEntry,
                    enabled = state.workers.isNotEmpty(),
                    height = 60.dp,
                )
                if (state.workers.isEmpty() && !state.isLoadingWorkers) {
                    Text(
                        text = stringResource(R.string.admin_no_workers_yet),
                        style = DhTextStyles.Body,
                        color = palette.inkVariant,
                    )
                }
            }
        }

        if (state.entries.isEmpty()) {
            item(key = "admin_empty_entries") {
                val shape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(DhColors.SurfaceContainer)
                        .border(2.dp, palette.outlineSubtle, shape)
                        .padding(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.admin_empty_entries),
                        style = DhTextStyles.Body,
                        color = palette.inkVariant,
                    )
                }
            }
        } else {
            items(state.entries, key = { it.remoteId ?: it.localId }) { entry ->
                AdminEntryCard(
                    entry = entry,
                    onEdit = { onEditEntry(entry) },
                    onDelete = { onDeleteEntry(entry) },
                )
            }
        }
    }
}

@Composable
private fun AdminFilterChip(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (selected) selectedBg else DhColors.SurfaceContainer)
            .border(2.dp, if (selected) selectedBg else palette.outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = DhIcons.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = DhTextStyles.LabelMedium,
            color = if (selected) Color.White else palette.ink,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun AdminEntryCard(
    entry: WorkEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(16.dp)
    val isHours = entry.entryType == EntryType.HOURS
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DhColors.SurfaceContainer)
            .border(2.dp, palette.outlineSubtle, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Explicit worker owner badge + section tag so admin NEVER confuses owners
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DhColors.AdminContainer)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = DhIcons.User,
                    contentDescription = null,
                    tint = DhColors.AdminOnContainer,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = entry.workerFullName,
                    style = DhTextStyles.LabelMedium,
                    color = DhColors.AdminOnContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isHours) DhColors.PrimaryContainer else DhColors.SecondaryContainer)
                    .border(
                        1.5.dp,
                        if (isHours) DhColors.Primary else DhColors.Secondary,
                        RoundedCornerShape(8.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(if (isHours) R.string.admin_chip_hours else R.string.admin_chip_days),
                    style = DhTextStyles.LabelCompact,
                    color = if (isHours) DhColors.OnPrimaryContainer else DhColors.OnSecondaryContainer,
                )
            }
        }

        Text(
            text = formatSpanishWeekdayDate(entry.workDate),
            style = DhTextStyles.LabelMedium.copy(fontFeatureSettings = "tnum"),
            color = palette.inkVariant,
        )

        Text(
            text = entry.literalFormat,
            style = DhTextStyles.LedgerCode,
            color = palette.ink,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedActionButton(
                text = stringResource(R.string.action_correct),
                icon = DhIcons.Edit,
                onClick = onEdit,
                modifier = Modifier.weight(1f),
            )
            DangerOutlinedButton(
                text = stringResource(R.string.action_delete),
                icon = DhIcons.Trash,
                onClick = onDelete,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AdminWorkersContent(
    state: AdminUiState,
    onSearchChange: (String) -> Unit,
    onCreateWorker: () -> Unit,
    onViewEntries: (WorkerSummary) -> Unit,
    onResetPassword: (WorkerSummary) -> Unit,
) {
    val palette = LocalWorldPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 12.dp,
            bottom = 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "create_worker_cta") {
            PrimaryActionButton(
                text = stringResource(R.string.admin_create_worker_cta),
                icon = DhIcons.Plus,
                onClick = onCreateWorker,
                height = 60.dp,
            )
        }

        item(key = "worker_search") {
            LabeledTextField(
                label = stringResource(R.string.admin_search_worker_label),
                value = state.workerSearchQuery,
                onValueChange = onSearchChange,
                placeholder = stringResource(R.string.admin_search_worker_placeholder),
                compact = true,
                leadingIcon = DhIcons.Search,
            )
        }

        val workers = state.filteredWorkers
        if (workers.isEmpty()) {
            item(key = "empty_workers") {
                val shape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(DhColors.SurfaceContainer)
                        .border(2.dp, palette.outlineSubtle, shape)
                        .padding(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.admin_empty_workers),
                        style = DhTextStyles.Body,
                        color = palette.inkVariant,
                    )
                }
            }
        } else {
            items(workers, key = { it.id }) { worker ->
                WorkerDirectoryCard(
                    worker = worker,
                    onViewEntries = { onViewEntries(worker) },
                    onResetPassword = { onResetPassword(worker) },
                )
            }
        }
    }
}

@Composable
private fun WorkerDirectoryCard(
    worker: WorkerSummary,
    onViewEntries: () -> Unit,
    onResetPassword: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DhColors.SurfaceContainer)
            .border(2.dp, palette.outlineSubtle, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = worker.fullName,
            style = DhTextStyles.TitleLarge,
            color = palette.ink,
        )
        Text(
            text = stringResource(R.string.admin_worker_username_row, worker.username),
            style = DhTextStyles.LabelMedium,
            color = palette.inkVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DhColors.PrimaryContainer)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (worker.hoursEntryCount == 1) {
                        stringResource(R.string.admin_worker_hours_count_one, worker.hoursEntryCount)
                    } else {
                        stringResource(R.string.admin_worker_hours_count, worker.hoursEntryCount)
                    },
                    style = DhTextStyles.LabelCompact.copy(fontFeatureSettings = "tnum"),
                    color = DhColors.OnPrimaryContainer,
                    maxLines = 1,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DhColors.SecondaryContainer)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (worker.daysEntryCount == 1) {
                        stringResource(R.string.admin_worker_days_count_one, worker.daysEntryCount)
                    } else {
                        stringResource(R.string.admin_worker_days_count, worker.daysEntryCount)
                    },
                    style = DhTextStyles.LabelCompact.copy(fontFeatureSettings = "tnum"),
                    color = DhColors.OnSecondaryContainer,
                    maxLines = 1,
                )
            }
        }

        OutlinedActionButton(
            text = stringResource(R.string.admin_worker_view_entries),
            icon = DhIcons.ListLedger,
            onClick = onViewEntries,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedActionButton(
            text = stringResource(R.string.admin_worker_reset_password),
            icon = DhIcons.Key,
            onClick = onResetPassword,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AdminAccountContent(
    state: AdminUiState,
    isCheckingUpdate: Boolean,
    onRefreshAll: () -> Unit,
    onCheckUpdate: () -> Unit,
    onRequestLogout: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outlineSubtle, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.account_section_title),
                style = DhTextStyles.TitleLarge,
                color = palette.ink,
            )
            Text(
                text = stringResource(R.string.account_name_row, state.adminUser.fullName),
                style = DhTextStyles.Body,
                color = palette.ink,
            )
            Text(
                text = stringResource(R.string.account_username_row, state.adminUser.username),
                style = DhTextStyles.Body,
                color = palette.inkVariant,
            )
            Text(
                text = stringResource(R.string.update_version_row, BuildConfig.VERSION_NAME),
                style = DhTextStyles.LabelMedium.copy(fontFeatureSettings = "tnum"),
                color = palette.inkVariant,
            )

            OutlinedActionButton(
                text = stringResource(R.string.action_retry),
                icon = DhIcons.Refresh,
                onClick = onRefreshAll,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedActionButton(
                text = stringResource(
                    if (isCheckingUpdate) R.string.update_checking_button else R.string.update_check_button,
                ),
                icon = DhIcons.Refresh,
                onClick = onCheckUpdate,
                enabled = !isCheckingUpdate,
                modifier = Modifier.fillMaxWidth(),
            )
            DangerOutlinedButton(
                text = stringResource(R.string.account_logout),
                icon = DhIcons.LogOut,
                onClick = onRequestLogout,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AdminBottomBar(
    activeTab: AdminTab,
    onSelectTab: (AdminTab) -> Unit,
) {
    val palette = LocalWorldPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DhColors.SurfaceContainer),
    ) {
        HorizontalDivider(thickness = 2.dp, color = palette.outlineSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            BottomNavTabItem(
                label = stringResource(R.string.admin_tab_entries),
                icon = DhIcons.ListLedger,
                selected = activeTab == AdminTab.ENTRIES,
                pillColor = DhColors.AdminContainer,
                pillInk = DhColors.AdminOnContainer,
                onClick = { onSelectTab(AdminTab.ENTRIES) },
                modifier = Modifier.weight(1f),
            )
            BottomNavTabItem(
                label = stringResource(R.string.admin_tab_workers),
                icon = DhIcons.Users,
                selected = activeTab == AdminTab.WORKERS,
                pillColor = DhColors.AdminContainer,
                pillInk = DhColors.AdminOnContainer,
                onClick = { onSelectTab(AdminTab.WORKERS) },
                modifier = Modifier.weight(1f),
            )
            BottomNavTabItem(
                label = stringResource(R.string.admin_tab_account),
                icon = DhIcons.User,
                selected = activeTab == AdminTab.ACCOUNT,
                pillColor = DhColors.AdminContainer,
                pillInk = DhColors.AdminOnContainer,
                onClick = { onSelectTab(AdminTab.ACCOUNT) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun resolveAdminSnackbar(message: AdminSnackbarMessage): String = when (message) {
    AdminSnackbarMessage.EntrySaved -> stringResource(R.string.editor_saved_snackbar)
    AdminSnackbarMessage.EntryDeleted -> stringResource(R.string.editor_deleted_snackbar)
    AdminSnackbarMessage.EntryRestored -> stringResource(R.string.editor_restored_snackbar)
    AdminSnackbarMessage.WorkerCreated -> stringResource(R.string.create_worker_success)
    AdminSnackbarMessage.PasswordReset -> stringResource(R.string.reset_password_success)
    is AdminSnackbarMessage.ErrorNotice -> stringResource(message.error.toSpanishMessageRes())
}
