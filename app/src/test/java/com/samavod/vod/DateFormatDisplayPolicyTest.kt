package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.Locale
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
class DateFormatDisplayPolicyTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val prefs get() =
        context.getSharedPreferences(SettingsRepository.PREFS_NAME, Context.MODE_PRIVATE)
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    // 2026-12-16T12:00:00Z
    private val now = 1_797_422_400_000L

    @Before fun reset() { prefs.edit().clear().commit() }
    @After fun clear() { prefs.edit().clear().commit() }

    @Test fun isoIsExactAndLocaleIndependent() {
        assertEquals("2026-12-16 12:00",
            DateFormatDisplayPolicy.format(DateFormatPreference.ISO, now, now, false, Locale("ar"), utc))
    }

    @Test fun unavailableSentinelReturnsNullForEveryPreference() {
        DateFormatPreference.values().forEach {
            assertNull(DateFormatDisplayPolicy.format(it, 0L, now, true, Locale.US, utc))
            assertNull(DateFormatDisplayPolicy.format(it, -5L, now, false, Locale.US, utc))
        }
    }

    @Test fun relativeBucketsAreBilingual() {
        fun rel(millis: Long, rtl: Boolean) =
            DateFormatDisplayPolicy.format(DateFormatPreference.RELATIVE, millis, now, rtl, Locale.US, utc)
        assertEquals("الآن", rel(now - 10_000L, true))
        assertEquals("Just now", rel(now - 10_000L, false))
        assertEquals("قبل 5 دقيقة", rel(now - 5 * 60_000L, true))
        assertEquals("3 h ago", rel(now - 3 * 3_600_000L, false))
        assertEquals("قبل 2 يوم", rel(now - 2 * 86_400_000L, true))
    }

    @Test fun relativeOldAndFutureFallBackToAbsolute() {
        val old = DateFormatDisplayPolicy.format(
            DateFormatPreference.RELATIVE, now - 90L * 86_400_000L, now, false, Locale.US, utc)
        assertTrue(old!!.matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")))
        val future = DateFormatDisplayPolicy.format(
            DateFormatPreference.RELATIVE, now + 3_600_000L, now, false, Locale.US, utc)
        assertTrue(future!!.isNotBlank() && !future.contains("ago"))
    }

    @Test fun freshReaderReflectsStoredValueAndCorruptionFallsBack() {
        val repo = SettingsRepository(context)
        assertEquals(DateFormatPreference.SYSTEM, repo.dateFormat())
        repo.setDateFormat(DateFormatPreference.RELATIVE)
        assertEquals(DateFormatPreference.RELATIVE, repo.dateFormat())
        prefs.edit().putInt(SettingsRepository.KEY_DATE_FORMAT, 7).commit()
        assertEquals(DateFormatPreference.SYSTEM, repo.dateFormat())
    }
}
