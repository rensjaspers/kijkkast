package nl.rensjaspers.kijkkast.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectionPaceTest {
    @Test
    fun `only quickly repeated changes are rapid`() {
        val pace = SelectionPace()
        assertEquals(listOf(false, false, true, true, false), listOf(0L, 500L, 620L, 665L, 2_000L).map(pace::isRapid))
    }
}
