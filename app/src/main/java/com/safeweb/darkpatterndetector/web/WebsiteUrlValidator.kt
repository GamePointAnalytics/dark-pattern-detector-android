package com.safeweb.darkpatterndetector.web

import java.net.URI

object WebsiteUrlValidator {
    fun normalize(input: String): String? {
        val value = input.trim()
        val uri = try {
            URI(value)
        } catch (_: Exception) {
            return null
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (uri.host.isNullOrBlank() || uri.userInfo != null) return null
        return URI(
            "https",
            null,
            uri.host.lowercase(),
            uri.port,
            uri.rawPath.ifEmpty { "/" },
            uri.rawQuery,
            null
        ).toASCIIString()
    }

    fun isSameSite(url: String, initialUrl: String): Boolean {
        val host = runCatching { URI(url).host }.getOrNull() ?: return false
        val initialHost = runCatching { URI(initialUrl).host }.getOrNull() ?: return false
        return host.removePrefix("www.").equals(
            initialHost.removePrefix("www."),
            ignoreCase = true
        ) && runCatching { URI(url).scheme.equals("https", ignoreCase = true) }.getOrDefault(false)
    }
}
