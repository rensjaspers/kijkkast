package nl.rensjaspers.kijkkast.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class EpisodeListTest {
    @Test
    fun `drops a second copy of the same episode`() {
        val names = listOf("02. De Kleine Heks", "03. De Vos", "David 02 De Kleine Heks", "David De Vos")
        assertEquals(listOf("02. De Kleine Heks", "03. De Vos"), removeDuplicates("David", names))
    }

    @Test
    fun `keeps numbered episodes that share one title`() {
        val names = listOf("Tik 1 Animation show", "Tik 2 Animation show", "Tik aflevering 3", "Tik aflevering 4")
        assertEquals(names, removeDuplicates("Tik", names))
    }

    @Test
    fun `keeps episodes with the same name in different seasons`() {
        val episodes = listOf("season 1", "season 2").map { MediaItem("$it race", it, "01. De race", "race", isFolder = false) }
        assertEquals(episodes, EpisodeList().removeDuplicates("Krab", episodes))
    }

    private fun removeDuplicates(programme: String, names: List<String>): List<String> {
        val episodes = names.map { MediaItem(it, null, it, it, isFolder = false) }
        return EpisodeList().removeDuplicates(programme, episodes).map { it.name }
    }
}
