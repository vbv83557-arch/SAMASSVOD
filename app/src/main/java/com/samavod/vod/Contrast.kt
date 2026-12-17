package com.samavod.vod

import android.content.Context
import androidx.core.content.edit

/**
 * Prompt 16 high-contrast consumer.
 *
 * This used to read/write the raw `high_contrast` key with duplicated
 * literals and `SharedPreferences.getBoolean`, which throws
 * ClassCastException when a restored/corrupted value has the wrong type —
 * on the theme path at startup. It now goes through [SettingsRepository],
 * whose fresh reader is type-checked and falls back to the default, so the
 * persisted preference has exactly one owner and one key definition.
 */
object Contrast {
    fun enabled(context:Context):Boolean = SettingsRepository(context).highContrast()
    fun set(context:Context,value:Boolean){
        SettingsRepository(context).setHighContrast(value)
        Ds.contrast=value
    }
    fun load(context:Context){Ds.contrast=enabled(context)}
}
