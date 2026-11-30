package com.taskflow.app

import android.app.Application
import com.taskflow.app.data.AppDatabase
import com.taskflow.app.reminder.ReminderNotifier
import com.taskflow.app.reminder.ReminderScheduler

class TaskFlowApp : Application() {
    /** One database for the whole app, created the first time it is needed. */
    val database: AppDatabase by lazy { AppDatabase.create(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifier.createChannel(this)
        ReminderScheduler.schedule(this) // makes sure the alarm exists after every app start
    }
}
