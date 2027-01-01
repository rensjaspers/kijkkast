package nl.rensjaspers.kijkkast.domain

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LeftPlaybackTest {
    private val library = createLibrary("1", "2", "3", "4")
    private val shuffled = PlaybackQueue.createShuffled(library.listChildren("a"), Random(7))!!.cycleRepeat().moveTo(2)

    @Test
    fun `a shuffled queue comes back exactly as it was left`() {
        val left: LeftPlayback = LeftPlayback.Video(5, shuffled.createSnapshot(), 630_000, isFromFolders = true)
        val stored = Json.decodeFromString<LeftPlayback>(Json.encodeToString(left)) as LeftPlayback.Video
        assertEquals(630_000, stored.positionMs)
        assertEquals(shuffled, PlaybackQueue.restore(stored.queue, library))
    }

    @Test
    fun `videos that disappeared are left out`() {
        val queue = PlaybackQueue.create(library.listChildren("a"), "3")!!
        val restored = PlaybackQueue.restore(queue.createSnapshot(), createLibrary("2", "3"))!!
        assertEquals("3", restored.current.id)
        assertEquals(listOf("2", "3"), restored.order.map { it.id })
    }

    @Test
    fun `nothing comes back when the video itself disappeared`() {
        val queue = PlaybackQueue.create(library.listChildren("a"), "3")!!
        assertNull(PlaybackQueue.restore(queue.createSnapshot(), createLibrary("1", "2")))
    }

    @Test
    fun `only a recent visit is continued`() {
        val left = LeftPlayback.Tv(1_000, "kids")
        assertTrue(left.isRecent(1_000 + LeftPlayback.MAX_AGE_MS))
        assertFalse(left.isRecent(1_001 + LeftPlayback.MAX_AGE_MS))
        assertFalse(left.isRecent(0))
    }

    private fun createLibrary(vararg names: String): Library = LibraryFixture().addFolder("a", null).addFolder("b", null).addVideos("a", *names).addVideos("b", "x").build()
}
