package com.samavod.vod

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LanguageManager {
    private const val PREF = "samavod_settings"
    fun current(c: Context) = c.getSharedPreferences(PREF, 0).getString("language", "ar") ?: "ar"
    fun set(c: Context, code: String) { c.getSharedPreferences(PREF, 0).edit().putString("language", code).apply() }
    fun localized(c: Context): Context {
        val config = Configuration(c.resources.configuration)
        config.setLocale(Locale.forLanguageTag(current(c)))
        config.setLayoutDirection(Locale.forLanguageTag(current(c)))
        return c.createConfigurationContext(config)
    }
    fun rtl(c: Context) = current(c) == "ar"
}
