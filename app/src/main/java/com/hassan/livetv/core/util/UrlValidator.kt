package com.hassan.livetv.core.util

object UrlValidator {

    private val allowedHosts = setOf(
        "dodear.com",
        "www.dodear.com",
        "files.dodear.com",
        "192.168.28.72",
        "192.168.28.73",
    )

    fun isValidStreamUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            val parsed = java.net.URL(url)
            val scheme = parsed.protocol
            val host = parsed.host
            (scheme == "http" || scheme == "https") &&
                host.isNotBlank() &&
                url.endsWith(".m3u8", ignoreCase = true) &&
                isAllowedHost(host)
        } catch (_: Exception) {
            false
        }
    }

    fun isValidCatalogueUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            val parsed = java.net.URL(url)
            isAllowedHost(parsed.host)
        } catch (_: Exception) {
            false
        }
    }

    fun isValidImageUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            val parsed = java.net.URL(url)
            isAllowedHost(parsed.host)
        } catch (_: Exception) {
            false
        }
    }

    private fun isAllowedHost(host: String): Boolean {
        return allowedHosts.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
    }
}
