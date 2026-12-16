package com.dhextras.app.core.data.reminder

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dhextras.app.MainActivity
import com.dhextras.app.R
import com.dhextras.app.core.ui.components.DhIcons
import com.dhextras.app.core.ui.components.OutlinedActionButton
import com.dhextras.app.core.ui.components.PrimaryActionButton
import com.dhextras.app.core.ui.theme.AppWorld
import com.dhextras.app.core.ui.theme.DhColors
import com.dhextras.app.core.ui.theme.DhExtrasTheme
import com.dhextras.app.core.ui.theme.DhTextStyles
import com.dhextras.app.core.ui.theme.LocalWorldPalette

class ReminderAlertActivity : ComponentActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private var isHandlingAction: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureLockScreenPresentation()

        if (savedInstanceState == null) {
            startReminderVoice()
        }

        setContent {
            DhExtrasTheme(world = AppWorld.HOURS) {
                BackHandler(enabled = true) {
                    handleDismiss()
                }
                ReminderAlertModalContent(
                    onConfirmYes = ::handleConfirmYes,
                    onDismissNo = ::handleDismiss,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        startReminderVoice()
    }

    override fun onDestroy() {
        stopAndReleaseVoice()
        super.onDestroy()
    }

    private fun configureLockScreenPresentation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun startReminderVoice() {
        stopAndReleaseVoice()
        val afd = runCatching { resources.openRawResourceFd(R.raw.reminder_alert) }.getOrNull()
            ?: return
        val player = MediaPlayer()
        try {
            afd.use { descriptor ->
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                player.setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                }
                player.setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                    }
                    true
                }
                player.prepare()
                mediaPlayer = player
                player.start()
            }
        } catch (_: Throwable) {
            if (mediaPlayer === player) {
                mediaPlayer = null
            }
            runCatching { player.release() }
        }
    }

    private fun stopAndReleaseVoice() {
        val player = mediaPlayer ?: return
        mediaPlayer = null
        runCatching {
            if (player.isPlaying) {
                player.stop()
            }
        }
        runCatching { player.release() }
    }

    private fun handleConfirmYes() {
        if (isHandlingAction) return
        isHandlingAction = true
        stopAndReleaseVoice()
        ReminderNotificationHelper.cancelReminderNotification(this)

        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguardManager != null && keyguardManager.isKeyguardLocked) {
            keyguardManager.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        openMainAppAndFinish()
                    }

                    override fun onDismissCancelled() {
                        finish()
                    }

                    override fun onDismissError() {
                        openMainAppAndFinish()
                    }
                },
            )
        } else {
            openMainAppAndFinish()
        }
    }

    private fun openMainAppAndFinish() {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReminderNotificationHelper.EXTRA_DISMISS_REMINDER_NOTIFICATION, true)
        }
        startActivity(launchIntent)
        finish()
    }

    private fun handleDismiss() {
        stopAndReleaseVoice()
        ReminderNotificationHelper.cancelReminderNotification(this)
        finish()
    }

    companion object {
        fun createIntent(context: Context): Intent =
            Intent(context, ReminderAlertActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            }
    }
}

@Composable
private fun ReminderAlertModalContent(
    onConfirmYes: () -> Unit,
    onDismissNo: () -> Unit,
) {
    val palette = LocalWorldPalette.current
    val cardShape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80A140E))
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(DhColors.SurfaceContainer)
                .border(3.dp, palette.accent, cardShape)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.reminder_modal_title),
                style = DhTextStyles.HeadlineWorker,
                color = palette.ink,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.reminder_modal_body),
                style = DhTextStyles.Body,
                color = palette.inkVariant,
                textAlign = TextAlign.Center,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PrimaryActionButton(
                    text = stringResource(R.string.reminder_modal_yes),
                    icon = DhIcons.Check,
                    onClick = onConfirmYes,
                    height = 68.dp,
                )

                OutlinedActionButton(
                    text = stringResource(R.string.reminder_modal_no),
                    icon = DhIcons.Cross,
                    onClick = onDismissNo,
                    height = 68.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
