package com.samavod.vod

import java.net.URI
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

object AccountTokenKey {
    private const val HEX_DIGITS = "0123456789abcdef"

    fun current(url: String): String {
        val normalized = normalize(url)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(StandardCharsets.UTF_8))
        // Same lowercase two-digit hex per byte as "%02x".format(byte)
        // (negative bytes render as their unsigned value), without building
        // a Formatter and a joined string for each of the 32 digest bytes.
        // current() runs once per account row whenever accounts are listed.
        val key = StringBuilder("openlist_v2_".length + digest.size * 2)
        key.append("openlist_v2_")
        for (byte in digest) {
            val value = byte.toInt() and 0xFF
            key.append(HEX_DIGITS[value ushr 4])
            key.append(HEX_DIGITS[value and 0x0F])
        }
        return key.toString()
    }

    fun legacy(url: String): String = "openlist_${url.trim().hashCode()}"

    internal fun normalize(url: String): String {
        val trimmed = url.trim().trimEnd('/')
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return trimmed
        }
        val scheme = uri.scheme?.lowercase() ?: return trimmed
        val host = uri.host?.lowercase() ?: return trimmed
        val defaultPort = when (scheme) {
            "https" -> 443
            "http" -> 80
            else -> -1
        }
        val portPart = if (uri.port == -1 || uri.port == defaultPort) "" else ":${uri.port}"
        val userInfoPart = uri.rawUserInfo?.let { "$it@" }.orEmpty()
        val pathPart = uri.rawPath.orEmpty().trimEnd('/')
        val queryPart = uri.rawQuery?.let { "?$it" }.orEmpty()
        val fragmentPart = uri.rawFragment?.let { "#$it" }.orEmpty()
        return "$scheme://$userInfoPart$host$portPart$pathPart$queryPart$fragmentPart"
    }
}
