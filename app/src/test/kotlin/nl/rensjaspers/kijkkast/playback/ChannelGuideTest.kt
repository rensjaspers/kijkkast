package nl.rensjaspers.kijkkast.playback

import kotlinx.coroutines.test.runTest
import nl.rensjaspers.kijkkast.data.ChannelRepository
import nl.rensjaspers.kijkkast.data.PreferencesStorage
import nl.rensjaspers.kijkkast.domain.Channel
import nl.rensjaspers.kijkkast.domain.ChannelOverview
import nl.rensjaspers.kijkkast.domain.ChannelScheduler
import nl.rensjaspers.kijkkast.domain.EpisodeCursor
import nl.rensjaspers.kijkkast.domain.LibraryFixture
import nl.rensjaspers.kijkkast.domain.Lineup
import nl.rensjaspers.kijkkast.domain.TvSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class ChannelGuideTest {
    private val library = LibraryFixture()
        .addFolder("Kids", null).addFolder("Adults", null).addFolder("X", "Kids").addFolder("Y", "Kids")
        .addVideos("X", "X 1", "X 2", "X 3").addVideos("Y", "Y 1", "Y 2", "Y 3").addVideos("Adults", "A 1")
        .build()
    private val lineup = Lineup(emptyList(), listOf(Channel("kids", "Kids", listOf("Kids"))))
    private val repository = ChannelRepository(EmptyStorage()) { """{"groups":[],"channels":[{"id":"kids","name":"Kids","sources":["Kids"]}]}""" }
    private val guide = ChannelGuide(repository, ChannelOverview.create(library, lineup), ChannelScheduler(Random(5)))
    private val schedule: TvSchedule get() = repository.data.value!!.schedule

    @Test
    fun `videos that never start do not use up episodes`() = runTest {
        repository.refresh()
        val channel = guide.listOnAir().single()
        val first = guide.planTuneIn(channel)
        val second = guide.planNext(first.now, first)
        guide.planNext(second.now, second)
        assertEquals(TvSchedule(), schedule)
        assertEquals(setOf("X", "Y"), setOf(first.now.programme?.path, second.now.programme?.path).map { it?.substringAfter("/") }.toSet())
    }

    @Test
    fun `a broken episode is passed once another one plays`() = runTest {
        repository.refresh()
        val channel = guide.listOnAir().single()
        val broken = guide.planTuneIn(channel)
        val playing = guide.planNext(broken.now, broken)
        guide.commit(playing)
        assertEquals(playing.now.episode?.id, schedule.airings.getValue("kids").videoId)
        assertEquals(setOf(broken.now.episode?.id, playing.now.episode?.id), schedule.cursors.values.map { it.videoId }.toSet())
    }

    @Test
    fun `an opening video keeps what another television saved meanwhile`() = runTest {
        repository.refresh()
        val plan = guide.planTuneIn(guide.listOnAir().single())
        val elsewhere = EpisodeCursor("other", 7)
        repository.changeSchedule { it.copy(cursors = it.cursors + ("Elsewhere" to elsewhere)) }
        guide.commit(plan)
        assertEquals(elsewhere, schedule.cursors["Elsewhere"])
        assertEquals("kids", schedule.lastChannelId)
    }

    @Test
    fun `an opening video does not turn back a programme that went on elsewhere`() = runTest {
        repository.refresh()
        val plan = guide.planTuneIn(guide.listOnAir().single())
        val path = plan.schedule.cursors.keys.single()
        val later = EpisodeCursor("later", 2, airingNumber = 5)
        repository.changeSchedule { it.copy(cursors = mapOf(path to later)) }
        guide.commit(plan)
        assertEquals(later, schedule.cursors[path])
    }

    @Test
    fun `a television that finishes an older episode continues with the newer one`() = runTest {
        repository.refresh()
        val older = guide.planTuneIn(guide.listOnAir().single()).also(guide::commit).now
        val newer = guide.planNext(older, null).also(guide::commit).now
        guide.savePosition(newer, 90_000)
        guide.savePosition(older, 10_000)
        guide.finish(older)
        val next = guide.planNext(older, null).now
        assertEquals(newer.episode to 90_000L, next.episode to next.positionMs)
    }

    private class EmptyStorage : PreferencesStorage {
        override suspend fun load(): Map<String, String?> = emptyMap()

        override suspend fun update(change: (Map<String, String?>) -> Map<String, String>): Boolean {
            change(emptyMap())
            return false
        }
    }
}
