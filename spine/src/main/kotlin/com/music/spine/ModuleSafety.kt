package com.music.spine

import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.UnknownHostException

/**
 * Turns a Kotlin string into a JavaScript string literal, escaping U+2028/U+2029
 * which are legal in JSON strings but act as line terminators in JS source.
 */
internal object JsLiteral {
    private val json = Json

    fun encode(value: String): String = json
        .encodeToString(String.serializer(), value)
        .replace("\u2028", "\\u2028")
        .replace("\u2029", "\\u2029")
}

/** Reads at most [maxBytes] from an untrusted HTTP response body. */
internal fun readBounded(input: InputStream, maxBytes: Long): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0L
    while (true) {
        val read = input.read(buffer)
        if (read < 0) break
        total += read
        if (total > maxBytes) throw IOException("Response exceeded the $maxBytes byte limit")
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}

/** Safely resolves [target] against [base] without throwing on malformed input. */
internal fun safeResolveUrl(base: String, target: String): String {
    val trimmed = target.trim()
    if (trimmed.isEmpty()) return base
    if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        return trimmed
    }
    return runCatching {
        URI(base).resolve(trimmed).toString()
    }.getOrElse {
        if (base.isEmpty()) trimmed
        else if (trimmed.startsWith("/")) {
            val scheme = base.substringBefore("://", "https")
            val host = base.substringAfter("://", base).substringBefore("/")
            "$scheme://$host$trimmed"
        } else {
            base.trimEnd('/') + "/" + trimmed
        }
    }
}

/** Network and resource safety policy for untrusted module JavaScript. */
internal object ModuleSandboxPolicy {
    const val MAX_RESPONSE_BYTES = 8L * 1024 * 1024
    const val MAX_MODULE_BYTES = 2L * 1024 * 1024
    const val MAX_INDEX_BYTES = 4L * 1024 * 1024
    const val MAX_REDIRECTS = 3

    private val IPV4_LITERAL = Regex("""\d{1,3}(\.\d{1,3}){3}""")

    fun ipLiteral(host: String): InetAddress? {
        val h = host.removePrefix("[").removeSuffix("]")
        val looksLiteral = ':' in h || IPV4_LITERAL.matches(h)
        if (!looksLiteral) return null
        return runCatching { InetAddress.getByName(h) }.getOrNull()
    }

    fun isPrivateAddress(address: InetAddress): Boolean {
        if (address.isLoopbackAddress || address.isAnyLocalAddress || address.isLinkLocalAddress) return true
        if (address.isSiteLocalAddress) return true
        val bytes = address.address
        return when (address) {
            is Inet4Address -> {
                val first = bytes[0].toInt() and 0xff
                val second = bytes[1].toInt() and 0xff
                (first == 100 && second in 64..127) || first == 0
            }
            is Inet6Address -> (bytes[0].toInt() and 0xfe) == 0xfc
            else -> false
        }
    }

    fun isLinkLocalAddress(address: InetAddress): Boolean = address.isLinkLocalAddress

    fun isLocalOrPrivateHost(host: String): Boolean {
        val h = host.lowercase().removePrefix("[").removeSuffix("]")
        if (h == "localhost" || h.endsWith(".localhost")) return true
        return ipLiteral(h)?.let(::isPrivateAddress) ?: false
    }

    fun isLinkLocal(host: String): Boolean = ipLiteral(host)?.let(::isLinkLocalAddress) ?: false

    fun allowsDestination(targetUrl: String, fetchBase: String): Boolean {
        val target = targetUrl.toHttpUrlOrNull() ?: return false
        if (target.scheme != "http" && target.scheme != "https") return false
        if (target.host.isBlank()) return false
        if (isLinkLocal(target.host)) return false
        if (target.scheme == "http" && !isLocalOrPrivateHost(target.host)) return false
        if (!isLocalOrPrivateHost(target.host)) return true
        val base = fetchBase.toHttpUrlOrNull() ?: return false
        return target.host.equals(base.host, ignoreCase = true) || isLocalOrPrivateHost(base.host)
    }

    fun headersForRedirect(
        fromUrl: String,
        toUrl: String,
        headers: Map<String, String>,
    ): Map<String, String> {
        val fromHost = fromUrl.toHttpUrlOrNull()?.host
        val toHost = toUrl.toHttpUrlOrNull()?.host
        if (fromHost != null && toHost != null && fromHost.equals(toHost, ignoreCase = true)) {
            return headers
        }
        return headers.filterKeys { it.equals("User-Agent", ignoreCase = true) }
    }

    fun baseAllowsPrivate(fetchBase: String): Boolean =
        fetchBase.toHttpUrlOrNull()?.host?.let(::isLocalOrPrivateHost) == true

    fun allowsModuleDownload(url: String): Boolean {
        val parsed = url.toHttpUrlOrNull() ?: return false
        return parsed.scheme == "https" || isLocalOrPrivateHost(parsed.host)
    }
}

/** DNS resolver blocking link-local addresses and preventing SSRF via DNS rebinding. */
internal class SandboxDns(
    private val allowPrivate: Boolean,
    private val system: Dns = Dns.SYSTEM,
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val addresses = system.lookup(hostname)
        if (addresses.any(ModuleSandboxPolicy::isLinkLocalAddress)) {
            throw UnknownHostException("Module network destination is not permitted")
        }
        if (allowPrivate || addresses.none(ModuleSandboxPolicy::isPrivateAddress)) return addresses
        throw UnknownHostException("Module network destination is not permitted")
    }
}
