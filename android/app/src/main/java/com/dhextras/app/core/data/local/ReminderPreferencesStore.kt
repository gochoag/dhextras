package com.dhextras.app.core.data.local

import android.content.Context
import com.dhextras.app.core.domain.ReminderSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface ReminderSettingsStore {
    val settings: StateFlow<ReminderSettings>
    fun read(): ReminderSettings
    fun update(settings: ReminderSettings)
}

class SharedPrefsReminderSettingsStore(
    context: Context,
) : ReminderSettingsStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    override val settings: StateFlow<ReminderSettings> = _settings.asStateFlow()

    override fun read(): ReminderSettings = _settings.value

    override fun update(settings: ReminderSettings) {
        val safeHour = if (settings.hourOfDay in ReminderSettings.ALLOWED_HOURS) {
            settings.hourOfDay
        } else {
            19
        }
        val clean = settings.copy(hourOfDay = safeHour)
        prefs.edit()
            .putBoolean(KEY_ENABLED, clean.enabled)
            .putInt(KEY_HOUR, clean.hourOfDay)
            .apply()
        _settings.value = clean
    }

    private fun load(): ReminderSettings {
        val enabled = prefs.getBoolean(KEY_ENABLED, true)
        val hour = prefs.getInt(KEY_HOUR, 19)
        return ReminderSettings(
            enabled = enabled,
            hourOfDay = if (hour in ReminderSettings.ALLOWED_HOURS) hour else 19,
        )
    }

    private companion object {
        const val PREFS_NAME = "dhextras_reminder_prefs_v1"
        const val KEY_ENABLED = "enabled"
        const val KEY_HOUR = "hour_of_day"
    }
}
