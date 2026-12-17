package com.samavod.vod

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LanguageManager {
    fun current(c: Context) = SettingsRepository(c).language()
    fun set(c: Context, code: String) { SettingsRepository(c).setLanguage(code) }
    fun localized(c: Context): Context {
        val config = Configuration(c.resources.configuration)
        val locale = Locale.forLanguageTag(current(c))
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return c.createConfigurationContext(config)
    }
    fun rtl(c: Context) = current(c) == "ar"
}
