package com.samavod.vod

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration

internal enum class ThemeMode(val storedValue:String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun parse(value:String?, legacyDark:Boolean=true):ThemeMode = when(value?.lowercase()) {
            "system" -> SYSTEM
            "light" -> LIGHT
            "dark" -> DARK
            null, "" -> if(legacyDark) DARK else LIGHT
            else -> if(legacyDark) DARK else LIGHT
        }
    }
}

internal object SettingsPolicy {
    fun language(value:String?):String = if(value.equals("en",ignoreCase=true)) "en" else "ar"
    fun textScale(value:Float):Float = value.takeIf{it.isFinite()}?.coerceIn(0.8f,1.3f) ?: 1f
    fun iconScale(value:Float):Float = value.takeIf{it.isFinite()}?.coerceIn(0.8f,1.3f) ?: 1f
    fun pageSize(value:Int):Int = value.coerceIn(50,200)
    fun sortOrder(value:String?):String = value?.takeIf{it in setOf("name","date","size","type")} ?: "name"
    fun isSystemDark(configuration:Configuration):Boolean =
        (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES
}

internal data class AppSettings(
    val themeMode:ThemeMode,
    val language:String,
    val textScale:Float,
    val iconScale:Float,
    val pageSize:Int,
    val animationsEnabled:Boolean,
    val highContrast:Boolean,
    val gridView:Boolean,
    val sortOrder:String,
    val sortDescending:Boolean,
    val showFileSize:Boolean,
    val showFileModified:Boolean,
    val operationNotifications:Boolean,
    val autoBackupAfterFull:Boolean
)

internal class SettingsRepository(context:Context) {
    private val prefs:SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME,Context.MODE_PRIVATE)

    fun read():AppSettings = AppSettings(
        themeMode=themeMode(),
        language=SettingsPolicy.language(prefs.getString(KEY_LANGUAGE,"ar")),
        textScale=SettingsPolicy.textScale(prefs.getFloat(KEY_TEXT_SCALE,1f)),
        iconScale=SettingsPolicy.iconScale(prefs.getFloat(KEY_ICON_SCALE,1f)),
        pageSize=SettingsPolicy.pageSize(prefs.getInt(KEY_PAGE_SIZE,100)),
        animationsEnabled=prefs.getBoolean(KEY_ANIMATIONS,true),
        highContrast=prefs.getBoolean(KEY_HIGH_CONTRAST,false),
        gridView=prefs.getBoolean(KEY_GRID_VIEW,false),
        sortOrder=SettingsPolicy.sortOrder(prefs.getString(KEY_SORT_ORDER,"name")),
        sortDescending=prefs.getBoolean(KEY_SORT_DESCENDING,false),
        showFileSize=prefs.getBoolean(KEY_SHOW_FILE_SIZE,true),
        showFileModified=prefs.getBoolean(KEY_SHOW_FILE_MODIFIED,true),
        operationNotifications=prefs.getBoolean(KEY_OPERATION_NOTIFICATIONS,false),
        autoBackupAfterFull=prefs.getBoolean(KEY_AUTO_BACKUP_AFTER_FULL,false)
    )

    fun themeMode():ThemeMode =
        ThemeMode.parse(prefs.getString(KEY_THEME_MODE,null),prefs.getBoolean(KEY_DARK,true))

    fun isDarkTheme(context:Context):Boolean = when(themeMode()) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> SettingsPolicy.isSystemDark(context.resources.configuration)
    }

    fun setThemeMode(mode:ThemeMode,systemDark:Boolean) {
        prefs.edit()
            .putString(KEY_THEME_MODE,mode.storedValue)
            // Keep the legacy key in sync for older code and downgrade compatibility.
            .putBoolean(KEY_DARK,when(mode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            })
            .apply()
    }

    fun setLanguage(value:String) {
        prefs.edit().putString(KEY_LANGUAGE,SettingsPolicy.language(value)).apply()
    }

    fun setTextScale(value:Float) { prefs.edit().putFloat(KEY_TEXT_SCALE,SettingsPolicy.textScale(value)).apply() }
    fun setIconScale(value:Float) { prefs.edit().putFloat(KEY_ICON_SCALE,SettingsPolicy.iconScale(value)).apply() }
    fun setPageSize(value:Int) { prefs.edit().putInt(KEY_PAGE_SIZE,SettingsPolicy.pageSize(value)).apply() }
    fun setAnimationsEnabled(value:Boolean) { prefs.edit().putBoolean(KEY_ANIMATIONS,value).apply() }
    fun setHighContrast(value:Boolean) { prefs.edit().putBoolean(KEY_HIGH_CONTRAST,value).apply() }
    fun setOperationNotifications(value:Boolean) { prefs.edit().putBoolean(KEY_OPERATION_NOTIFICATIONS,value).apply() }
    fun setAutoBackupAfterFull(value:Boolean) { prefs.edit().putBoolean(KEY_AUTO_BACKUP_AFTER_FULL,value).apply() }
    fun setGridView(value:Boolean) { prefs.edit().putBoolean(KEY_GRID_VIEW,value).apply() }
    fun setSortOrder(value:String) { prefs.edit().putString(KEY_SORT_ORDER,SettingsPolicy.sortOrder(value)).apply() }
    fun setSortDescending(value:Boolean) { prefs.edit().putBoolean(KEY_SORT_DESCENDING,value).apply() }
    fun setShowFileSize(value:Boolean) { prefs.edit().putBoolean(KEY_SHOW_FILE_SIZE,value).apply() }
    fun setShowFileModified(value:Boolean) { prefs.edit().putBoolean(KEY_SHOW_FILE_MODIFIED,value).apply() }

    companion object {
        const val PREFS_NAME="samavod_settings"
        const val KEY_THEME_MODE="theme_mode"
        const val KEY_DARK="dark"
        const val KEY_LANGUAGE="language"
        const val KEY_TEXT_SCALE="text_scale"
        const val KEY_ICON_SCALE="icon_scale"
        const val KEY_PAGE_SIZE="page_size"
        const val KEY_ANIMATIONS="animations"
        const val KEY_HIGH_CONTRAST="high_contrast"
        const val KEY_GRID_VIEW="file_grid_view"
        const val KEY_SORT_ORDER="file_sort_order"
        const val KEY_SORT_DESCENDING="file_sort_descending"
        const val KEY_SHOW_FILE_SIZE="show_file_size"
        const val KEY_SHOW_FILE_MODIFIED="show_file_modified"
        const val KEY_OPERATION_NOTIFICATIONS="operation_notifications"
        const val KEY_AUTO_BACKUP_AFTER_FULL="auto_backup_after_full"
    }
}
