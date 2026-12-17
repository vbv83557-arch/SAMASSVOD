package com.samavod.vod

/**
 * What an operation-notification update must do (Prompt 16 settings effect).
 *
 * Previously `OperationNotifications.update` simply returned when the master
 * toggle, a per-status sub-toggle, or the Android permission was off. A
 * progress notification posted earlier then stayed on screen forever, even
 * though the user had just disabled operation notifications. The update must
 * instead actively cancel that task's notification; cancelling an ID that
 * was never posted is a no-op on Android, so this is always safe.
 */
internal object OperationNotificationActionPolicy {

    enum class Action { NOTIFY, CANCEL }

    fun decide(shouldNotify: Boolean, permissionGranted: Boolean): Action =
        if (shouldNotify && permissionGranted) Action.NOTIFY else Action.CANCEL

    /** IDs this feature owns; used to sweep only our notifications on toggle-off. */
    fun isOperationNotificationId(id: Int): Boolean = id >= 100_000
}
