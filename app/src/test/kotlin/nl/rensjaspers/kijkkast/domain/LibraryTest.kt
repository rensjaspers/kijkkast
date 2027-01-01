package nl.rensjaspers.kijkkast.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Test

class LibraryTest {
    private val library = LibraryFixture()
        .addFolder("media", null)
        .addFolder("Kids", "media")
        .addFolder("Films", "media")
        .addFolder("Empty", "media")
        .addFolder("Krab", "Kids")
        .addFolder("07. Los", "Kids")
        .addVideos("Krab", "Krab 10", "Krab 2", "Krab 1")
        .addVideos("07. Los", "file-2101")
        .addVideos("Films", "Vos", "Badkuip")
        .build()

    @Test
    fun `skips wrapper folders and hides empty ones`() {
        assertEquals(listOf("Films", "Kids"), library.topLevel.map { it.name })
        assertNull(library.find("Empty"))
    }

    @Test
    fun `orders numbered videos naturally`() {
        assertEquals(listOf("Krab 1", "Krab 2", "Krab 10"), library.listChildren("Krab").map { it.name })
    }

    @Test
    fun `shows a folder with one video as that video`() {
        val single = library.listChildren("Kids").single { !it.isFolder }
        assertEquals("07. Los", single.name)
        assertEquals("file-2101", single.id)
    }

    @Test
    fun `builds the path from the visible folders`() {
        assertEquals("Kids/Krab/Krab 2", library.buildPath(library.find("Krab 2")!!))
    }

    @Test
    fun `updates progress without losing the single video name`() {
        val updated = library.copyWithWatchState("file-2101", WatchState(positionMs = 5_000))
        assertEquals(5_000, updated.find("file-2101")!!.watch.positionMs)
        assertEquals("07. Los", updated.find("file-2101")!!.name)
    }

    @Test
    fun `a folder with a downloaded poster inside shows a video instead of its own image`() {
        val items = listOf(
            MediaItem("films", null, "Films", "films", isFolder = true, imageTag = "collage"),
            MediaItem("other", null, "Other", "other", isFolder = true, imageTag = "own"),
            MediaItem("a", "films", "A", "a", isFolder = false, hasDownloadedImage = true),
            MediaItem("b", "films", "B", "b", isFolder = false, imageTag = "frame"),
            MediaItem("c", "other", "C", "c", isFolder = false),
            MediaItem("d", "other", "D", "d", isFolder = false),
        )
        val shown = Library(items)
        assertEquals("b", shown.findArtwork(shown.find("films")!!)!!.id)
        assertEquals("other", shown.findArtwork(shown.find("other")!!)!!.id)
        assertEquals("a", shown.findArtwork(shown.find("a")!!)!!.id)
    }

    @Test
    fun `a downloaded series poster is not trusted in any folder above it`() {
        val items = listOf(
            MediaItem("kids", null, "Kids", "kids", isFolder = true, imageTag = "collage"),
            MediaItem("films", null, "Films", "films", isFolder = true, imageTag = "own"),
            MediaItem("shows", "kids", "Shows", "shows", isFolder = true, imageTag = "collage"),
            MediaItem("series", "shows", "Series", "series", isFolder = true, hasDownloadedImage = true),
            MediaItem("episode", "series", "Episode", "episode", isFolder = false, imageTag = "frame"),
            MediaItem("sequel", "series", "Sequel", "sequel", isFolder = false, imageTag = "frame"),
            MediaItem("second", "shows", "Second", "second", isFolder = false, imageTag = "frame"),
            MediaItem("film", "films", "Film", "film", isFolder = false, imageTag = "frame"),
            MediaItem("other", "films", "Other", "other", isFolder = false, imageTag = "frame"),
            MediaItem("clip", "kids", "Clip", "clip", isFolder = false, imageTag = "frame"),
        )
        val shown = Library(items)
        assertEquals("episode", shown.findArtwork(shown.find("kids")!!)!!.id)
        assertEquals("episode", shown.findArtwork(shown.find("shows")!!)!!.id)
        assertEquals("films", shown.findArtwork(shown.find("films")!!)!!.id)
    }

    @Test
    fun `keeps a category with one video apart from the other categories`() {
        val categories = LibraryFixture().addFolder("Kids", null).addFolder("Films", null).addVideos("Kids", "Krab").addVideos("Films", "Vos").build()
        assertEquals(listOf("Films", "Kids"), categories.topLevel.map { it.name })
        assertEquals(listOf("Krab"), categories.listChildren("Kids").map { it.name })
        assertEquals(listOf("Films/Vos", "Kids/Krab"), ProgrammeGuide(categories, emptyList()).programmes.map { it.path })
    }

    @Test
    fun `finds words in any order and shows folders first`() {
        val results = LibrarySearcher(library).search("krab")
        assertEquals("Krab", results.first().name)
        assertEquals(listOf("Krab 2"), LibrarySearcher(library).search("2 kids krab").map { it.name })
    }

    @Test
    fun `folders that contain each other are left out`() {
        val items = listOf(
            MediaItem("a", "b", "a", "a", isFolder = true),
            MediaItem("b", "a", "b", "b", isFolder = true),
            MediaItem("lost", "a", "lost", "lost", isFolder = false, hasDownloadedImage = true),
            MediaItem("v", null, "v", "v", isFolder = false),
        )
        assertEquals(listOf("v"), Library(items).videos.map { it.id })
    }

    @Test
    fun `the structure stays the same while watching`() {
        val library = LibraryFixture().addVideos(null, "A", "B").build()
        val watched = library.copyWithWatchState("A", WatchState(positionMs = 5))
        assertSame(library.structure, watched.structure)
        assertEquals(5L, watched.find("A")?.watch?.positionMs)
        assertFalse(watched.hasSameItems(library.videos))
    }

    @Test
    fun `a changed watch state gives the same library as loading everything again`() {
        val items = listOf(
            MediaItem("films", null, "Films", "films", isFolder = true),
            MediaItem("single", "films", "Vos", "vos", isFolder = true),
            MediaItem("inside", "single", "vos-1080p", "vos", isFolder = false),
            MediaItem("series", "films", "Krab", "krab", isFolder = true),
            MediaItem("s1", "series", "1", "1", isFolder = false),
            MediaItem("loose", null, "Los", "los", isFolder = false),
        )
        val watch = WatchState(positionMs = 5)
        listOf("inside", "s1", "loose").forEach { id ->
            val expected = Library(items.map { item -> if (item.id == id) item.copy(watch = watch) else item })
            assertEquals(describe(expected), describe(Library(items).copyWithWatchState(id, watch)))
        }
    }

    private fun describe(library: Library) = listOf(
        library.topLevel,
        library.videos,
        library.folders,
        library.folders.map { library.listChildren(it.id) to library.listVideosUnder(it) },
        library.videos.map { library.find(it.id) to library.findVideoInsideFolder(it) },
    )
}
