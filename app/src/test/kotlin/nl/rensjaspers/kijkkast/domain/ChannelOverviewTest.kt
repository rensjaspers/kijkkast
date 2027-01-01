package nl.rensjaspers.kijkkast.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class ChannelOverviewTest {
    private val fixture = LibraryFixture().addFolder("Kids", null).addFolder("X", "Kids").addVideos("X", "X 1", "X 2").addVideos(null, "A")
    private val library = fixture.build()
    private val lineup = Lineup(emptyList(), listOf(Channel("kids", "Kids", listOf("Kids"))))
    private val overview = ChannelOverview.create(library, lineup)

    @Test
    fun `watching a video keeps the programmes`() {
        val watched = library.copyWithWatchState("X 1", WatchState(positionMs = 5))
        val updated = overview.update(watched, lineup)
        assertSame(overview.guide, updated.guide)
        assertSame(watched, updated.library)
    }

    @Test
    fun `a new library or other groups give new programmes`() {
        assertNotSame(overview.guide, overview.update(fixture.build(), lineup).guide)
        assertNotSame(overview.guide, overview.update(library, lineup.copy(groups = listOf("Kids/X"))).guide)
    }

    @Test
    fun `a switched off channel leaves at once`() {
        val changed = lineup.copy(channels = lineup.channels.map { it.copy(isEnabled = false) })
        assertEquals(1, overview.listOnAir(lineup).size)
        assertEquals(0, overview.listOnAir(changed).size)
    }
}
