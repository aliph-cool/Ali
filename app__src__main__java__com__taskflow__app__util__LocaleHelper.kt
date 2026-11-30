package com.taskflow.app.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import com.taskflow.app.data.SettingsStore
import java.util.Locale

object LocaleHelper {
    /** Returns a Context whose resources use the language chosen in Settings. */
    fun wrap(base: Context): Context = wrap(base, SettingsStore(base).load().language)

    fun wrap(base: Context, language: String): Context {
        if (language == "system") return base
        val locale = Locale.forLanguageTag(language)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}

fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
