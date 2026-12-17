package com.samavod.vod

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.core.content.edit
import java.util.Locale

internal enum class ThemeMode(val storedValue:String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun parse(value:String?, legacyDark:Boolean=true):ThemeMode = when(value?.trim()?.lowercase(Locale.ROOT)) {
            "system" -> SYSTEM
            "light" -> LIGHT
            "dark" -> DARK
            else -> if(legacyDark) DARK else LIGHT
        }
    }
}

internal enum class DateFormatPreference(val storedValue:String) {
    SYSTEM("system"), ISO("iso"), RELATIVE("relative");
    companion object {
        fun parse(value:String?):DateFormatPreference = when(value?.trim()?.lowercase(Locale.ROOT)) {
            "iso" -> ISO
            "relative" -> RELATIVE
            else -> SYSTEM
        }
    }
}

internal enum class DownloadNetworkPolicy(val storedValue:String) {
    ANY("any"), UNMETERED_ONLY("unmetered_only");
    companion object {
        fun parse(value:String?):DownloadNetworkPolicy =
            if(value?.trim()?.lowercase(Locale.ROOT)=="unmetered_only") UNMETERED_ONLY else ANY
    }
}

internal object SettingsPolicy {
    const val DEFAULT_CACHE_TTL_MINUTES=2
    const val MIN_CACHE_TTL_MINUTES=1
    const val MAX_CACHE_TTL_MINUTES=24*60
    const val DAILY_BACKUP_INTERVAL_MILLIS=24L*60*60*1000
    const val WEEKLY_BACKUP_INTERVAL_MILLIS=7*DAILY_BACKUP_INTERVAL_MILLIS

    fun language(value:String?):String =
        if(value?.trim().equals("en",ignoreCase=true)) "en" else "ar"
    fun textScale(value:Float):Float = value.takeIf{it.isFinite()}?.coerceIn(0.8f,1.3f) ?: 1f
    fun iconScale(value:Float):Float = value.takeIf{it.isFinite()}?.coerceIn(0.8f,1.3f) ?: 1f
    fun pageSize(value:Int):Int = value.coerceIn(50,200)
    fun sortOrder(value:String?):String =
        value?.trim()?.lowercase(Locale.ROOT)?.takeIf{it in setOf("name","date","size","type")} ?: "name"
    fun dateFormat(value:String?):DateFormatPreference = DateFormatPreference.parse(value)
    fun downloadNetworkPolicy(value:String?):DownloadNetworkPolicy = DownloadNetworkPolicy.parse(value)
    fun cacheTtlMinutes(value:Int):Int =
        value.coerceIn(MIN_CACHE_TTL_MINUTES,MAX_CACHE_TTL_MINUTES)
    /** Explicit cache writes use the same bounds as the persisted minute setting. */
    fun cacheTtlMillis(value:Long):Long = value.coerceIn(
        MIN_CACHE_TTL_MINUTES*60_000L, MAX_CACHE_TTL_MINUTES*60_000L)
    /** Only intervals already supported by BackupScheduler are valid; anything else disables it. */
    fun scheduledBackupIntervalMillis(value:Long):Long = when(value) {
        DAILY_BACKUP_INTERVAL_MILLIS, WEEKLY_BACKUP_INTERVAL_MILLIS -> value
        else -> 0L
    }
    fun shouldNotifyOperation(
        status:String,
        masterEnabled:Boolean,
        progressEnabled:Boolean,
        completionEnabled:Boolean,
        failureEnabled:Boolean
    ):Boolean {
        if(!masterEnabled) return false
        return when(status.trim().lowercase(Locale.ROOT)) {
            "completed", "cancelled", "canceled" -> completionEnabled
            "failed" -> failureEnabled
            // Running/Waiting/Paused and unknown in-flight states retain the old
            // progress-notification behaviour unless progress is opted out.
            else -> progressEnabled
        }
    }
    fun isSystemDark(uiMode:Int):Boolean =
        (uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES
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
    // Prompt 16 policy-layer additions. Defaults preserve pre-existing behaviour;
    // screen wiring/effects that live in MainActivity remain explicitly deferred.
    val dateFormat:DateFormatPreference=DateFormatPreference.SYSTEM,
    val foldersFirst:Boolean=true,
    val cacheEnabled:Boolean=true,
    val cacheTtlMinutes:Int=SettingsPolicy.DEFAULT_CACHE_TTL_MINUTES,
    val downloadNetworkPolicy:DownloadNetworkPolicy=DownloadNetworkPolicy.ANY,
    val operationNotificationProgress:Boolean=true,
    val operationNotificationCompletion:Boolean=true,
    val operationNotificationFailure:Boolean=true,
    val scheduledBackupIntervalMillis:Long=0L,
    val autoBackupAfterFullScan:Boolean=false,
    val recentHistoryEnabled:Boolean=true,
    val diagnosticLoggingEnabled:Boolean=true,
    val confirmBeforeDelete:Boolean=true
)

internal class SettingsRepository(context:Context) {
    private val appContext:Context=context.applicationContext
    private val prefs:SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME,Context.MODE_PRIVATE)

