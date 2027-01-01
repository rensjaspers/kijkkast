package nl.rensjaspers.kijkkast.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgrammeGuideTest {
    @Test
    fun `videos with the same name in one folder are one programme`() {
        val items = listOf(
            MediaItem("films", null, "Films", "films", isFolder = true),
            MediaItem("kids", null, "Kids", "kids", isFolder = true),
            MediaItem("a", "films", "Vos", "vos", isFolder = false, runtimeMs = 600_000),
            MediaItem("b", "films", "Vos", "vos", isFolder = false, runtimeMs = 900_000),
            MediaItem("c", "kids", "Krab", "krab", isFolder = false, runtimeMs = 600_000),
        )
        val guide = ProgrammeGuide(Library(items), emptyList())
        assertEquals(listOf("Films/Vos", "Kids/Krab"), guide.programmes.map { it.path })
        assertEquals(listOf("a", "b"), guide.programmes.first().episodes.map { it.id })
        assertEquals(emptyList<Programme>(), guide.listFor(Channel("1", "Films", listOf("Films"), excluded = listOf("Films/Vos"))))
    }

    @Test
    fun `folders with the same name keep their seasons and episodes in order`() {
        val items = listOf(
            createFolder("kids", null, "Kids"),
            createFolder("films", null, "Films"),
            createVideo("x", "films", "Vos"),
            createFolder("first", "kids", "Krab"),
            createFolder("second", "kids", "Krab"),
            createFolder("season", "second", "Seizoen 1"),
            createVideo("s1", "season", "01 Strand"),
            createVideo("s2", "season", "02 Zee"),
            createVideo("1", "first", "01 Huis"),
            createVideo("3", "first", "03 Boot"),
            createVideo("2", "second", "02 Tuin"),
            createVideo("4", "second", "04 Markt"),
        )
        val programme = ProgrammeGuide(Library(items), emptyList()).programmes.single { it.path == "Kids/Krab" }
        assertEquals(listOf("s1", "s2", "1", "2", "3", "4"), programme.episodes.map { it.id })
    }

    @Test
    fun `a folder with one episode keeps its place among folders with the same name`() {
        val items = listOf(
            createFolder("kids", null, "Kids"),
            createFolder("films", null, "Films"),
            createVideo("x", "films", "Vos"),
            createFolder("first", "kids", "Krab"),
            createFolder("second", "kids", "Krab"),
            createFolder("third", "kids", "Krab"),
            createFolder("season", "third", "Seizoen 1"),
            createVideo("1", "first", "01 Huis"),
            createVideo("3", "first", "03 Boot"),
            createVideo("2", "second", "02 Tuin"),
            createVideo("s1", "season", "01 Strand"),
        )
        val programme = ProgrammeGuide(Library(items), emptyList()).programmes.single { it.path == "Kids/Krab" }
        assertEquals(listOf("s1", "1", "2", "3"), programme.episodes.map { it.id })
    }

    @Test
    fun `merged folders ignore their own sort names`() {
        val items = listOf(
            createFolder("kids", null, "Kids"),
            createFolder("films", null, "Films"),
            createVideo("x", "films", "Vos"),
            createFolder("first", "kids", "Krab").copy(sortName = "krab a"),
            createFolder("second", "kids", "Krab").copy(sortName = "krab b"),
            createVideo("1", "first", "01 Huis"),
            createVideo("3", "first", "03 Boot"),
            createVideo("2", "second", "02 Tuin"),
            createVideo("4", "second", "04 Markt"),
        )
        val programme = ProgrammeGuide(Library(items), emptyList()).programmes.single { it.path == "Kids/Krab" }
        assertEquals(listOf("1", "2", "3", "4"), programme.episodes.map { it.id })
    }

    @Test
    fun `a season with one episode airs before the next season`() {
        val items = listOf(
            createFolder("kids", null, "Kids"),
            createFolder("films", null, "Films"),
            createVideo("x", "films", "Vos"),
            createFolder("krab", "kids", "Krab"),
            createFolder("s2", "krab", "Seizoen 2"),
            createFolder("s1", "krab", "Seizoen 1"),
            createVideo("s2e1", "s2", "01 Zee"),
            createVideo("s2e2", "s2", "02 Strand"),
            createVideo("s1e1", "s1", "01 Huis"),
        )
        val library = Library(items)
        val programme = ProgrammeGuide(library, emptyList()).programmes.single { it.path == "Kids/Krab" }
        assertEquals(listOf("s1e1", "s2e1", "s2e2"), programme.episodes.map { it.id })
        assertEquals(listOf("s1e1", "s2"), library.listChildren("krab").map { it.id })
    }

    @Test
    fun `merged groups keep order when one of them has a single video`() {
        val items = listOf(
            createFolder("kids", null, "Kids"),
            createFolder("films", null, "Films"),
            createVideo("x", "films", "Vos"),
            createVideo("y", "kids", "Beer"),
            createFolder("group 1", "kids", "Cartoons"),
            createFolder("group 2", "kids", "Cartoons"),
            createFolder("krab 1", "group 1", "Krab"),
            createFolder("krab 2", "group 2", "Krab"),
            createVideo("1", "krab 1", "01 Huis"),
            createVideo("3", "krab 1", "03 Boot"),
            createVideo("2", "krab 2", "02 Tuin"),
        )
        val programme = ProgrammeGuide(Library(items), listOf("Kids/Cartoons")).programmes.single { it.path == "Kids/Cartoons/Krab" }
        assertEquals(listOf("1", "2", "3"), programme.episodes.map { it.id })
    }

    @Test
    fun `a programme stays excluded when it is the only one left in its group`() {
        val channel = Channel("1", "Cartoons", listOf("Kids/Cartoons"), excluded = listOf("Kids/Cartoons/Krab"))
        val items = listOf(
            createFolder("kids", null, "Kids"),
            createFolder("films", null, "Films"),
            createVideo("x", "films", "Vos"),
            createVideo("y", "kids", "Beer"),
            createFolder("cartoons", "kids", "Cartoons"),
            createFolder("krab", "cartoons", "Krab"),
            createVideo("file-1", "krab", "file-1"),
        )
        val alone = ProgrammeGuide(Library(items), listOf("Kids/Cartoons"))
        val joined = ProgrammeGuide(Library(items + createVideo("mol", "cartoons", "Mol")), listOf("Kids/Cartoons"))
        assertEquals(emptyList<String>(), alone.listFor(channel).map { it.path })
        assertEquals(listOf("Kids/Cartoons/Krab"), alone.listFor(channel.copy(excluded = emptyList())).map { it.path })
        assertEquals(listOf("Kids/Cartoons/Mol"), joined.listFor(channel).map { it.path })
    }

    private fun createFolder(id: String, parentId: String?, name: String) = MediaItem(id, parentId, name, name.lowercase(), isFolder = true)

    private fun createVideo(id: String, parentId: String, name: String) = MediaItem(id, parentId, name, name.lowercase(), isFolder = false, runtimeMs = 600_000)
}
