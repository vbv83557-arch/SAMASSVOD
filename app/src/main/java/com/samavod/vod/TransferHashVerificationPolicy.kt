package com.samavod.vod

import java.util.Locale

/**
 * Compares source/destination hash metadata after a cross-account copy
 * (Prompt 13, item 113).
 *
 * Servers report hashes inconsistently: a JSON map (`{"sha256":"ab…"}`),
 * an algorithm-prefixed value (`sha-256:ab…`), or a bare hex digest.
 * The previous comparison only matched identical JSON keys, so the same
 * digest reported in two formats looked "not comparable" and verification
 * silently fell back to size alone — a corrupted same-size copy could
 * pass and, on move, the source was then deleted.
 *
 * Returns true/false only when a genuinely comparable digest exists on
 * both sides; null means size remains the only available check.
 */
internal object TransferHashVerificationPolicy {
    private val hexDigest = Regex("[0-9a-fA-F]{32,128}")
    private val namedDigest = Regex(
        // No upper bound on the capture: capping it at 128 silently
        // truncated an overlong sha512 to a trusted 128; capturing the
        // whole value lets the expected-length check below reject it.
        "\"?([A-Za-z][A-Za-z0-9_-]*)\"?\\s*[:=]\\s*\"?(?:0x)?([0-9a-fA-F]{32,})\"?"
    )

    fun hashesMatchWhenComparable(sourceHash: String?, destinationHash: String?): Boolean? {
        val source = normalizedHashMap(sourceHash)
        val destination = normalizedHashMap(destinationHash)
        if (source.isEmpty() || destination.isEmpty()) return null
        val common = source.keys.intersect(destination.keys)
        if (common.isEmpty()) return null
        return common.all { algorithm -> source[algorithm] == destination[algorithm] }
    }

    internal fun normalizedHashMap(value: String?): Map<String, String> {
        val raw = value?.trim()?.takeIf { it.isNotEmpty() && it != "null" && it != "{}" }
            ?: return emptyMap()
        val named = namedDigest.findAll(raw).mapNotNull { match ->
            val algorithm = canonicalAlgorithm(match.groupValues[1]) ?: return@mapNotNull null
            val digest = match.groupValues[2].lowercase(Locale.ROOT)
            // A digest whose length contradicts its named algorithm is
            // malformed metadata; ignoring it is safer than trusting it.
            if (expectedLength(algorithm)?.let { it != digest.length } == true) {
                null
            } else {
                algorithm to digest
            }
        }.toMap()
        if (named.isNotEmpty()) return named
        val bare = raw.removePrefix("0x").removePrefix("0X")
        if (hexDigest.matches(bare)) {
            val algorithm = algorithmForLength(bare.length) ?: return emptyMap()
            return mapOf(algorithm to bare.lowercase(Locale.ROOT))
        }
        return emptyMap()
    }

    private fun canonicalAlgorithm(name: String): String? =
        when (name.trim().lowercase(Locale.ROOT).replace("-", "").replace("_", "")) {
            "md5" -> "md5"
            "sha1" -> "sha1"
            "sha224" -> "sha224"
            "sha256" -> "sha256"
            "sha384" -> "sha384"
            "sha512" -> "sha512"
            else -> null
        }

    private fun expectedLength(algorithm: String): Int? = when (algorithm) {
        "md5" -> 32
        "sha1" -> 40
        "sha224" -> 56
        "sha256" -> 64
        "sha384" -> 96
        "sha512" -> 128
        else -> null
    }

    private fun algorithmForLength(length: Int): String? = when (length) {
        32 -> "md5"
        40 -> "sha1"
        56 -> "sha224"
        64 -> "sha256"
        96 -> "sha384"
        128 -> "sha512"
        else -> null
    }
}
