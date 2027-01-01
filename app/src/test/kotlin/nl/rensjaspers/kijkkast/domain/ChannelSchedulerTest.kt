package nl.rensjaspers.kijkkast.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChannelSchedulerTest {
    private val fixture = LibraryFixture()
        .addFolder("Kids", null).addFolder("Adults", null)
        .addFolder("X", "Kids").addFolder("Y", "Kids").addFolder("Z", "Kids").addFolder("Long", "Kids")
        .addVideos("X", "X 1", "X 2", "X 3", "X 10")
        .addVideos("Y", "Y 1", "Y 2")
        .addVideos("Z", "Z 1", "Z 2", "Z 3")
        .addVideos("Long", "Long 1", "Long 2", runtimeMs = 7_200_000)
        .addVideos("Adults", "A 1")
    private val guide = ProgrammeGuide(fixture.build(), emptyList())
    private val channel = Channel("kids", "Kids", listOf("Kids"), maxEpisodeMinutes = 60)
    private val programmes = guide.listFor(channel)
    private val scheduler = ChannelScheduler(Random(3))

    @Test
    fun `every programme continues in order while programmes alternate`() {
        val aired = airEpisodes(40)
        assertEquals(setOf("X", "Y", "Z"), aired.map { it.first }.toSet())
        aired.zipWithNext().forEach { (first, second) -> assertNotEquals(first.first, second.first) }
        val episodesOfX = aired.filter { it.first == "X" }.map { it.second }
        val expected = List(episodesOfX.size) { listOf("X 1", "X 2", "X 3", "X 10")[it % 4] }
        assertEquals(expected, episodesOfX)
    }

    @Test
    fun `returning to a channel resumes the same episode`() {
        val started = scheduler.tuneIn(TvSchedule(), "kids", programmes)
        val saved = savePosition(started, "kids")
        val returned = scheduler.tuneIn(saved, "kids", programmes)
        assertEquals(saved.airings["kids"], returned.airings["kids"])
    }

    @Test
    fun `resuming replaces an announced programme that left the channel`() {
        val started = scheduler.tuneIn(TvSchedule(), "kids", programmes)
        val airing = started.airings.getValue("kids")
        val remaining = programmes.filter { it.path != airing.nextProgrammePath }
        val resumed = scheduler.tuneIn(started, "kids", remaining).airings.getValue("kids")
        assertEquals(airing.videoId, resumed.videoId)
        assertTrue(remaining.any { it.path == resumed.nextProgrammePath })
    }

    @Test
    fun `a second channel does not repeat an episode that already started`() {
        val onlyX = programmes.filter { it.name == "X" }
        val first = scheduler.tuneIn(TvSchedule(), "one", onlyX)
        val second = scheduler.tuneIn(first, "two", onlyX)
        assertEquals("X 1", second.airings["one"]!!.videoId)
        assertEquals("X 2", second.airings["two"]!!.videoId)
    }

    @Test
    fun `returning after another channel moved on never goes back an episode`() {
        val onlyX = programmes.filter { it.name == "X" }
        val first = scheduler.tuneIn(TvSchedule(), "one", onlyX)
        val second = scheduler.tuneIn(first, "two", onlyX)
        assertEquals("X 3", scheduler.tuneIn(second, "one", onlyX).airings["one"]!!.videoId)
    }

    @Test
    fun `zapping between overlapping channels keeps every programme in order`() {
        var schedule = TvSchedule()
        val aired = List(30) { step ->
            val channelId = listOf("one", "two", "three")[step % 3]
            schedule = scheduler.tuneIn(schedule, channelId, programmes)
            schedule.airings.getValue(channelId)
        }.distinct()
        aired.groupBy { it.programmePath }.forEach { (path, airings) ->
            val episodes = programmes.single { it.path == path }.episodes.map { it.id }
            val expected = List(airings.size) { episodes[it % episodes.size] }
            assertEquals(expected, airings.map { it.videoId })
        }
    }

    @Test
    fun `a programme that is too long only airs when chosen by hand`() {
        val long = guide.programmes.single { it.name == "Long" }
        assertFalse(guide.includes(channel, long))
        val chosen = LineupEditor().toggleProgramme(Lineup(emptyList(), listOf(channel)), "kids", guide, long).channels.single()
        assertTrue(guide.includes(chosen, long))
        assertEquals(2, guide.listFor(chosen).single { it.name == "Long" }.episodes.size)
    }

    @Test
    fun `channels without programmes get no number`() {
        val lineup = Lineup(emptyList(), listOf(Channel("off", "Off", listOf("Kids"), isEnabled = false), Channel("empty", "Empty", emptyList()), channel))
        assertEquals(listOf(1 to "kids"), guide.listOnAir(lineup).map { it.number to it.channel.id })
    }

    @Test
    fun `continues at the same place when the last episode was removed`() {
        val onlyX = programmes.filter { it.name == "X" }
        val schedule = scheduler.advance(scheduler.advance(TvSchedule(), "one", onlyX), "one", onlyX)
        val withoutSecond = onlyX.map { programme -> keepEpisodes(programme, programme.episodes.filter { it.id != "X 2" }) }
        assertEquals("X 3", scheduler.advance(schedule, "one", withoutSecond).airings["one"]!!.videoId)
    }

    @Test
    fun `excluded programmes disappear and can return`() {
        val editor = LineupEditor()
        val x = programmes.single { it.name == "X" }
        val without = editor.toggleProgramme(Lineup(emptyList(), listOf(channel)), "kids", guide, x)
        assertEquals(listOf("Y", "Z"), guide.listFor(without.channels.single()).map { it.name })
        val restored = editor.toggleProgramme(without, "kids", guide, x)
        assertEquals(listOf("X", "Y", "Z"), guide.listFor(restored.channels.single()).map { it.name })
    }

    @Test
    fun `channels with different length limits share one episode order`() {
        val everything = programmes.filter { it.name == "X" }
        val short = everything.map { programme -> programme.copy(episodes = programme.episodes.filter { it.id in listOf("X 2", "X 10") }) }
        var schedule = TvSchedule()
        val aired = listOf("all" to everything, "short" to short, "all" to everything, "short" to short, "all" to everything).map { (channelId, offer) ->
            schedule = scheduler.tuneIn(schedule, channelId, offer)
            schedule.airings.getValue(channelId).videoId
        }
        assertEquals(listOf("X 1", "X 2", "X 3", "X 10", "X 1"), aired)
    }

    @Test
    fun `an episode that came round again does not resume from an older airing`() {
        val onlyY = programmes.filter { it.name == "Y" }
        val started = savePosition(scheduler.tuneIn(TvSchedule(), "one", onlyY), "one")
        val roundTrip = scheduler.advance(scheduler.tuneIn(started, "two", onlyY), "two", onlyY)
        val returned = scheduler.tuneIn(roundTrip, "one", onlyY).airings.getValue("one")
        assertEquals("Y 2" to 0L, returned.videoId to returned.positionMs)
    }

    @Test
    fun `a skipped programme does not come back when its successor never started`() {
        val skipped = finish(scheduler.tuneIn(TvSchedule(), "kids", programmes), "kids")
        val announced = skipped.airings.getValue("kids").nextProgrammePath
        assertEquals(announced, scheduler.tuneIn(skipped, "kids", programmes).airings.getValue("kids").programmePath)
    }

    @Test
    fun `a programme added to a channel airs before the only other one repeats`() {
        val onlyX = programmes.filter { it.name == "X" }
        val withY = programmes.filter { it.name in listOf("X", "Y") }
        val y = withY.single { it.name == "Y" }.path
        val started = scheduler.tuneIn(TvSchedule(), "one", onlyX)
        assertEquals(y, scheduler.tuneIn(started, "one", withY).airings.getValue("one").nextProgrammePath)
        assertEquals(y, scheduler.tuneIn(finish(started, "one"), "one", withY).airings.getValue("one").programmePath)
    }

    @Test
    fun `a television that stayed behind does not turn back the channel`() {
        val onlyX = programmes.filter { it.name == "X" }
        val base = scheduler.tuneIn(TvSchedule(), "one", onlyX)
        val ahead = savePosition(scheduler.advance(base, "one", onlyX), "one")
        listOf(savePosition(base, "one"), finish(base, "one")).forEach { behind ->
            val merged = behind.rebase(base, ahead)
            assertEquals(ahead.airings, merged.airings)
            assertEquals(ahead.airings["one"], scheduler.tuneIn(merged, "one", onlyX).airings["one"])
        }
    }

    @Test
    fun `an episode finished on one television stays finished`() {
        val base = scheduler.tuneIn(TvSchedule(), "kids", programmes)
        val finished = finish(base, "kids")
        val behind = savePosition(base, "kids")
        assertEquals(true, behind.rebase(base, finished).airings["kids"]?.isFinished)
        assertEquals(true, finished.rebase(base, behind).airings["kids"]?.isFinished)
    }

    @Test
    fun `the furthest position of the same episode is kept`() {
        val base = scheduler.tuneIn(TvSchedule(), "kids", programmes)
        val slow = scheduler.savePosition(base, "kids", base.airings.getValue("kids"), 15_000)
        val fast = savePosition(base, "kids")
        assertEquals(fast.airings, slow.rebase(base, fast).airings)
        assertEquals(fast.airings, fast.rebase(base, slow).airings)
    }

    @Test
    fun `saving a position keeps the channel another television chose`() {
        val base = scheduler.tuneIn(TvSchedule(), "kids", programmes)
        val elsewhere = scheduler.tuneIn(base, "two", programmes)
        assertEquals("two", savePosition(base, "kids").rebase(base, elsewhere).lastChannelId)
    }

    @Test
    fun `a television that went on further keeps its own episode`() {
        val onlyX = programmes.filter { it.name == "X" }
        val base = scheduler.tuneIn(TvSchedule(), "one", onlyX)
        val stored = scheduler.advance(base, "one", onlyX)
        val further = savePosition(scheduler.advance(stored, "one", onlyX), "one")
        assertEquals(further.airings, further.rebase(base, stored).airings)
    }

    @Test
    fun `the position of an earlier airing of the same video is ignored`() {
        val started = scheduler.tuneIn(TvSchedule(), "kids", programmes)
        val earlier = started.airings.getValue("kids").copy(airingNumber = 0)
        assertEquals(started, scheduler.savePosition(started, "kids", earlier, 90_000))
        assertEquals(started, scheduler.finish(started, "kids", earlier))
    }

    private fun savePosition(schedule: TvSchedule, channelId: String): TvSchedule {
        return scheduler.savePosition(schedule, channelId, schedule.airings.getValue(channelId), 90_000)
    }

    private fun finish(schedule: TvSchedule, channelId: String): TvSchedule {
        return scheduler.finish(schedule, channelId, schedule.airings.getValue(channelId))
    }

    private fun keepEpisodes(programme: Programme, episodes: List<MediaItem>): Programme = programme.copy(episodes = episodes, allEpisodes = episodes)

    private fun airEpisodes(count: Int): List<Pair<String, String>> {
        var schedule = TvSchedule()
        return List(count) {
            schedule = scheduler.advance(schedule, "kids", programmes)
            val airing = schedule.airings.getValue("kids")
            programmes.single { it.path == airing.programmePath }.name to airing.videoId
        }
    }
}
