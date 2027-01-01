package nl.rensjaspers.kijkkast.data

import java.net.URI
import java.net.URISyntaxException

class ServerUrlParser {
    fun parse(input: String): String? {
        val url = addDefaults(normalizeScheme(input.trim().trimEnd('/')))
        return url.takeIf(::isValid)
    }

    private fun normalizeScheme(address: String): String = SCHEME.replace(address) { it.value.lowercase() }

    private fun addDefaults(address: String): String {
        if (SCHEME.containsMatchIn(address)) {
            return address
        }
        if (PORT.containsMatchIn(address)) {
            return "http://$address"
        }
        return "http://$address:$DEFAULT_PORT"
    }

    private fun isValid(url: String): Boolean {
        try {
            val uri = URI(url)
            return uri.scheme in SUPPORTED_SCHEMES && uri.host != null && uri.userInfo == null && uri.port in VALID_PORTS
        } catch (_: URISyntaxException) {
            return false
        }
    }

    private companion object {
        const val DEFAULT_PORT = 8096
        val VALID_PORTS = -1..65_535
        val SUPPORTED_SCHEMES = setOf("http", "https")
        val SCHEME = Regex("^[A-Za-z][A-Za-z0-9+.-]*://")
        val PORT = Regex(":\\d+$")
    }
}
