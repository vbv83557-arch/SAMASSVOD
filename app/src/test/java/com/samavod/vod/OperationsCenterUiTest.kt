package com.samavod.vod

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SamavodApp::class, manifest = Config.NONE, packageName = "com.samavod.vod")
class OperationsCenterUiTest {
    private val context: Context
        get() = RuntimeEnvironment.getApplication()

    private lateinit var database: ScanDatabase
    private lateinit var queue: OperationQueue

    @Before
    fun setUp() {
        context.deleteDatabase("samavod.db")
        SettingsRepository(context).setLanguage("en")
        database = ScanDatabase(context)
        queue = OperationQueue(database)
    }

    @After
    fun tearDown() {
        queue.close()
        database.close()
        context.deleteDatabase("samavod.db")
        SettingsRepository(context).setLanguage("ar")
    }

    private fun resetStore() {
        queue.close()
        database.close()
        context.deleteDatabase("samavod.db")
        database = ScanDatabase(context)
        queue = OperationQueue(database)
    }

    private fun task(
        status: String,
        total: Int = 4,
        completed: Int = 0,
        error: String = "",
        safeRetry: Boolean = false
    ): Long {
        val payload = if (safeRetry) """{"safeRetryAfterProgress":true}""" else ""
        val id = database.newTask(
            type = "Download",
            source = "https://openlist.example/root/source.mp4",
            target = "content://downloads/source.mp4",
            total = total,
            resumePayload = payload,
            accountUrls = setOf("https://openlist.example"),
            accountScopeKnown = true
        )
        database.updateTask(id, status, completed, error)
        return id
    }

    private fun center(): View = OperationsCenter(
        context = context,
        db = database,
        queue = queue,
        openAccount = { if (it == "https://openlist.example/root/source.mp4") "Primary account" else "Unknown account" }
    ).view()

    private fun views(root: View): List<View> {
        val result = mutableListOf(root)
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) result += views(root.getChildAt(index))
        }
        return result
    }

    private fun labels(root: View): List<String> =
        views(root).filterIsInstance<TextView>().map { it.text?.toString().orEmpty() }

    private fun labelView(root: View, label: String): TextView =
        views(root).filterIsInstance<TextView>().firstOrNull { it.text?.toString() == label }
            ?: throw AssertionError("Expected UI label '$label'; found: ${labels(root)}")

    private fun assertHas(root: View, label: String) {
        assertTrue("Expected '$label' in ${labels(root)}", labels(root).any { it.contains(label) })
    }

    private fun assertLacks(root: View, label: String) {
        assertFalse("Did not expect '$label' in ${labels(root)}", labels(root).any { it == label })
    }

    @Test
    fun runningOperationShowsTruthfulProgressDetailsAndError() {
        task(status = "Running", total = 4, completed = 2, error = "temporary network failure")

        val root = center()

        assertHas(root, "Operations center")
        assertHas(root, "50%  •  2/4 items")
        assertHas(root, "Source: Primary account")
        assertHas(root, "Destination: content://downloads/source.mp4")
        assertHas(root, "temporary network failure")
        assertNotNull(labelView(root, "Pause"))
        assertNotNull(labelView(root, "Cancel"))
        assertNotNull(labelView(root, "Hide details"))
    }

    @Test
    fun zeroTotalDoesNotInventProgressOrDivideByZero() {
        task(status = "Running", total = 0, completed = 0)

        val root = center()

        assertHas(root, "0%  •  0/0 items")
        assertNotNull(labelView(root, "Pause"))
    }

    @Test
    fun failedFilterHidesRunningItemsAndShowsEmptyState() {
        task(status = "Running", total = 4, completed = 1)

        val root = center()
        labelView(root, "Failed").performClick()

        assertHas(root, "No operations in this view.")
        assertLacks(root, "Pause")
        assertLacks(root, "Cancel")
    }

    @Test
    fun pausedAndWaitingStatesExposeOnlyTheirSupportedControls() {
        task(status = "Paused")
        val paused = center()
        assertNotNull(labelView(paused, "Resume"))
        assertNotNull(labelView(paused, "Cancel"))
        assertLacks(paused, "Pause")
        assertLacks(paused, "Retry")

        resetStore()

        task(status = "Waiting")
        val waiting = center()
        assertNotNull(labelView(waiting, "Cancel"))
        assertLacks(waiting, "Pause")
        assertLacks(waiting, "Resume")
        assertLacks(waiting, "Retry")
    }

    @Test
    fun retryButtonRequiresPersistedRetrySafetyAndARecoveryResolver() {
        task(status = "Failed", error = "interrupted", safeRetry = true)
        queue.setRecoveryResolver { OperationWork { } }

        val safeFailed = center()
        assertNotNull(labelView(safeFailed, "Retry"))

        context.deleteDatabase("samavod.db")
        database.close()
        database = ScanDatabase(context)
        queue.close()
        queue = OperationQueue(database)

        task(status = "Failed", error = "interrupted", safeRetry = false)
        queue.setRecoveryResolver { OperationWork { } }

        val unsafeFailed = center()
        assertLacks(unsafeFailed, "Retry")
        assertHas(unsafeFailed, "interrupted")
    }

    @Test
    fun arabicLabelsAreLocalizedForOperationStatesAndActions() {
        SettingsRepository(context).setLanguage("ar")
        task(status = "Running", total = 4, completed = 1)

        val root = center()

        assertHas(root, "مركز العمليات")
        assertHas(root, "قيد التنفيذ")
        assertNotNull(labelView(root, "إيقاف مؤقت"))
        assertNotNull(labelView(root, "إلغاء"))
        assertNotNull(labelView(root, "إخفاء التفاصيل"))
    }
}
