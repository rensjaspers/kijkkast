package nl.rensjaspers.kijkkast.ui.browse

import org.junit.Assert.assertEquals
import org.junit.Test

class ItemGridTest {
    private val grid = ItemGrid(itemCount = 10, rowSize = 4)

    @Test
    fun `keeps the column when moving to another row`() {
        assertEquals(5, grid.moveRows(1, 1))
        assertEquals(1, grid.moveRows(5, -1))
    }

    @Test
    fun `goes to the last item when the next row is shorter`() {
        assertEquals(9, grid.moveRows(7, 1))
    }

    @Test
    fun `stays in place on the last row`() {
        assertEquals(8, grid.moveRows(8, 1))
        assertEquals(8, grid.moveRows(0, 4))
    }
}
