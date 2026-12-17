package com.samavod.vod

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Batch 11 task 106 (item 15): first on-device Instrumentation/UI coverage.
 *
 * Status: NOT_RUN — no device or emulator was available when this structure
 * was added. These tests are written to run later, unchanged, with
 * `./gradlew connectedDebugAndroidTest` on a device/emulator (Prompt 17
 * device QA). They deliberately avoid depending on account state, network,
 * or UI language: on a fresh install MainActivity must simply reach RESUMED
 * with a shown decor view.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityLaunchInstrumentationTest {

    @Test
    fun mainActivityLaunchesToResumedWithShownDecorView() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            scenario.onActivity { activity ->
                assertNotNull(activity.window)
                assertTrue(activity.window.decorView.isShown)
                assertEquals("com.samavod.vod", activity.packageName)
            }
        }
    }

    @Test
    fun mainActivitySurvivesRecreation() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.recreate()
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            scenario.onActivity { activity ->
                assertTrue(activity.window.decorView.isShown)
            }
        }
    }
}
