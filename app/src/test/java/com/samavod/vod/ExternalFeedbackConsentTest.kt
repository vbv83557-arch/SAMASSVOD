package com.samavod.vod

import android.content.Context
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExternalFeedbackConsentTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    @Before
    fun setUp() {
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @After
    fun cleanUp() {
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun externalFeedbackIsDisabledByDefault() {
        assertFalse(ExternalFeedbackConsent.crashReportsEnabled(context))
        assertFalse(ExternalFeedbackConsent.shakeFeedbackEnabled(context))
    }

    @Test
    fun crashAndScreenshotConsentAreIndependentAndExplicit() {
        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(ExternalFeedbackConsent.CRASH_REPORTS_KEY, true)
            .commit()

        assertTrue(ExternalFeedbackConsent.crashReportsEnabled(context))
        assertFalse(ExternalFeedbackConsent.shakeFeedbackEnabled(context))

        context.getSharedPreferences("samavod_settings", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(ExternalFeedbackConsent.SHAKE_FEEDBACK_KEY, true)
            .commit()

        assertTrue(ExternalFeedbackConsent.crashReportsEnabled(context))
        assertTrue(ExternalFeedbackConsent.shakeFeedbackEnabled(context))
    }
}
