package com.dhextras.app.feature.entries.presentation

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhextras.app.R
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkDatePolicy
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.core.ui.components.CalmStatusBadge
import com.dhextras.app.core.ui.components.DangerOutlinedButton
import com.dhextras.app.core.ui.components.DhIcons
import com.dhextras.app.core.ui.components.MonthNavigatorBar
import com.dhextras.app.core.ui.components.OutlinedActionButton
import com.dhextras.app.core.ui.components.PrimaryActionButton
import com.dhextras.app.core.ui.components.SeniorConfirmDialog
import com.dhextras.app.core.ui.components.TonalActionButton
import com.dhextras.app.core.ui.components.UndoSnackbarBanner
import com.dhextras.app.core.ui.components.formatSpanishWeekdayDate
import com.dhextras.app.core.ui.components.toSpanishMessageRes
import com.dhextras.app.core.ui.theme.AppWorld
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhExtrasTheme
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette
import java.time.LocalDate

@Composable
fun WorkerShellScreen(
    viewModel: WorkerLedgerViewModel,
    isCheckingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = viewModel.today()
    val world = if (state.activeTab == WorkerTab.DAYS) AppWorld.DAYS else AppWorld.HOURS

    DhExtrasTheme(world = world) {
        if (state.editorState != null) {
            GuidedEntryEditorSheet(
                state = state.editorState!!,
                today = today,
                actorRole = UserRole.WORKER,
                externalErrorMessage = state.editorExternalError?.let {
                    stringResource(it.toSpanishMessageRes())
                },
                onClose = viewModel::closeEditor,
                onToggleDateDrawer = viewModel::toggleEditorDateDrawer,
                onSelectDate = viewModel::onEditorSelectDate,
                onSelectLetter = viewModel::onEditorSelectLetter,
                onClearLetter = viewModel::onEditorClearLetter,
                onAppendDigit = viewModel::onEditorAppendDigit,
                onEraseDigit = viewModel::onEditorEraseDigit,
                onCommitLot = viewModel::onEditorCommitLot,
                onRemoveLot = viewModel::onEditorRemoveLot,
                onSave = viewModel::saveEditorEntry,
            )
            return@DhExtrasTheme
        }

        BackHandler(enabled = state.bossReportData == null && state.canNavigateBack) {
            viewModel.navigateBack()
        }

        val palette = LocalWorldPalette.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.ground)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Worker Top App Bar
                WorkerTopAppBar(
                    state = state,
                    today = today,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onStatusClick = viewModel::syncAndRefresh,
                )

                // Independently scrolling content area
                Box(modifier = Modifier.weight(1f)) {
                    when (state.activeTab) {
                        WorkerTab.HOURS, WorkerTab.DAYS -> {
                            WorkerLedgerContent(
                                state = state,
                                today = today,
                                onAddEntry = viewModel::openNewEntryEditor,
                                onEditEntry = viewModel::openEditEntryEditor,
                                onDeleteEntry = viewModel::requestDeleteEntry,
                                onOpenBossReport = viewModel::openBossReport,
                            )
                        }
                        WorkerTab.ALERTS -> {
                            AlertsContent(
                                user = state.user,
                                reminderSettings = state.reminderSettings,
                                pendingSyncCount = state.pendingSyncCount,
                                isCheckingUpdate = isCheckingUpdate,
                                onToggleReminder = viewModel::setReminderEnabled,
                                onSelectHour = viewModel::setReminderHour,
                                onTestNotification = viewModel::sendTestNotification,
                                onManualSync = viewModel::syncAndRefresh,
                                onCheckUpdate = onCheckUpdate,
                                onRequestLogout = viewModel::requestLogout,
                            )
                        }
                    }
                }

                // Persistent 3-tab Bottom Navigation Bar
                WorkerBottomBar(
                    activeTab = state.activeTab,
                    onSelectTab = viewModel::selectTab,
                )
            }

            // Floating Undo Snackbar above Bottom Navigation Bar
            val snackbar = state.snackbar
            if (snackbar != null) {
                UndoSnackbarBanner(
                    message = resolveSnackbarMessage(snackbar.message),
                    canUndo = snackbar.undoAction != null,
                    onUndo = viewModel::performUndo,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 78.dp),
                )
            }

            // Rising Boss Report Sheet (ruled notebook PNG preview + WhatsApp share)
            val reportData = state.bossReportData
            if (reportData != null) {
                BossReportSheetOverlay(
                    reportData = reportData,
                    onShareError = viewModel::notifyReportShareFailed,
                    onDismiss = viewModel::closeBossReport,
                )
            }
        }

        // Delete Entry Confirmation Dialog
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

        // Logout Confirmation Dialog
        if (state.showLogoutDialog) {
            val body = if (state.pendingSyncCount > 0) {
                stringResource(R.string.logout_dialog_pending_warning, state.pendingSyncCount)
            } else {
                stringResource(R.string.logout_dialog_body)
            }
            SeniorConfirmDialog(
                title = stringResource(R.string.logout_dialog_title),
                body = body,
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
private fun WorkerTopAppBar(
    state: WorkerLedgerUiState,
    today: LocalDate,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onStatusClick: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val titleRes = when (state.activeTab) {
        WorkerTab.HOURS -> R.string.title_hours
        WorkerTab.DAYS -> R.string.title_days
        WorkerTab.ALERTS -> R.string.title_alerts
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DhColors.SurfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(titleRes),
                style = DhTextStyles.HeadlineWorker,
                color = palette.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.size(8.dp))
            CalmStatusBadge(
                status = state.syncBadgeStatus,
                onClick = onStatusClick,
            )
        }

        if (state.activeTab != WorkerTab.ALERTS) {
            MonthNavigatorBar(
                yearMonth = state.activeMonth,
                canGoNext = WorkDatePolicy.canNavigateNextMonth(state.activeMonth, today),
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
            )
        }

        HorizontalDivider(thickness = 1.5.dp, color = palette.outlineSubtle)
    }
}

