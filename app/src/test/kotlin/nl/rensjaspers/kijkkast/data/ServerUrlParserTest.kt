package nl.rensjaspers.kijkkast.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ServerUrlParserTest {
    private val parser = ServerUrlParser()

    @Test
    fun `completes a short address`() {
        assertEquals("http://server:8096", parser.parse(" server "))
        assertEquals("http://server:80", parser.parse("server:80/"))
        assertEquals("https://media.example/jellyfin", parser.parse("https://media.example/jellyfin/"))
    }

    @Test
    fun `keeps a secure address secure however it is typed`() {
        assertEquals("https://media.example", parser.parse("HTTPS://media.example"))
        assertEquals("http://server:80", parser.parse("Http://server:80"))
    }

    @Test
    fun `refuses an address that cannot work`() {
        listOf("", "http://", "my server", "server:99999", "server:0", "ftp://server", "http://name:secret@server").forEach { assertNull(it, parser.parse(it)) }
    }
}
