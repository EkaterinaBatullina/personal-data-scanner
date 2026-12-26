package scanner.util.validator

import org.springframework.stereotype.Component
import java.net.URI

private val ACCEPTABLE_PROTOCOL_SET = setOf("http", "https")

@Component
class UrlValidator {

    fun validate(url: String): URI {
        val uri = parseUrl(url)

        validateProtocol(uri)
        validateHostPresence(uri)
        validateUserInfo(uri)

        return uri
    }

    private fun parseUrl(url: String): URI {
        return try {
            URI(url).normalize()
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid URL", e)
        }
    }

    private fun validateProtocol(uri: URI) {
        if (uri.scheme?.lowercase() !in ACCEPTABLE_PROTOCOL_SET) {
            throw IllegalArgumentException("Only HTTP and HTTPS are allowed")
        }
    }

    private fun validateHostPresence(uri: URI) {
        if (uri.host.isNullOrBlank()) {
            throw IllegalArgumentException("URL must contain a host")
        }
    }

    private fun validateUserInfo(uri: URI) {
        if (uri.userInfo != null) {
            throw IllegalArgumentException("Credentials in URL are not allowed")
        }
    }
}
