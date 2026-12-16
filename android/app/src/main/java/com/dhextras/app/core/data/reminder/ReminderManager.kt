package com.dhextras.app.core.data.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.WorkManager
import com.dhextras.app.DhExtrasApplication
import com.dhextras.app.MainActivity
import com.dhextras.app.R
import com.dhextras.app.core.domain.ReminderPresentationMode
import com.dhextras.app.core.domain.ReminderSchedulePolicy
import com.dhextras.app.core.domain.ReminderSettings
import com.dhextras.app.core.domain.UserRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

interface ReminderScheduler {
    fun applySettings(settings: ReminderSettings)
    fun scheduleNextAfterFire(settings: ReminderSettings) {
        applySettings(settings)
    }
    fun showTestNotification(): Boolean
    fun cancel()
}

object ReminderNotificationHelper {
    private const val LEGACY_CHANNEL_ID = "dhextras_daily_reminder"
    const val MODAL_CHANNEL_ID = "dhextras_daily_reminder_modal_v2"
    const val SOUND_CHANNEL_ID = "dhextras_daily_reminder_sound_v2"
    const val NOTIFICATION_ID = 4102

    const val ACTION_DISMISS_REMINDER = "com.dhextras.app.action.DISMISS_REMINDER"
    const val EXTRA_DISMISS_REMINDER_NOTIFICATION = "extra_dismiss_reminder_notification"

    private val VIBRATION_PATTERN = longArrayOf(0L, 300L, 200L, 300L)

    fun reminderSoundUri(context: Context): Uri =
        Uri.parse("android.resource://${context.packageName}/${R.raw.reminder_alert}")

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Remove legacy v1 channel once so Android never keeps default/old notification sound settings
        if (manager.getNotificationChannel(LEGACY_CHANNEL_ID) != null) {
            manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        }

        val modalChannel = NotificationChannel(
            MODAL_CHANNEL_ID,
            context.getString(R.string.alerts_notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.alerts_notification_channel_desc)
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val alarmAudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val soundChannel = NotificationChannel(
            SOUND_CHANNEL_ID,
            context.getString(R.string.alerts_notification_sound_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.alerts_notification_channel_desc)
            setSound(reminderSoundUri(context), alarmAudioAttributes)
            enableVibration(true)
            vibrationPattern = VIBRATION_PATTERN
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(modalChannel)
        manager.createNotificationChannel(soundChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun cancelReminderNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return manager.canUseFullScreenIntent()
    }

    fun triggerReminderAlert(
        context: Context,
        forceModal: Boolean = false,
    ): Boolean {
        ensureChannel(context)

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isLockedOrOff = (powerManager != null && !powerManager.isInteractive) ||
            (keyguardManager != null && keyguardManager.isKeyguardLocked)

        val mode = if (forceModal) {
            ReminderPresentationMode.OVERLAY_MODAL
        } else {
            ReminderSchedulePolicy.resolvePresentationMode(
                isScreenLockedOrOff = isLockedOrOff,
                canDrawOverlays = canDrawOverlays(context),
                canUseFullScreenIntent = canUseFullScreenIntent(context),
            )
        }

        val modalIntent = ReminderAlertActivity.createIntent(context)
        val modalPendingIntent = PendingIntent.getActivity(
            context,
            4103,
            modalIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DISMISS_REMINDER_NOTIFICATION, true)
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            4104,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = ACTION_DISMISS_REMINDER
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            4105,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canNotify = hasNotificationPermission(context)

        fun postNotification(channelId: String, attachFullScreenIntent: Boolean) {
            if (!canNotify) return
            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(context.getString(R.string.alerts_notification_title))
                .setContentText(context.getString(R.string.alerts_notification_body))
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(context.getString(R.string.alerts_notification_body)),
                )
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent)
                .addAction(
                    0,
                    context.getString(R.string.alerts_notification_action_yes),
                    openAppPendingIntent,
                )
                .addAction(
                    0,
                    context.getString(R.string.alerts_notification_action_no),
                    dismissPendingIntent,
                )

            if (attachFullScreenIntent) {
                builder.setFullScreenIntent(modalPendingIntent, true)
            }

            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
        }

        return when (mode) {
            ReminderPresentationMode.OVERLAY_MODAL -> {
                // Attempt modal Activity launch BEFORE posting backup notification so an OEM block
                // gracefully falls back to the sound-enabled notification channel (never silent).
                val launched = runCatching { context.startActivity(modalIntent) }.isSuccess
                if (launched) {
                    postNotification(channelId = MODAL_CHANNEL_ID, attachFullScreenIntent = false)
                } else {
                    postNotification(channelId = SOUND_CHANNEL_ID, attachFullScreenIntent = false)
                }
                launched || canNotify
            }
            ReminderPresentationMode.FULL_SCREEN_LOCKED -> {
                if (canNotify) {
                    postNotification(channelId = MODAL_CHANNEL_ID, attachFullScreenIntent = true)
                    true
                } else if (canDrawOverlays(context)) {
                    runCatching { context.startActivity(modalIntent) }.isSuccess
                } else {
                    false
                }
            }
            ReminderPresentationMode.HEADS_UP_NOTIFICATION_FALLBACK -> {
                postNotification(channelId = SOUND_CHANNEL_ID, attachFullScreenIntent = false)
                canNotify
            }
        }
    }
}

