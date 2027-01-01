package nl.rensjaspers.kijkkast.ui.browse

import nl.rensjaspers.kijkkast.domain.LibraryFixture
import nl.rensjaspers.kijkkast.domain.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderTrailTest {
    private val library = LibraryFixture()
        .addFolder("series", null).addFolder("films", null).addFolder("bear", "series").addFolder("cat", "series")
        .addVideos("bear", "b1", "b2").addVideos("cat", "c1", "c2").addVideos("films", "f1", "f2").build()

    @Test
    fun `opening a deep folder shows every level above it`() {
        val columns = FolderTrail().openPath(library, library.find("cat")!!).buildColumns(library, SortOrder.entries.first())
        assertEquals(listOf(null, "series", "cat"), columns.map { it.folder?.id })
        assertEquals("cat", columns[1].selectedItem?.id)
    }

    @Test
    fun `remembers the selection when returning to a folder`() {
        val bear = library.find("bear")!!
        val trail = FolderTrail().openPath(library, bear).select("b2").leave().enter(bear)
        assertEquals("b2", trail.buildColumns(library, SortOrder.entries.first()).last().selectedItem?.id)
    }

    @Test
    fun `falls back to the deepest folder that still exists`() {
        val smaller = LibraryFixture().addFolder("series", null).addFolder("films", null).addVideos("series", "s1", "s2").addVideos("films", "f1", "f2").build()
        val trail = FolderTrail().openPath(library, library.find("cat")!!).keepExisting(smaller)
        assertEquals(listOf(null, "series"), trail.folderIds)
    }

    @Test
    fun `shows the folder of a video from somewhere else`() {
        val trail = FolderTrail().showVideo(library, library.find("c2")!!)
        assertEquals(listOf(null, "series", "cat"), trail.folderIds)
        assertEquals("c2", trail.buildColumns(library, SortOrder.entries.first()).last().selectedItem?.id)
    }
}