@Composable
fun WorkerLedgerContent(
    state: WorkerLedgerUiState,
    today: LocalDate,
    onAddEntry: () -> Unit,
    onEditEntry: (WorkEntry) -> Unit,
    onDeleteEntry: (WorkEntry) -> Unit,
    onOpenBossReport: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val isPastMonth = WorkDatePolicy.isPastMonth(state.activeMonth, today)
    val isHours = state.activeEntryType == EntryType.HOURS

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 14.dp,
            bottom = 92.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "primary_header_action") {
            if (!isPastMonth) {
                PrimaryActionButton(
                    text = stringResource(
                        if (isHours) R.string.cta_add_hours else R.string.cta_add_days,
                    ),
                    icon = DhIcons.Plus,
                    onClick = onAddEntry,
                    height = 64.dp,
                )
            } else {
                val shape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(palette.surfaceLow)
                        .border(2.dp, palette.outlineSubtle, shape)
                        .padding(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.past_month_readonly_notice),
                        style = DhTextStyles.Body,
                        color = palette.inkVariant,
                    )
                }
            }
        }

        if (state.entries.isEmpty()) {
            item(key = "empty_state") {
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(DhColors.SurfaceContainer)
                        .border(2.dp, palette.outlineSubtle, shape)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (isHours) R.string.empty_hours_title else R.string.empty_days_title,
                        ),
                        style = DhTextStyles.TitleLarge,
                        color = palette.ink,
                    )
                    Text(
                        text = stringResource(
                            if (isPastMonth) R.string.empty_past_month_body else R.string.empty_current_month_body,
                        ),
                        style = DhTextStyles.Body,
                        color = palette.inkVariant,
                    )
                }
            }
        } else {
            items(state.entries, key = { it.localId }) { entry ->
                WorkerEntryCard(
                    entry = entry,
                    canMutate = !isPastMonth,
                    onEdit = { onEditEntry(entry) },
                    onDelete = { onDeleteEntry(entry) },
                )
            }

            // Bottom-anchored boss report summary card
            item(key = "bottom_boss_report") {
                val count = state.entries.size
                val shape = RoundedCornerShape(16.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(palette.surfaceLow)
                        .border(2.dp, palette.outlineSubtle, shape)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (count == 1) {
                            stringResource(R.string.boss_report_count_one, count)
                        } else {
                            stringResource(R.string.boss_report_count_many, count)
                        },
                        style = DhTextStyles.TitleMedium.copy(fontFeatureSettings = "tnum"),
                        color = palette.ink,
                    )
                    TonalActionButton(
                        text = stringResource(R.string.boss_report_button),
                        icon = DhIcons.Share,
                        onClick = onOpenBossReport,
                        height = 60.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkerEntryCard(
    entry: WorkEntry,
    canMutate: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatSpanishWeekdayDate(entry.workDate),
                style = DhTextStyles.LabelLarge.copy(fontFeatureSettings = "tnum"),
                color = palette.inkVariant,
                modifier = Modifier.weight(1f),
            )
            if (entry.syncState != SyncState.SYNCED) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(DhColors.WarningBg)
                        .border(1.5.dp, DhColors.WarningBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = stringResource(R.string.status_pending_phone),
                        style = DhTextStyles.LabelCompact,
                        color = DhColors.WarningInk,
                    )
                }
            }
        }

        Text(
            text = entry.literalFormat,
            style = DhTextStyles.LedgerCode,
            color = palette.ink,
        )

        if (canMutate) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedActionButton(
                    text = stringResource(R.string.action_edit),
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
}

