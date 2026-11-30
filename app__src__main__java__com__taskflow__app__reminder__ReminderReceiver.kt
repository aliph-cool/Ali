package com.taskflow.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Called by AlarmManager at the reminder time, even if the app is closed. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync() // lets us do database work off the main thread
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Schedule tomorrow's alarm first so the chain never breaks.
                ReminderScheduler.schedule(context)
                ReminderNotifier.notifyIfPending(context, force = false)
            } finally {
                result.finish()
            }
        }
    }
}
