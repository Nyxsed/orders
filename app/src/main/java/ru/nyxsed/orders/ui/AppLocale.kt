package ru.nyxsed.orders.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import java.util.Locale

object AppLocale {
    private const val PREFS = "orders_prefs"
    private const val KEY_LANGUAGE = "language"
    const val DEFAULT_LANGUAGE = "ru"

    fun current(context: Context): String {
        val language = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, DEFAULT_LANGUAGE)
        return if (language == "ru" || language == "en") language else DEFAULT_LANGUAGE
    }

    fun wrap(base: Context): Context {
        val locale = Locale.forLanguageTag(current(base))
        Locale.setDefault(locale)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return base.createConfigurationContext(configuration)
    }

    fun setLanguage(context: Context, language: String) {
        val normalized = if (language == "en") "en" else "ru"
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, normalized)
            .commit()
        findActivity(context)?.recreate()
    }

    private fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}
