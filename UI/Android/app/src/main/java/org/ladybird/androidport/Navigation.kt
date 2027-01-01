package org.ladybird.androidport

import java.net.IDN
import java.net.URI
import java.net.URLEncoder

internal fun isHttps(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() &&
        uri.rawUserInfo == null && uri.port in -1..65535 && uri.port != 0
}

internal fun destination(input: String): String? {
    val value = input.trim()
    if (value.isEmpty()) return null
    val explicit = value.startsWith("https://", true) || value.startsWith("http://", true)
    val tail = if (explicit) value.substringAfter("://") else value
    val host = tail.takeWhile { it !in "/:?#" }
    if (explicit || ('.' in host && value.none { it.isWhitespace() })) {
        val ascii = runCatching { IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES) }.getOrNull() ?: return null
        val url = "https://" + ascii + tail.drop(host.length)
        return url.takeIf(::isHttps)
    }
    if (Regex("^[A-Za-z][A-Za-z0-9+.-]*:").containsMatchIn(value)) return null
    return "https://duckduckgo.com/?q=" + URLEncoder.encode(value, "UTF-8")
}
