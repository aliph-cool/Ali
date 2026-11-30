package com.taskflow.app.reminder

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.TaskFlowApp
import com.taskflow.app.data.SettingsStore
import com.taskflow.app.util.LocaleHelper
import com.taskflow.app.util.isUrgent
import java.time.LocalDate

object ReminderNotifier {
    const val CHANNEL_ID = "nightly_review"
    const val NOTIFICATION_ID = 1001
    const val EXTRA_OPEN_REVIEW = "open_night_review"

    /** Creates (or updates the language of) the notification channel. Safe to call repeatedly. */
    fun createChannel(context: Context) {
        val ctx = LocaleHelper.wrap(context.applicationContext)
        val channel = NotificationChannel(
            CHANNEL_ID,
            ctx.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = ctx.getString(R.string.notif_channel_desc) }
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /**
     * Shows the reminder only if there is pending homework, notifications are allowed, and
     * no reminder was already shown today. [force] skips the once-a-day check (test button).
     * Returns true when a notification was posted.
     */
    @SuppressLint("MissingPermission") // areNotificationsEnabled() covers the permission check
    suspend fun notifyIfPending(context: Context, force: Boolean): Boolean {
        val app = context.applicationContext
        val store = SettingsStore(app)
        val settings = store.load()
        val ctx = LocaleHelper.wrap(app, settings.language)
        val manager = NotificationManagerCompat.from(ctx)

        val pending = (app as TaskFlowApp).database.homeworkDao().getPending()
        if (pending.isEmpty()) {
            manager.cancel(NOTIFICATION_ID) // nothing to do: clear any old reminder, send nothing
            return false
        }

        val today = LocalDate.now().toEpochDay()
        if (!force && store.lastNotifiedDay == today) return false // already reminded today
        if (!manager.areNotificationsEnabled()) return false

        createChannel(app)

        val now = System.currentTimeMillis()
        val urgentCount = pending.count { it.isUrgent(now) }
        val text = if (urgentCount > 0) {
            ctx.getString(R.string.notif_text_urgent, pending.size, urgentCount)
        } else {
            ctx.getString(R.string.notif_text_count, pending.size)
        }

        // Tapping the notification opens the Night Review screen.
        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_REVIEW, true)
        }
        val contentIntent = PendingIntent.getActivity(
            ctx, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(ctx.getString(R.string.notif_title))
            .setContentText(text)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT) // normal, not intrusive

        if (settings.showTitles) {
            val lines = pending.take(5).joinToString("\n") { "• ${it.subject}: ${it.title}" }
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(lines))
        }

        // The fixed NOTIFICATION_ID means a new reminder replaces the old one, never stacks.
        manager.notify(NOTIFICATION_ID, builder.build())
        if (!force) store.lastNotifiedDay = today
        return true
    }
}
