package com.samavod.vod

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LanguageManager {
    fun current(c: Context) = SettingsRepository(c).read().language
    fun set(c: Context, code: String) { SettingsRepository(c).setLanguage(code) }
    fun localized(c: Context): Context {
        val config = Configuration(c.resources.configuration)
        config.setLocale(Locale.forLanguageTag(current(c)))
        config.setLayoutDirection(Locale.forLanguageTag(current(c)))
        return c.createConfigurationContext(config)
    }
    fun rtl(c: Context) = current(c) == "ar"
}
