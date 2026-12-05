package com.samavod.vod

/**
 * Parsed scan metadata stored by ScanDatabase.lastScan().
 *
 * Record order: mode | startedAtMillis | itemCount | status | error | ...
 */
internal data class DashboardScanSummary(
    val startedAt: Long,
    val itemCount: Int,
    val status: String
) {
    companion object {
        fun parse(record: String?): DashboardScanSummary? {
            val fields = record?.split('|') ?: return null
            val startedAt = fields.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0L } ?: return null
            val itemCount = fields.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(0) ?: return null
            val status = fields.getOrNull(3).orEmpty()
            return DashboardScanSummary(startedAt, itemCount, status)
        }
    }
}