    // Read through `all` with explicit type checks: a corrupted/restored value of
    // the wrong SharedPreferences type must fall back, not throw ClassCastException.
    private fun string(key:String):String? = prefs.all[key] as? String
    private fun boolean(key:String,default:Boolean):Boolean = prefs.all[key] as? Boolean ?: default
    private fun int(key:String,default:Int):Int = (prefs.all[key] as? Number)?.toInt() ?: default
    private fun long(key:String,default:Long):Long = (prefs.all[key] as? Number)?.toLong() ?: default
    private fun float(key:String,default:Float):Float = (prefs.all[key] as? Number)?.toFloat() ?: default

    fun read():AppSettings {
        // One `all` snapshot for every field: each accessor below used to copy
        // the whole preferences map again (25 fields plus themeMode's two
        // keys), so a single read copied the map 27 times. The local
        // accessors shadow the member ones with identical type checks and
        // defaults, reading from the one snapshot instead.
        val values=prefs.all
        fun string(key:String):String? = values[key] as? String
        fun boolean(key:String,default:Boolean):Boolean = values[key] as? Boolean ?: default
        fun int(key:String,default:Int):Int = (values[key] as? Number)?.toInt() ?: default
        fun long(key:String,default:Long):Long = (values[key] as? Number)?.toLong() ?: default
        fun float(key:String,default:Float):Float = (values[key] as? Number)?.toFloat() ?: default
        return AppSettings(
        themeMode=ThemeMode.parse(string(KEY_THEME_MODE),boolean(KEY_DARK,true)),
        language=SettingsPolicy.language(string(KEY_LANGUAGE)),
        textScale=SettingsPolicy.textScale(float(KEY_TEXT_SCALE,1f)),
        iconScale=SettingsPolicy.iconScale(float(KEY_ICON_SCALE,1f)),
        pageSize=SettingsPolicy.pageSize(int(KEY_PAGE_SIZE,100)),
        animationsEnabled=boolean(KEY_ANIMATIONS,true),
        highContrast=boolean(KEY_HIGH_CONTRAST,false),
        gridView=boolean(KEY_GRID_VIEW,false),
        sortOrder=SettingsPolicy.sortOrder(string(KEY_SORT_ORDER)),
        sortDescending=boolean(KEY_SORT_DESCENDING,false),
        showFileSize=boolean(KEY_SHOW_FILE_SIZE,true),
        showFileModified=boolean(KEY_SHOW_FILE_MODIFIED,true),
        operationNotifications=boolean(KEY_OPERATION_NOTIFICATIONS,false),
        dateFormat=SettingsPolicy.dateFormat(string(KEY_DATE_FORMAT)),
        foldersFirst=boolean(KEY_FOLDERS_FIRST,true),
        cacheEnabled=boolean(KEY_CACHE_ENABLED,true),
        cacheTtlMinutes=SettingsPolicy.cacheTtlMinutes(
            int(KEY_CACHE_TTL_MINUTES,SettingsPolicy.DEFAULT_CACHE_TTL_MINUTES)),
        downloadNetworkPolicy=SettingsPolicy.downloadNetworkPolicy(string(KEY_DOWNLOAD_NETWORK_POLICY)),
        operationNotificationProgress=boolean(KEY_OPERATION_NOTIFICATION_PROGRESS,true),
        operationNotificationCompletion=boolean(KEY_OPERATION_NOTIFICATION_COMPLETION,true),
        operationNotificationFailure=boolean(KEY_OPERATION_NOTIFICATION_FAILURE,true),
        scheduledBackupIntervalMillis=SettingsPolicy.scheduledBackupIntervalMillis(
            long(KEY_SCHEDULED_BACKUP_INTERVAL,0L)),
        autoBackupAfterFullScan=boolean(KEY_AUTO_BACKUP_AFTER_FULL,false),
        recentHistoryEnabled=boolean(KEY_RECENT_HISTORY_ENABLED,true),
        diagnosticLoggingEnabled=boolean(KEY_DIAGNOSTIC_LOGGING_ENABLED,true),
        confirmBeforeDelete=boolean(KEY_CONFIRM_BEFORE_DELETE,true)
        )
    }

