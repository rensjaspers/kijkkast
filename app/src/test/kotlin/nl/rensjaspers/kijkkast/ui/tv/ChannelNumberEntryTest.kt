package nl.rensjaspers.kijkkast.ui.tv

import nl.rensjaspers.kijkkast.domain.Channel
import nl.rensjaspers.kijkkast.domain.OnAirChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelNumberEntryTest {
    private val channels = (1..12).map { OnAirChannel(it, Channel("$it", "$it", emptyList()), emptyList()) }

    @Test
    fun `waits for a second digit only when it can follow`() {
        assertFalse(ChannelNumberEntry().add(1).isComplete(channels))
        assertTrue(ChannelNumberEntry().add(2).isComplete(channels))
        assertTrue(ChannelNumberEntry().add(1).add(2).isComplete(channels))
    }

    @Test
    fun `finds the typed channel`() {
        assertEquals(12, ChannelNumberEntry().add(1).add(2).find(channels)?.number)
        assertNull(ChannelNumberEntry().add(4).add(2).find(channels))
    }
}
