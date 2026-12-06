package com.samavod.vod

/** A comparison must never treat a missing or unfinished index as a complete inventory. */
object AccountComparisonIndexPolicy {
    fun canCompare(firstStatus: String?, secondStatus: String?): Boolean =
        firstStatus.equals("Completed", ignoreCase = true) &&
            secondStatus.equals("Completed", ignoreCase = true)
}
