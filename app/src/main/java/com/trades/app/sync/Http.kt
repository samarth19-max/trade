package com.trades.app.sync

import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit

/**
 * Small HTTP helper shared by the fetchers.
 *
 * Every request is validated before it is sent: only http/https URLs are
 * allowed and hosts that resolve to loopback, private, link-local or reserved
 * addresses are refused, so a bad symbol or a tampered config can never make
 * the app talk to a local service.
 */
object Http {

    /** Hosts the app is allowed to talk to. */
    private val allowedHosts = setOf("query1.finance.yahoo.com", "query2.finance.yahoo.com")

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    /** Returns the parsed URL when it is safe to request, otherwise null. */
    fun safeUrl(raw: String): String? {
        val uri = runCatching { URI(raw) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase() ?: return null
        if (host !in allowedHosts) return null
        val addresses = runCatching { InetAddress.getAllByName(host) }.getOrNull() ?: return null
        if (addresses.any { isRestricted(it) }) return null
        return raw
    }

    private fun isRestricted(address: InetAddress): Boolean =
        address.isLoopbackAddress ||
            address.isAnyLocalAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress

    /** GETs [url] when it passes [safeUrl]; returns the body or null. */
    fun get(url: String, userAgent: String = BROWSER_UA): String? {
        val checked = safeUrl(url) ?: return null
        val request = Request.Builder().url(checked).header("User-Agent", userAgent).build()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        }.getOrNull()
    }

    const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"
}