@Composable
private fun WorkerBottomBar(
    activeTab: WorkerTab,
    onSelectTab: (WorkerTab) -> Unit,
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
                label = stringResource(R.string.tab_hours),
                icon = DhIcons.Clock,
                selected = activeTab == WorkerTab.HOURS,
                pillColor = DhColors.PrimaryContainer,
                pillInk = DhColors.OnPrimaryContainer,
                onClick = { onSelectTab(WorkerTab.HOURS) },
                modifier = Modifier.weight(1f),
            )
            BottomNavTabItem(
                label = stringResource(R.string.tab_days),
                icon = DhIcons.Calendar,
                selected = activeTab == WorkerTab.DAYS,
                pillColor = DhColors.SecondaryContainer,
                pillInk = DhColors.OnSecondaryContainer,
                onClick = { onSelectTab(WorkerTab.DAYS) },
                modifier = Modifier.weight(1f),
            )
            BottomNavTabItem(
                label = stringResource(R.string.tab_alerts),
                icon = DhIcons.Bell,
                selected = activeTab == WorkerTab.ALERTS,
                pillColor = DhColors.PrimaryContainer,
                pillInk = DhColors.OnPrimaryContainer,
                onClick = { onSelectTab(WorkerTab.ALERTS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    pillColor: androidx.compose.ui.graphics.Color,
    pillInk: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalWorldPalette.current
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 60.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 60.dp, height = 34.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) pillColor else androidx.compose.ui.graphics.Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) pillInk else palette.inkVariant,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = label,
            style = DhTextStyles.LabelMedium,
            color = if (selected) palette.ink else palette.inkVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun resolveSnackbarMessage(message: WorkerSnackbarMessage): String = when (message) {
    WorkerSnackbarMessage.EntrySaved -> stringResource(R.string.editor_saved_snackbar)
    WorkerSnackbarMessage.EntrySavedOffline -> stringResource(R.string.editor_saved_offline_snackbar)
    WorkerSnackbarMessage.EntryDeleted -> stringResource(R.string.editor_deleted_snackbar)
    WorkerSnackbarMessage.EntryRestored -> stringResource(R.string.editor_restored_snackbar)
    WorkerSnackbarMessage.ReportShareFailed -> stringResource(R.string.boss_report_share_error)
    WorkerSnackbarMessage.TestAlertSent -> stringResource(R.string.alerts_test_sent)
    WorkerSnackbarMessage.NotificationPermissionNeeded -> stringResource(R.string.alerts_permission_needed)
    is WorkerSnackbarMessage.ErrorNotice -> stringResource(message.error.toSpanishMessageRes())
}