    fun themeMode():ThemeMode =
        ThemeMode.parse(string(KEY_THEME_MODE),boolean(KEY_DARK,true))

    fun isDarkTheme(context:Context):Boolean = when(themeMode()) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> SettingsPolicy.isSystemDark(context.resources.configuration.uiMode)
    }

    // Cache get/put run per directory listing, so these read only their own
    // key instead of boolean()/int(), which copy the whole prefs map through
    // `all` on every call. Wrong-typed values keep read()'s fallbacks: a
    // non-Boolean falls back to the default, and a Number stored as another
    // numeric type is still coerced (that rare path pays the map copy).
    fun cacheEnabled():Boolean =
        try { prefs.getBoolean(KEY_CACHE_ENABLED,true) }
        catch (_:ClassCastException) { true }
    fun cacheTtlMillis():Long = SettingsPolicy.cacheTtlMinutes(
        try { prefs.getInt(KEY_CACHE_TTL_MINUTES,SettingsPolicy.DEFAULT_CACHE_TTL_MINUTES) }
        catch (_:ClassCastException) {
            (prefs.all[KEY_CACHE_TTL_MINUTES] as? Number)?.toInt()
                ?: SettingsPolicy.DEFAULT_CACHE_TTL_MINUTES
        })*60_000L

    fun setThemeMode(mode:ThemeMode,systemDark:Boolean) {
        prefs.edit{
            putString(KEY_THEME_MODE,mode.storedValue)
            // Keep the legacy key in sync for older code and downgrade compatibility.
            putBoolean(KEY_DARK,when(mode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            })
        }
    }

    /**
     * Language alone, for LanguageManager/Tr: every translated label and
     * rtl() check previously ran the full read() -- about 26 prefs.all map
     * copies plus every policy -- to learn one string. Same fallback as
     * read(): a wrong-typed stored value reads as absent, then the policy
     * maps anything but "en" to "ar".
     */
    fun language():String {
        val stored=try { prefs.getString(KEY_LANGUAGE,null) }
            catch (_:ClassCastException) { null }
        return SettingsPolicy.language(stored)
    }

    fun setLanguage(value:String) {
        prefs.edit{putString(KEY_LANGUAGE,SettingsPolicy.language(value))}
    }

    fun setTextScale(value:Float) { prefs.edit{putFloat(KEY_TEXT_SCALE,SettingsPolicy.textScale(value))} }
    fun setIconScale(value:Float) { prefs.edit{putFloat(KEY_ICON_SCALE,SettingsPolicy.iconScale(value))} }
    fun setPageSize(value:Int) { prefs.edit{putInt(KEY_PAGE_SIZE,SettingsPolicy.pageSize(value))} }
    fun setAnimationsEnabled(value:Boolean) { prefs.edit{putBoolean(KEY_ANIMATIONS,value)} }
    fun setHighContrast(value:Boolean) { prefs.edit{putBoolean(KEY_HIGH_CONTRAST,value)} }
    fun setOperationNotifications(value:Boolean) { prefs.edit{putBoolean(KEY_OPERATION_NOTIFICATIONS,value)} }
    fun setGridView(value:Boolean) { prefs.edit{putBoolean(KEY_GRID_VIEW,value)} }
    fun setSortOrder(value:String) { prefs.edit{putString(KEY_SORT_ORDER,SettingsPolicy.sortOrder(value))} }
    fun setSortDescending(value:Boolean) { prefs.edit{putBoolean(KEY_SORT_DESCENDING,value)} }
    fun setShowFileSize(value:Boolean) { prefs.edit{putBoolean(KEY_SHOW_FILE_SIZE,value)} }
    fun setShowFileModified(value:Boolean) { prefs.edit{putBoolean(KEY_SHOW_FILE_MODIFIED,value)} }
    fun setDateFormat(value:DateFormatPreference) { prefs.edit{putString(KEY_DATE_FORMAT,value.storedValue)} }
    fun setFoldersFirst(value:Boolean) { prefs.edit{putBoolean(KEY_FOLDERS_FIRST,value)} }
    fun setCacheEnabled(value:Boolean) { prefs.edit{putBoolean(KEY_CACHE_ENABLED,value)} }
    fun setCacheTtlMinutes(value:Int) {
        prefs.edit{putInt(KEY_CACHE_TTL_MINUTES,SettingsPolicy.cacheTtlMinutes(value))}
    }
    fun setDownloadNetworkPolicy(value:DownloadNetworkPolicy) {
        prefs.edit{putString(KEY_DOWNLOAD_NETWORK_POLICY,value.storedValue)}
    }
    fun setOperationNotificationProgress(value:Boolean) {
        prefs.edit{putBoolean(KEY_OPERATION_NOTIFICATION_PROGRESS,value)}
    }
    fun setOperationNotificationCompletion(value:Boolean) {
        prefs.edit{putBoolean(KEY_OPERATION_NOTIFICATION_COMPLETION,value)}
    }
    fun setOperationNotificationFailure(value:Boolean) {
        prefs.edit{putBoolean(KEY_OPERATION_NOTIFICATION_FAILURE,value)}
    }
    /**
     * Delegates to BackupScheduler so the persisted preference and the actual
     * JobScheduler registration can never diverge through this setter.
     */
    fun setScheduledBackupIntervalMillis(value:Long):Boolean =
        BackupScheduler.setInterval(appContext,SettingsPolicy.scheduledBackupIntervalMillis(value))
    fun setAutoBackupAfterFullScan(value:Boolean) {
        prefs.edit{putBoolean(KEY_AUTO_BACKUP_AFTER_FULL,value)}
    }
    fun setRecentHistoryEnabled(value:Boolean) {
        prefs.edit{putBoolean(KEY_RECENT_HISTORY_ENABLED,value)}
    }
    fun setDiagnosticLoggingEnabled(value:Boolean) {
        prefs.edit{putBoolean(KEY_DIAGNOSTIC_LOGGING_ENABLED,value)}
    }
    fun setConfirmBeforeDelete(value:Boolean) {
        prefs.edit{putBoolean(KEY_CONFIRM_BEFORE_DELETE,value)}
    }

    // Notification checks run on every operation progress update, so they read
    // only their own keys instead of read(): parsing all ~26 settings (each
    // copying the whole prefs map through `all` on this base) for four flags.
    // A wrong-typed restored value falls back to the same default read() used.
    private fun directBoolean(key:String,default:Boolean):Boolean =
        try { prefs.getBoolean(key,default) } catch (_:ClassCastException) { default }

    fun operationNotificationsEnabled():Boolean =
        directBoolean(KEY_OPERATION_NOTIFICATIONS,false)

    fun shouldNotifyOperation(status:String):Boolean {
        // Master switch first: progress updates for a disabled feature pay
        // one key read, not four, and never a full settings parse.
        if(!operationNotificationsEnabled()) return false
        return SettingsPolicy.shouldNotifyOperation(
            status,true,
            directBoolean(KEY_OPERATION_NOTIFICATION_PROGRESS,true),
            directBoolean(KEY_OPERATION_NOTIFICATION_COMPLETION,true),
            directBoolean(KEY_OPERATION_NOTIFICATION_FAILURE,true))
    }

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
        const val KEY_DATE_FORMAT="file_date_format"
        const val KEY_FOLDERS_FIRST="file_folders_first"
        const val KEY_CACHE_ENABLED="cache_enabled"
        const val KEY_CACHE_TTL_MINUTES="cache_ttl_minutes"
        const val KEY_DOWNLOAD_NETWORK_POLICY="download_network_policy"
        const val KEY_OPERATION_NOTIFICATION_PROGRESS="operation_notification_progress"
        const val KEY_OPERATION_NOTIFICATION_COMPLETION="operation_notification_completion"
        const val KEY_OPERATION_NOTIFICATION_FAILURE="operation_notification_failure"
        // Existing keys owned historically by BackupScheduler/MainActivity; values
        // and defaults are unchanged, they are only surfaced through the repository.
        const val KEY_SCHEDULED_BACKUP_INTERVAL="scheduled_backup_interval"
        const val KEY_AUTO_BACKUP_AFTER_FULL="auto_backup_after_full"
        const val KEY_RECENT_HISTORY_ENABLED="recent_history_enabled"
        const val KEY_DIAGNOSTIC_LOGGING_ENABLED="diagnostic_logging_enabled"
        const val KEY_CONFIRM_BEFORE_DELETE="confirm_before_delete"
    }
}
