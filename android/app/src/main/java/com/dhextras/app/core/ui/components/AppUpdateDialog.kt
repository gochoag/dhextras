package com.dhextras.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dhextras.app.R
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette

@Composable
fun AppUpdateDialog(
    state: AppUpdateDialogState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is AppUpdateDialogState.Hidden || state is AppUpdateDialogState.ReadyToInstall) {
        return
    }

    val palette = LocalWorldPalette.current
    val cardShape = RoundedCornerShape(22.dp)
    val isDownloading = state is AppUpdateDialogState.Downloading

    Dialog(
        onDismissRequest = {
            if (isDownloading) onCancelDownload() else onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(DhColors.SurfaceContainer)
                .border(3.dp, palette.accent, cardShape)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (state) {
                is AppUpdateDialogState.Available -> {
                    VersionPill(
                        text = stringResource(R.string.update_version_pill, state.update.versionName),
                    )
                    Text(
                        text = stringResource(R.string.update_available_title),
                        style = DhTextStyles.TitleLarge,
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.update_available_body),
                        style = DhTextStyles.Body,
                        color = palette.inkVariant,
                        textAlign = TextAlign.Center,
                    )
                    PrimaryActionButton(
                        text = stringResource(R.string.update_action_now),
                        icon = DhIcons.Check,
                        onClick = onStartDownload,
                        height = 62.dp,
                    )
                    OutlinedActionButton(
                        text = stringResource(R.string.update_action_later),
                        icon = DhIcons.Cross,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        height = 56.dp,
                    )
                }

                is AppUpdateDialogState.Downloading -> {
                    VersionPill(
                        text = stringResource(R.string.update_version_short_pill, state.update.versionName),
                    )
                    Text(
                        text = stringResource(R.string.update_downloading_title),
                        style = DhTextStyles.TitleLarge,
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.update_downloading_body),
                        style = DhTextStyles.Body,
                        color = palette.inkVariant,
                        textAlign = TextAlign.Center,
                    )
                    LinearProgressIndicator(
                        progress = { (state.progressPercent.coerceIn(0, 100)) / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = palette.accent,
                        trackColor = palette.accentContainer,
                    )
                    Text(
                        text = stringResource(R.string.update_progress_percent, state.progressPercent),
                        style = DhTextStyles.TitleMedium.copy(fontFeatureSettings = "tnum"),
                        color = palette.accent,
                    )
                    OutlinedActionButton(
                        text = stringResource(R.string.action_cancel),
                        icon = DhIcons.Cross,
                        onClick = onCancelDownload,
                        modifier = Modifier.fillMaxWidth(),
                        height = 56.dp,
                    )
                }

                is AppUpdateDialogState.NeedsInstallPermission -> {
                    Text(
                        text = stringResource(R.string.update_permission_title),
                        style = DhTextStyles.TitleLarge,
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DhColors.WarningBg)
                            .border(2.dp, DhColors.WarningBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.update_permission_body),
                            style = DhTextStyles.Body,
                            color = DhColors.WarningInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    PrimaryActionButton(
                        text = stringResource(R.string.update_permission_button),
                        icon = DhIcons.Check,
                        onClick = onRequestInstallPermission,
                        height = 62.dp,
                    )
                    OutlinedActionButton(
                        text = stringResource(R.string.action_cancel),
                        icon = DhIcons.Cross,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        height = 56.dp,
                    )
                }

                is AppUpdateDialogState.Failed -> {
                    Text(
                        text = stringResource(R.string.update_error_title),
                        style = DhTextStyles.TitleLarge,
                        color = palette.ink,
                        textAlign = TextAlign.Center,
                    )
                    ErrorAlertBox(
                        message = stringResource(
                            if (state.error == AppError.NoInternet) {
                                R.string.update_error_no_internet
                            } else {
                                R.string.update_error_generic
                            },
                        ),
                    )
                    PrimaryActionButton(
                        text = stringResource(R.string.action_retry),
                        icon = DhIcons.Refresh,
                        onClick = onStartDownload,
                        height = 62.dp,
                    )
                    OutlinedActionButton(
                        text = stringResource(R.string.action_close),
                        icon = DhIcons.Cross,
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        height = 56.dp,
                    )
                }

                AppUpdateDialogState.Hidden,
                is AppUpdateDialogState.ReadyToInstall,
                -> Unit
            }
        }
    }
}

@Composable
private fun VersionPill(text: String) {
    val palette = LocalWorldPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.accentContainer)
            .border(1.5.dp, palette.accent, RoundedCornerShape(999.dp))
            .padding(horizontal = 14.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            style = DhTextStyles.LabelCompact.copy(fontFeatureSettings = "tnum"),
            color = palette.onAccentContainer,
        )
    }
}
