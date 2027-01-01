package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.test.runTest
import nl.rensjaspers.kijkkast.domain.MediaItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemPagerTest {
    @Test
    fun `loads every page once`() = runTest {
        assertEquals(listOf("a", "b", "c"), load { start -> listOf("a", "b", "c").drop(start).take(2) })
    }

    @Test
    fun `overlapping pages give every item once`() = runTest {
        val pages = mapOf(0 to listOf("a", "b"), 2 to listOf("b", "c"), 4 to listOf("d"))
        assertEquals(listOf("a", "b", "c", "d"), load { pages.getValue(it) })
    }

    @Test
    fun `a server that repeats itself does not keep the app busy`() = runTest {
        assertEquals(listOf("a", "b"), load { listOf("a", "b") })
    }

    private suspend fun load(listIds: (Int) -> List<String>): List<String> {
        return ItemPager(2) { start -> listIds(start).map { MediaItem(it, null, it, it, isFolder = false) } }.loadAll().map { it.id }
    }
}
