package com.taskflow.app.data

import android.content.Context

data class AppSettings(
    val reminderEnabled: Boolean = true,
    val hour: Int = 21,
    val minute: Int = 0,
    /** "system", "en" or "id". */
    val language: String = "system",
    val showTitles: Boolean = true,
    /** "espada" (built-in winged night scene), "image" (user's own picture) or "plain". */
    val background: String = "espada",
    val showRank: Boolean = true,
    /** Number shown in the rank badge (0-10). */
    val rank: Int = 4
)

/**
 * Tiny wrapper around SharedPreferences. Plain preferences are enough for a handful of
 * settings and need no extra library.
 */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("taskflow_settings", Context.MODE_PRIVATE)

    fun load() = AppSettings(
        reminderEnabled = prefs.getBoolean("enabled", true),
        hour = prefs.getInt("hour", 21),
        minute = prefs.getInt("minute", 0),
        language = prefs.getString("language", "system") ?: "system",
        showTitles = prefs.getBoolean("show_titles", true),
        background = prefs.getString("background", "espada") ?: "espada",
        showRank = prefs.getBoolean("show_rank", true),
        rank = prefs.getInt("rank", 4)
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putBoolean("enabled", settings.reminderEnabled)
            .putInt("hour", settings.hour)
            .putInt("minute", settings.minute)
            .putString("language", settings.language)
            .putBoolean("show_titles", settings.showTitles)
            .putString("background", settings.background)
            .putBoolean("show_rank", settings.showRank)
            .putInt("rank", settings.rank)
            .apply()
    }

    /** Epoch day of the last night a reminder was shown. Prevents duplicate notifications. */
    var lastNotifiedDay: Long
        get() = prefs.getLong("last_notified_day", -1L)
        set(value) { prefs.edit().putLong("last_notified_day", value).apply() }

    var askedNotificationPermission: Boolean
        get() = prefs.getBoolean("asked_notification_permission", false)
        set(value) { prefs.edit().putBoolean("asked_notification_permission", value).apply() }
}
