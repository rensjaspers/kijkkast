package nl.rensjaspers.kijkkast.ui.player

import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.domain.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextUpFinderTest {
    private val items = listOf("a", "b").map { MediaItem(it, null, it, it, isFolder = false) }
    private val queue = PlaybackQueue.create(items, "a")!!
    private val finder = NextUpFinder()

    @Test
    fun `follows the queue and autoplay`() {
        assertEquals("b", finder.find(queue, isAutoplayOn = true)?.id)
        assertNull(finder.find(queue, isAutoplayOn = false))
        assertNull(finder.find(queue.moveTo(1), isAutoplayOn = true))
        assertNull(finder.find(queue.copy(repeat = RepeatMode.ONE), isAutoplayOn = true))
        assertEquals("a", finder.find(queue.moveTo(1).copy(repeat = RepeatMode.ALL), isAutoplayOn = false)?.id)
    }
}