class AlarmManagerReminderScheduler(
    private val context: Context,
) : ReminderScheduler {

    override fun applySettings(settings: ReminderSettings) {
        scheduleInternal(settings = settings, minLeadMillis = 0L)
    }

    override fun scheduleNextAfterFire(settings: ReminderSettings) {
        // Guard against sub-second early RTC alarm delivery double-firing on the same day
        scheduleInternal(
            settings = settings,
            minLeadMillis = ReminderSchedulePolicy.MIN_DELAY_MILLIS,
        )
    }

    private fun scheduleInternal(
        settings: ReminderSettings,
        minLeadMillis: Long,
    ) {
        // Always cancel legacy WorkManager periodic job so it never double-fires alongside AlarmManager
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(LEGACY_WORK_NAME)
        }

        if (!settings.enabled) {
            cancel()
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = ReminderSchedulePolicy.computeNextTriggerEpochMillis(
            targetHour = settings.hourOfDay,
            now = ZonedDateTime.now(),
            minLeadMillis = minLeadMillis,
        )
        val alarmPendingIntent = buildAlarmPendingIntent(context)
        val showAppPendingIntent = PendingIntent.getActivity(
            context,
            SHOW_INTENT_REQUEST_CODE,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val canScheduleExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (canScheduleExact) {
            val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showAppPendingIntent)
            val scheduled = runCatching {
                alarmManager.setAlarmClock(info, alarmPendingIntent)
            }.isSuccess
            if (!scheduled) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    alarmPendingIntent,
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                alarmPendingIntent,
            )
        }
    }

    override fun showTestNotification(): Boolean =
        ReminderNotificationHelper.triggerReminderAlert(context, forceModal = true)

    override fun cancel() {
        runCatching {
            WorkManager.getInstance(context).cancelUniqueWork(LEGACY_WORK_NAME)
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent(context))
    }

    companion object {
        private const val LEGACY_WORK_NAME = "dhextras_daily_smart_reminder"
        private const val ALARM_REQUEST_CODE = 4201
        private const val SHOW_INTENT_REQUEST_CODE = 4202
        const val ACTION_DAILY_ALARM = "com.dhextras.app.action.DAILY_REMINDER_ALARM"

        private fun buildAlarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                action = ACTION_DAILY_ALARM
            }
            return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "dhextras:reminder_alarm_check",
        )?.apply {
            setReferenceCounted(false)
            acquire(10_000L)
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = appContext as? DhExtrasApplication ?: return@launch
                val container = app.container
                val settings = container.reminderSettingsStore.read()
                val user = container.authRepository.restoreSession()

                if (settings.enabled && user?.role == UserRole.WORKER) {
                    val today = container.clock.today()
                    val alreadyLogged = container.workerEntryRepository.hasAnyEntryOnDate(user.id, today)
                    if (ReminderSchedulePolicy.shouldFireReminder(settings.enabled, user.role, alreadyLogged)) {
                        ReminderNotificationHelper.triggerReminderAlert(appContext)
                    }
                    // Always schedule the next day's exact alarm with a 60s lead guard against early RTC delivery
                    container.reminderScheduler.scheduleNextAfterFire(settings)
                } else {
                    container.reminderScheduler.cancel()
                }
            } finally {
                runCatching {
                    if (wakeLock != null && wakeLock.isHeld) {
                        wakeLock.release()
                    }
                }
                pendingResult.finish()
            }
        }
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ReminderNotificationHelper.ACTION_DISMISS_REMINDER) {
            ReminderNotificationHelper.cancelReminderNotification(context)
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = appContext as? DhExtrasApplication ?: return@launch
                val container = app.container
                val settings = container.reminderSettingsStore.read()
                val user = container.authRepository.restoreSession()
                if (settings.enabled && user?.role == UserRole.WORKER) {
                    container.reminderScheduler.applySettings(settings)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
