package com.taskflow.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.taskflow.app.data.SettingsStore
import java.time.ZonedDateTime

/**
 * Schedules ONE alarm for the next reminder time. When it fires, ReminderReceiver shows the
 * notification and schedules the next day's alarm. AlarmManager keeps working when the app
 * is closed; BootReceiver recreates the alarm after a restart.
 */
object ReminderScheduler {
    private const val REQUEST_CODE = 2100

    fun schedule(context: Context) {
        val app = context.applicationContext
        val settings = SettingsStore(app).load()
        if (!settings.reminderEnabled) {
            cancel(app)
            return
        }
        val alarmManager = app.getSystemService(AlarmManager::class.java)
        val triggerAt = nextTriggerMillis(settings.hour, settings.minute)
        val operation = pendingIntent(app)

        if (canScheduleExact(app)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
                return
            } catch (e: SecurityException) {
                // Permission was revoked just now: use the flexible alarm below.
            }
        }
        // Flexible alarm: still fires while the phone is idle, but Android may delay it a little.
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        app.getSystemService(AlarmManager::class.java).cancel(pendingIntent(app))
    }

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    /** Next occurrence of hour:minute that is still in the future (today or tomorrow). */
    fun nextTriggerMillis(hour: Int, minute: Int, now: ZonedDateTime = ZonedDateTime.now()): Long {
        var next = now.toLocalDate().atTime(hour, minute).atZone(now.zone)
        if (!next.isAfter(now)) {
            next = now.toLocalDate().plusDays(1).atTime(hour, minute).atZone(now.zone)
        }
        return next.toInstant().toEpochMilli()
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
