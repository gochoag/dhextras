package com.dhextras.app.feature.entries.presentation

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dhextras.app.BuildConfig
import com.dhextras.app.R
import com.dhextras.app.core.data.reminder.ReminderNotificationHelper
import com.dhextras.app.core.domain.ReminderSettings
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.ui.components.DangerOutlinedButton
import com.dhextras.app.core.ui.components.DhIcons
import com.dhextras.app.core.ui.components.OutlinedActionButton
import com.dhextras.app.core.ui.components.PrimaryActionButton
import com.dhextras.app.core.ui.components.TonalActionButton
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette

@Composable
fun AlertsContent(
    user: UserProfile,
    reminderSettings: ReminderSettings,
    pendingSyncCount: Int,
    isCheckingUpdate: Boolean = false,
    onToggleReminder: (Boolean) -> Unit,
    onSelectHour: (Int) -> Unit,
    onTestNotification: () -> Unit,
    onManualSync: () -> Unit,
    onCheckUpdate: () -> Unit = {},
    onRequestLogout: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var canDrawOverlays by remember {
        mutableStateOf(ReminderNotificationHelper.canDrawOverlays(context))
    }
    var ignoringBatteryOpt by remember {
        mutableStateOf(ReminderNotificationHelper.isIgnoringBatteryOptimizations(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = ReminderNotificationHelper.canDrawOverlays(context)
                ignoringBatteryOpt = ReminderNotificationHelper.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onTestNotification()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Reminder toggle card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outlineSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.alerts_toggle_title),
                        style = DhTextStyles.TitleMedium,
                        color = palette.ink,
                    )
                    Text(
                        text = stringResource(R.string.alerts_toggle_subtitle),
                        style = DhTextStyles.Body,
                        color = palette.inkVariant,
                    )
                }

                SeniorPillSwitch(
                    checked = reminderSettings.enabled,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReminderNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onToggleReminder(enable)
                    },
                )
            }

            if (reminderSettings.enabled) {
                Text(
                    text = stringResource(R.string.alerts_hour_title),
                    style = DhTextStyles.TitleMedium,
                    color = palette.ink,
                )

                val hourLabels = listOf(
                    18 to R.string.alerts_hour_18,
                    19 to R.string.alerts_hour_19,
                    20 to R.string.alerts_hour_20,
                    21 to R.string.alerts_hour_21,
                )
                hourLabels.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { (hour, labelRes) ->
                            val selected = reminderSettings.hourOfDay == hour
                            val shape = RoundedCornerShape(12.dp)
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 56.dp)
                                    .clip(shape)
                                    .background(
                                        if (selected) palette.accentContainer else DhColors.SurfaceContainer,
                                    )
                                    .border(
                                        2.dp,
                                        if (selected) palette.accent else palette.outline,
                                        shape,
                                    )
                                    .clickable { onSelectHour(hour) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = DhIcons.Check,
                                        contentDescription = null,
                                        tint = palette.onAccentContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.size(6.dp))
                                }
                                Text(
                                    text = stringResource(labelRes),
                                    style = DhTextStyles.LabelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = if (selected) palette.onAccentContainer else palette.ink,
                                )
                            }
                        }
                    }
                }

                TonalActionButton(
                    text = stringResource(R.string.alerts_test_button),
                    icon = DhIcons.Bell,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ReminderNotificationHelper.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onTestNotification()
                        }
                    },
                    height = 56.dp,
                )
            }
        }

        // One-time reliability setup card (overlay + battery exemption)
        if (reminderSettings.enabled) {
            ReminderReliabilityCard(
                canDrawOverlays = canDrawOverlays,
                ignoringBatteryOpt = ignoringBatteryOpt,
                onRequestOverlay = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    )
                    runCatching { context.startActivity(intent) }
                },
                onRequestBatteryExemption = {
                    @SuppressLint("BatteryLife")
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}"),
                    )
                    val launched = runCatching { context.startActivity(intent) }.isSuccess
                    if (!launched) {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    }
                },
            )
        }

        // Worker Account Summary Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DhColors.SurfaceContainer)
                .border(2.dp, palette.outlineSubtle, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.account_section_title),
                style = DhTextStyles.TitleMedium,
                color = palette.ink,
            )
            Text(
                text = stringResource(R.string.account_name_row, user.fullName),
                style = DhTextStyles.Body,
                color = palette.ink,
            )
            Text(
                text = stringResource(R.string.account_username_row, user.username),
                style = DhTextStyles.Body,
                color = palette.inkVariant,
            )
            Text(
                text = stringResource(
                    if (pendingSyncCount == 0) {
                        R.string.account_backup_synced
                    } else {
                        R.string.account_backup_pending
                    },
                ),
                style = DhTextStyles.LabelMedium,
                color = if (pendingSyncCount == 0) palette.accent else DhColors.WarningInk,
            )

            if (pendingSyncCount > 0) {
                OutlinedActionButton(
                    text = stringResource(R.string.account_sync_now),
                    icon = DhIcons.Refresh,
                    onClick = onManualSync,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Text(
                text = stringResource(R.string.update_version_row, BuildConfig.VERSION_NAME),
                style = DhTextStyles.LabelMedium.copy(fontFeatureSettings = "tnum"),
                color = palette.inkVariant,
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

        Spacer(Modifier.height(78.dp))
    }
}

@Composable
private fun ReminderReliabilityCard(
    canDrawOverlays: Boolean,
    ignoringBatteryOpt: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val shape = RoundedCornerShape(16.dp)

    if (canDrawOverlays && ignoringBatteryOpt) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.accentContainer)
                .border(2.dp, palette.accent, shape)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = DhIcons.Check,
                contentDescription = null,
                tint = palette.onAccentContainer,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(R.string.alerts_reliability_ready),
                style = DhTextStyles.LabelLarge,
                color = palette.onAccentContainer,
                modifier = Modifier.weight(1f),
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DhColors.WarningBg)
            .border(2.dp, DhColors.WarningBorder, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.alerts_setup_title),
            style = DhTextStyles.TitleMedium,
            color = DhColors.WarningInk,
        )
        Text(
            text = stringResource(R.string.alerts_setup_desc),
            style = DhTextStyles.Body,
            color = DhColors.WarningInk,
        )

        if (!canDrawOverlays) {
            PrimaryActionButton(
                text = stringResource(R.string.alerts_setup_overlay_button),
                icon = DhIcons.Bell,
                onClick = onRequestOverlay,
                height = 56.dp,
            )
        } else {
            Text(
                text = stringResource(R.string.alerts_setup_overlay_done),
                style = DhTextStyles.LabelLarge,
                color = palette.accent,
            )
        }

        if (!ignoringBatteryOpt) {
            OutlinedActionButton(
                text = stringResource(R.string.alerts_setup_battery_button),
                icon = DhIcons.Shield,
                onClick = onRequestBatteryExemption,
                modifier = Modifier.fillMaxWidth(),
                height = 56.dp,
            )
        } else {
            Text(
                text = stringResource(R.string.alerts_setup_battery_done),
                style = DhTextStyles.LabelLarge,
                color = palette.accent,
            )
        }
    }
}

@Composable
private fun SeniorPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalWorldPalette.current
    Box(
        modifier = Modifier
            .size(width = 64.dp, height = 48.dp)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 60.dp, height = 36.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (checked) palette.accent else palette.surfaceLow)
                .border(2.dp, if (checked) palette.accent else palette.outline, RoundedCornerShape(999.dp))
                .padding(horizontal = 4.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(DhColors.SurfaceContainer)
                    .border(1.5.dp, if (checked) palette.accent else palette.outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Icon(
                        imageVector = DhIcons.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
