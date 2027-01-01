package nl.rensjaspers.kijkkast.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatterTest {
    private val formatter = DurationFormatter()

    @Test
    fun `describes lengths without empty parts`() {
        assertEquals("", formatter.formatLength(0))
        assertEquals("45 sec", formatter.formatLength(45_000))
        assertEquals("1 min", formatter.formatLength(60_000))
        assertEquals("1 u", formatter.formatLength(3_600_000))
        assertEquals("1 u 30 min", formatter.formatLength(5_400_000))
    }
}
