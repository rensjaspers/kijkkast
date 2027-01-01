package nl.rensjaspers.kijkkast.ui.start

import nl.rensjaspers.kijkkast.domain.MediaItem
import org.junit.Assert.assertEquals
import org.junit.Test

class StartStateTest {
    private val state = StartState().replaceRows(listOf(createRow("resume", "a", "b", "c"), createRow("added", "b", "d")))

    @Test
    fun `selects the last played video in the current row`() {
        assertEquals("c", state.selectItem("c").selectedTile?.id)
        assertEquals("a", state.selectItem("d").selectedTile?.id)
    }

    @Test
    fun `keeps the place when the selected tile disappears`() {
        val changed = state.selectItem("b").replaceRows(listOf(createRow("resume", "a", "c")))
        assertEquals("c", changed.selectedTile?.id)
    }

    private fun createRow(id: String, vararg tiles: String) = StartRow(id, id, tiles.map(::createTile))

    private fun createTile(id: String) = StartTile.ItemTile(MediaItem(id, null, id, id, isFolder = false), null, "", 1)
}
