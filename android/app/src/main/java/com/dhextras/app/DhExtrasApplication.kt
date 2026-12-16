package com.dhextras.app

import android.app.Application
import com.dhextras.app.core.data.reminder.ReminderNotificationHelper
import com.dhextras.app.di.AppContainer

class DhExtrasApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderNotificationHelper.ensureChannel(this)
    }
}
