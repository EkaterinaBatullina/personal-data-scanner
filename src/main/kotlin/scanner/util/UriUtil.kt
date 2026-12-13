package scanner.util

import java.net.URI

private const val HTTP_PROTOCOL = "http"
private const val HTTPS_PROTOCOL = "https"
private val ACCEPTABLE_PROTOCOLS = setOf(HTTP_PROTOCOL, HTTPS_PROTOCOL)
private const val UNASSIGNED_PORT = -1
private const val HTTPS_PORT = 443
private const val HTTP_PORT = 80

fun URI.isInternalLink(startUri: URI): Boolean {
    return scheme.equals(startUri.scheme, ignoreCase = true) &&
            this.scheme?.lowercase() in ACCEPTABLE_PROTOCOLS &&
            this.host.equals(startUri.host, ignoreCase = true) &&
            this.effectivePort() == startUri.effectivePort() &&
            this.userInfo == null
}

fun URI.effectivePort(): Int {
    return when {
        this.port != UNASSIGNED_PORT -> this.port
        this.scheme.equals(HTTPS_PROTOCOL, ignoreCase = true) -> HTTPS_PORT
        else -> HTTP_PORT
    }
}
