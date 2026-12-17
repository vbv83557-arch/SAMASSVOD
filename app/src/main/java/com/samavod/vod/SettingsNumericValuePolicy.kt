package com.samavod.vod

/**
 * Exact integral readers for numeric app settings.
 *
 * `Number.toInt()`/`toLong()` silently wrap and truncate: a corrupted or
 * downgrade-written `page_size` of 2^32+150 wraps to a plausible 150, a
 * `cache_ttl_minutes` of 2^32+60 wraps to 60, and a fractional
 * `scheduled_backup_interval` truncates onto the daily interval and
 * enables scheduled backups nobody chose. A stored number is therefore
 * accepted only when it is exactly integral and inside the target range;
 * anything else returns null and the caller falls back to the repository
 * default. Genuine in-range values of another integral type (for example
 * a Long page size written by older code) stay accepted, and clamping of
 * exact values remains SettingsPolicy's job.
 */
internal object SettingsNumericValuePolicy {
    fun intValue(value: Any?): Int? = when (value) {
        is Byte, is Short, is Int -> (value as Number).toInt()
        is Long -> value.takeIf { it in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong() }?.toInt()
        is Float -> intValue(value.toDouble())
        is Double -> value.takeIf {
            it.isFinite() && it % 1.0 == 0.0 && it >= Int.MIN_VALUE && it <= Int.MAX_VALUE
        }?.toInt()
        else -> null
    }

    fun longValue(value: Any?): Long? = when (value) {
        is Byte, is Short, is Int, is Long -> (value as Number).toLong()
        // SharedPreferences cannot store Double, but a Float interval must
        // still be exact: 86400000f is representable, a fractional or
        // imprecise value must not truncate onto a supported interval.
        is Float -> value.toDouble().takeIf {
            it.isFinite() && it % 1.0 == 0.0 &&
                it >= Long.MIN_VALUE.toDouble() && it < 9223372036854775808.0
        }?.toLong()
        is Double -> value.takeIf {
            it.isFinite() && it % 1.0 == 0.0 &&
                it >= Long.MIN_VALUE.toDouble() && it < 9223372036854775808.0
        }?.toLong()
        else -> null
    }
}
