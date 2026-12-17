package com.samavod.vod

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TrAboutVersionTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun aboutShowsCurrentVersionInArabic() {
        SettingsRepository(context).setLanguage("ar")
        assertEquals("Samavod • الإصدار 3.3", Tr.text(context, "about"))
    }

    @Test fun aboutShowsCurrentVersionInEnglish() {
        SettingsRepository(context).setLanguage("en")
        assertEquals("Samavod • Version 3.3", Tr.text(context, "about"))
    }
}
