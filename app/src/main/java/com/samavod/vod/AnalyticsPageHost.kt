package com.samavod.vod

import android.view.ViewGroup

/**
 * Replaces the current Analytics page content.
 *
 * Analytics initially displays a loading page, then replaces it with the
 * completed snapshot. Filter apply/clear also re-renders the same snapshot;
 * appending in those paths leaves old pages in the body and duplicates UI.
 */
internal object AnalyticsPageHost {
    fun replace(container: ViewGroup, render: () -> Unit) {
        container.removeAllViews()
        render()
    }
}
