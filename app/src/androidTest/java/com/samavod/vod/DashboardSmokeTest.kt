package com.samavod.vod

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.Matchers.anyOf
import org.hamcrest.Matchers.`is`
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardSmokeTest {

    @Test
    fun launchShowsDashboardHeaderWithoutAccountOrNetwork() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("SAMAVOD")).check(matches(isDisplayed()))
            onView(withText(anyOf(`is`("Dashboard"), `is`("لوحة التحكم"))))
                .check(matches(isDisplayed()))
        }
    }
}
