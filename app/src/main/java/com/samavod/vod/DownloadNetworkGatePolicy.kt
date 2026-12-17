package com.samavod.vod

/**
 * Prompt 16 download-network enforcement.
 *
 * [DownloadNetworkPolicy] was stored, backed up and restored, but had no
 * consumer: choosing "unmetered only" changed nothing and downloads still ran
 * on metered connections. This pure gate is the decision the download entry
 * points consult before starting (and, for restored operations, before
 * resuming). It performs no I/O; the caller supplies the current metered
 * state (`ConnectivityManager.isActiveNetworkMetered`, null when unknown).
 */
internal object DownloadNetworkGatePolicy {

    enum class Decision { ALLOW, BLOCK_METERED, BLOCK_UNKNOWN_NETWORK }

    /**
     * ANY always allows (pre-existing behaviour, including offline attempts
     * that fail on their own). UNMETERED_ONLY allows only a known unmetered
     * network: a metered network blocks, and an unknown state blocks too,
     * because the whole point of the setting is avoiding metered charges —
     * guessing "probably unmetered" would silently spend the user's data.
     */
    fun decide(policy: DownloadNetworkPolicy, isMetered: Boolean?): Decision = when (policy) {
        DownloadNetworkPolicy.ANY -> Decision.ALLOW
        DownloadNetworkPolicy.UNMETERED_ONLY -> when (isMetered) {
            false -> Decision.ALLOW
            true -> Decision.BLOCK_METERED
            null -> Decision.BLOCK_UNKNOWN_NETWORK
        }
    }

    fun message(decision: Decision, rtl: Boolean): String? = when (decision) {
        Decision.ALLOW -> null
        Decision.BLOCK_METERED ->
            if (rtl) "التنزيل متوقف: الشبكة الحالية محدودة والإعداد «غير محدودة فقط» مفعّل"
            else "Download blocked: current network is metered and \"unmetered only\" is on"
        Decision.BLOCK_UNKNOWN_NETWORK ->
            if (rtl) "التنزيل متوقف: تعذّر التحقق من نوع الشبكة والإعداد «غير محدودة فقط» مفعّل"
            else "Download blocked: network type could not be verified and \"unmetered only\" is on"
    }
}
