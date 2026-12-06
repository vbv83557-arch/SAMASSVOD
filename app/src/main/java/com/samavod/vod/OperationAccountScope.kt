package com.samavod.vod

import org.json.JSONObject

/** Extract only explicit account identifiers from persisted recovery metadata. */
object OperationAccountScope {
    fun fromResumePayload(payload: String): Set<String> = try {
        val json = JSONObject(payload)
        listOf("account", "sourceUrl", "targetUrl", "sourceAccount", "targetAccount")
            .mapNotNull { key -> json.opt(key)?.toString()?.takeIf { it.isNotBlank() && it != "null" } }
            .toSet()
    } catch (_: Exception) {
        emptySet()
    }
}
