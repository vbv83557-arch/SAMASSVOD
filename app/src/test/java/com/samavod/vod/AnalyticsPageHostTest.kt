package com.samavod.vod

import android.app.Activity
import android.widget.FrameLayout
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AnalyticsPageHostTest {
    @Test
    fun repeatedRenderReplacesPreviousPageInsteadOfAppending() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val container = FrameLayout(activity)
        container.addView(View(activity))

        repeat(3) {
            AnalyticsPageHost.replace(container) {
                container.addView(View(activity))
            }
            assertEquals(1, container.childCount)
        }
    }
}
