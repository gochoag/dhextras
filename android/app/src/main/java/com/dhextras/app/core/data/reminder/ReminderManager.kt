package com.dhextras.app.core.data.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dhextras.app.DhExtrasApplication
import com.dhextras.app.MainActivity
import com.dhextras.app.R
import com.dhextras.app.core.domain.ReminderSettings
import com.dhextras.app.core.domain.UserRole
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

interface ReminderScheduler {
    fun applySettings(settings: ReminderSettings)
    fun showTestNotification(): Boolean
    fun cancel()
}

object ReminderNotificationHelper {
    const val CHANNEL_ID = "dhextras_daily_reminder"
    private const val NOTIFICATION_ID = 4102

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.alerts_notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.alerts_notification_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showReminderNotification(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.alerts_notification_title))
            .setContentText(context.getString(R.string.alerts_notification_body))
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(context.getString(R.string.alerts_notification_body)),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        return true
    }
}

class WorkManagerReminderScheduler(
    private val context: Context,
) : ReminderScheduler {

    override fun applySettings(settings: ReminderSettings) {
        if (!settings.enabled) {
            cancel()
            return
        }
        val delayMillis = computeDelayUntilNextHourMillis(settings.hourOfDay)
        val request = OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override fun showTestNotification(): Boolean =
        ReminderNotificationHelper.showReminderNotification(context)

    override fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "dhextras_daily_smart_reminder"

        fun computeDelayUntilNextHourMillis(
            targetHour: Int,
            now: ZonedDateTime = ZonedDateTime.now(),
        ): Long {
            var nextRun = now.withHour(targetHour).withMinute(0).withSecond(0).withNano(0)
            if (!nextRun.isAfter(now)) {
                nextRun = nextRun.plusDays(1)
            }
            return Duration.between(now, nextRun).toMillis().coerceAtLeast(60_000L)
        }
    }
}

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DhExtrasApplication ?: return Result.success()
        val container = app.container
        val settings = container.reminderSettingsStore.read()
        if (!settings.enabled) {
            return Result.success()
        }

        val user = container.authRepository.restoreSession()
        if (user != null && user.role == UserRole.WORKER) {
            val today = container.clock.today()
            val alreadyLogged = container.workerEntryRepository.hasAnyEntryOnDate(user.id, today)
            if (!alreadyLogged) {
                ReminderNotificationHelper.showReminderNotification(applicationContext)
            }
        }

        container.reminderScheduler.applySettings(settings)
        return Result.success()
    }
}
