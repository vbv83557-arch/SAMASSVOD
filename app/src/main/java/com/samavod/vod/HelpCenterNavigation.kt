package com.samavod.vod

/**
 * Small, UI-independent navigation stack for Help Center topic pages.
 * Unknown topic IDs are rejected so internal links cannot open missing pages.
 */
internal class HelpCenterNavigation(
    private val validTopicIds: Set<String>
) {
    private val backStack = mutableListOf<String>()

    val currentTopicId: String?
        get() = backStack.lastOrNull()

    val isShowingTopic: Boolean
        get() = backStack.isNotEmpty()

    fun open(topicId: String): Boolean {
        if (topicId !in validTopicIds) return false
        backStack += topicId
        return true
    }

    /**
     * Returns true when a topic page was popped and the caller should redraw.
     * Returns false at the topic index, allowing the host dialog to close.
     */
    fun back(): Boolean {
        if (backStack.isEmpty()) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }

    fun reset() {
        backStack.clear()
    }
}

internal data class HelpCenterDialogBounds(
    val widthPx: Int,
    val heightPx: Int
)

internal object HelpCenterDialogLayout {
    fun bounds(
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float
    ): HelpCenterDialogBounds {
        val safeDensity = density.takeIf { it.isFinite() && it > 0f } ?: 1f
        val width = (screenWidthPx * 0.94f).toInt()
            .coerceAtMost((720f * safeDensity).toInt())
            .coerceAtLeast(1)
        val height = (screenHeightPx * 0.88f).toInt()
            .coerceAtMost((900f * safeDensity).toInt())
            .coerceAtLeast(1)
        return HelpCenterDialogBounds(
            widthPx = width.coerceAtMost(screenWidthPx.coerceAtLeast(1)),
            heightPx = height.coerceAtMost(screenHeightPx.coerceAtLeast(1))
        )
    }
}
