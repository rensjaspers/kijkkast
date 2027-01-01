package nl.rensjaspers.kijkkast.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ItemSorterTest {
    private val library = LibraryFixture()
        .addFolder("Kids", null)
        .addFolder("Films", null)
        .addVideos("Films", "Vos", "Badkuip")
        .addFolder("Krab", "Kids")
        .addFolder("Season 1", "Krab")
        .addFolder("Season 2", "Krab")
        .addFolder("Season 3", "Krab")
        .addVideos("Season 1", "s1e1")
        .addVideos("Season 2", "s2e1", "s2e2")
        .addVideos("Season 3", "s3e1")
        .addVideos("Krab", "trailer")
        .build()
    private val sorter = ItemSorter(library)

    @Test
    fun `a season with one episode continues with the next season`() {
        assertEquals(listOf("s1e1", "s2e1", "s2e2", "s3e1", "trailer"), listAround("s1e1", SortOrder.IN_ORDER))
    }

    @Test
    fun `a season with one episode stays with the other seasons in every order`() {
        val everything = setOf("s1e1", "s2e1", "s2e2", "s3e1", "trailer")
        SortOrder.entries.forEach { assertEquals(everything, listAround("s1e1", it).toSet()) }
    }

    @Test
    fun `a loose video continues with the other loose videos`() {
        assertEquals(listOf("Badkuip", "Vos"), listAround("Badkuip", SortOrder.IN_ORDER))
        assertEquals(listOf("s2e1", "s2e2"), listAround("s2e1", SortOrder.IN_ORDER))
    }

    private fun listAround(id: String, order: SortOrder): List<String> = sorter.listVideosAround(library.find(id)!!, order).map { it.id }
}
