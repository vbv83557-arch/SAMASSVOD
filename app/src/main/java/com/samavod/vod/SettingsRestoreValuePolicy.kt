package com.samavod.vod

/**
 * Type-strict readers for restored app-settings JSON.
 *
 * org.json's optBoolean/optInt/optDouble coerce values of the wrong type
 * instead of rejecting them: "confirm_before_delete":0 or "yes" reads as
 * false, silently disabling delete confirmation after a restore. A restored
 * value is therefore accepted only when its JSON type is exactly the
 * expected one; anything else returns null and the caller falls back to
 * the SettingsRepository default for that key.
 */
internal object SettingsRestoreValuePolicy {
    fun booleanValue(value: Any?): Boolean? = value as? Boolean
    fun stringValue(value: Any?): String? = value as? String
    fun doubleValue(value: Any?): Double? =
        (value as? Number)?.toDouble()?.takeIf { it.isFinite() }
    fun intValue(value: Any?): Int? {
        val number = doubleValue(value) ?: return null
        if (number % 1.0 != 0.0) return null
        if (number < Int.MIN_VALUE || number > Int.MAX_VALUE) return null
        return number.toInt()
    }
    fun longValue(value: Any?): Long? {
        val number = value as? Number ?: return null
        return when (number) {
            is Byte, is Short, is Int, is Long -> number.toLong()
            // 2^63 is the first Double past Long.MAX_VALUE (which itself
            // has no exact Double form); without this bound toLong()
            // saturates instead of letting the caller use its default.
            else -> doubleValue(number)
                ?.takeIf { it % 1.0 == 0.0 && it >= -9223372036854775808.0 && it < 9223372036854775808.0 }
                ?.toLong()
        }
    }
}
