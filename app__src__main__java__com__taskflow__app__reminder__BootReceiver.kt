package com.taskflow.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Alarms are erased when the phone restarts. This brings the reminder back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.schedule(context)
    }
}
