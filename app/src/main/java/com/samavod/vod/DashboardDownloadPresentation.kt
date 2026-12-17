package com.samavod.vod

internal object DashboardDownloadPresentation {
    /**
     * Newest three active downloads (created descending, then id descending).
     *
     * Single bounded pass: the previous implementation allocated a fresh
     * status set for every task inside `filter`, then sorted every active
     * download only to keep three. Semantics are unchanged: the type match
     * stays case-insensitive, the status match stays case-sensitive, and
     * tasks with equal created/id keys keep their original order (the same
     * stability the old stable sort gave).
     */
    fun active(tasks: List<FileOperation>): List<FileOperation> {
        val top = mutableListOf<FileOperation>()
        for (task in tasks) {
            if (task.status != "Running" && task.status != "Waiting" && task.status != "Paused") continue
            if (!task.type.equals("Download", ignoreCase = true)) continue
            var index = 0
            while (index < top.size && !precedes(task, top[index])) index++
            if (index < 3) {
                top.add(index, task)
                if (top.size > 3) top.removeAt(top.lastIndex)
            }
        }
        return top
    }

    /** True when [candidate] sorts strictly before [existing]. */
    private fun precedes(candidate: FileOperation, existing: FileOperation): Boolean =
        candidate.created > existing.created ||
            (candidate.created == existing.created && candidate.id > existing.id)
}
