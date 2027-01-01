package nl.rensjaspers.kijkkast.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class PlaybackQueueTest {
    private val items = LibraryFixture().addFolder("a", null).addFolder("b", null).addVideos("a", "1", "2", "3", "4").addVideos("b", "x", "y").build().listChildren("a")
    private val random = Random(7)

    @Test
    fun `autoplay continues until the last video`() {
        val queue = PlaybackQueue.create(items, "3")!!
        val last = queue.continueAfterEnd(true)!!
        assertEquals("4", last.current.id)
        assertNull(last.continueAfterEnd(true))
    }

    @Test
    fun `stops after one video when autoplay is off`() {
        assertNull(PlaybackQueue.create(items, "1")!!.continueAfterEnd(false))
    }

    @Test
    fun `repeat one replays and still allows a manual next`() {
        val queue = PlaybackQueue.create(items, "1")!!.cycleRepeat().cycleRepeat()
        assertEquals("1", queue.continueAfterEnd(false)!!.current.id)
        assertEquals("2", queue.moveToNext()!!.current.id)
    }

    @Test
    fun `repeat all starts over even without autoplay`() {
        val queue = PlaybackQueue.create(items, "4")!!.cycleRepeat()
        assertEquals("1", queue.continueAfterEnd(false)!!.current.id)
    }

    @Test
    fun `shuffle plays everything once before a new round`() {
        var queue = PlaybackQueue.create(items, "2")!!.toggleShuffle(random)
        val played = mutableListOf(queue.current.id)
        while (queue.position < queue.order.lastIndex) {
            queue = queue.moveToNext()!!
            played += queue.current.id
        }
        assertEquals(setOf("1", "2", "3", "4"), played.toSet())
        assertEquals(4, played.size)
        assertNotEquals(queue.current, queue.cycleRepeat().moveToNext()!!.current)
    }

    @Test
    fun `turning shuffle off keeps the current video and restores the order`() {
        val shuffled = PlaybackQueue.create(items, "2")!!.toggleShuffle(random).moveToNext()!!
        val restored = shuffled.toggleShuffle(random)
        assertEquals(shuffled.current, restored.current)
        assertEquals(items, restored.order)
    }

    @Test
    fun `the announced video after a shuffled round is the one that plays`() {
        val last = PlaybackQueue.createShuffled(items, random)!!.cycleRepeat().moveTo(3)
        assertEquals(last.continueAfterEnd(false)!!.current, last.moveToNext()!!.current)
        assertNotEquals(last.current, last.moveToNext()!!.current)
    }

    @Test
    fun `a failed video is skipped when everything repeats`() {
        val queue = PlaybackQueue.create(items, "4")!!
        assertNull(queue.continueAfterFailure(false))
        assertEquals("1", queue.cycleRepeat().continueAfterFailure(false)!!.current.id)
    }

    @Test
    fun `nothing plays when the video is not in the list`() {
        assertNull(PlaybackQueue.create(items, "gone"))
        assertNull(PlaybackQueue.createShuffled(emptyList(), random))
    }
}
