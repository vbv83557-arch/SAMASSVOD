package com.samavod.vod

import org.json.JSONObject

/**
 * A directory listing is cached verbatim in SharedPreferences, where it can
 * outlive its TTL as a stale fallback. OpenList listing entries may carry
 * signed, directly usable URLs (`raw_url`, `thumb`) and per-item `sign`
 * tokens; persisting those turns the listing cache into a store of live
 * download links. Only the cached copy is stripped: the fresh response is
 * still parsed as returned, and consumers that need a link from a cached
 * entry already re-resolve it (`url.ifBlank { resolveDownload(...) }`).
 * Unparseable or data-less responses are not cached at all.
 */
internal object ListingCacheSanitizer {
    private val sensitiveKeys = listOf("raw_url", "thumb", "sign")

    fun sanitize(raw: String): String? {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        root.optJSONObject("data") ?: return null
        strip(root)
        return root.toString()
    }

    // Any depth (#244): a raw_url nested below content entries is still a
    // signed link and must not reach disk.
    private fun strip(node: Any?) {
        when (node) {
            is JSONObject -> {
                sensitiveKeys.forEach { node.remove(it) }
                val keys = node.keys()
                while (keys.hasNext()) strip(node.opt(keys.next()))
            }
            is org.json.JSONArray -> for (i in 0 until node.length()) strip(node.opt(i))
        }
    }
}
