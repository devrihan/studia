package com.studia.tracker

import android.app.Application
import com.studia.tracker.notify.Reminders

class StudiaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Reminders.createChannels(this)
        Reminders.reschedule(this)
    }
}
