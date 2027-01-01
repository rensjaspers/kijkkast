package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.test.runTest
import nl.rensjaspers.kijkkast.domain.EpisodeCursor
import org.jellyfin.sdk.api.client.exception.TimeoutException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ChannelRepositoryTest {
    private val storage = FakeStorage()
    private val repository = ChannelRepository(storage) { createLineup("default") }

    @Test
    fun `a change made while loading survives the refresh`() = runTest {
        repository.refresh()
        storage.values["lineup"] = createLineup("server")
        storage.runWhileLoading = { rename("mine") }
        repository.refresh()
        assertEquals("mine", findGroup())
    }

    @Test
    fun `an unsaved change is kept and saved later`() = runTest {
        repository.refresh()
        rename("mine")
        repository.refresh()
        repository.saveLineup()
        assertEquals("mine", findGroup())
        assertEquals(createLineup("mine"), storage.values["lineup"])
    }

    @Test
    fun `a saved change accepts newer data from the server`() = runTest {
        repository.refresh()
        rename("mine")
        repository.saveLineup()
        storage.values["lineup"] = createLineup("server")
        repository.refresh()
        assertEquals("server", findGroup())
    }

    @Test
    fun `unreadable channels fall back and stay available as a copy`() = runTest {
        storage.values["lineup"] = "broken"
        repository.refresh()
        repository.saveLineup()
        assertEquals("default", findGroup())
        assertEquals("broken", storage.values["lineup"])
        rename("mine")
        repository.saveLineup()
        assertEquals("broken", storage.values["lineup-unreadable"])
    }

    @Test
    fun `impossible values are repaired and stay available as a copy`() = runTest {
        val stored = """{"groups":["server"],"channels":[{"id":"a","name":"A","sources":[]},{"id":"a","name":"B","sources":[]},{"id":"","name":"C","sources":[]}]}"""
        storage.values["lineup"] = stored
        storage.values["schedule"] = """{"cursors":{"X":{"videoId":"gone","index":-4}},"airings":{"a":{"programmePath":"X","videoId":"v","positionMs":-9,"nextProgrammePath":"X"}}}"""
        repository.refresh()
        assertEquals(listOf("A"), repository.data.value?.lineup?.channels?.map { it.name })
        assertEquals(0, repository.data.value?.schedule?.cursors?.get("X")?.index)
        assertEquals(0L, repository.data.value?.schedule?.airings?.get("a")?.positionMs)
        rename("mine")
        repository.saveLineup()
        assertEquals(stored, storage.values["lineup-unreadable"])
    }

    @Test
    fun `clearing leaves nothing of the previous user`() = runTest {
        repository.refresh()
        rename("mine")
        repository.clear()
        repository.saveLineup()
        assertNull(repository.data.value)
        assertFalse("lineup" in storage.values)
    }

    @Test
    fun `two televisions keep each other's progress`() = runTest {
        storage.values["schedule"] = """{"cursors":{"X":{"videoId":"x2","index":1,"airingNumber":2}}}"""
        val other = ChannelRepository(storage) { createLineup("default") }
        listOf(repository, other).forEach { it.refresh() }
        other.changeSchedule { it.copy(cursors = mapOf("X" to EpisodeCursor("x5", 4, 5)), history = mapOf("b" to listOf("X"))) }
        other.saveSchedule()
        repository.changeSchedule { it.copy(cursors = it.cursors + ("Y" to EpisodeCursor("y1", 0, 1)), history = mapOf("a" to listOf("Y"))) }
        repository.saveSchedule()
        other.refresh()
        assertHasBothProgress(repository)
        assertHasBothProgress(other)
    }

    private fun assertHasBothProgress(television: ChannelRepository) {
        val schedule = television.data.value?.schedule
        assertEquals(mapOf("X" to "x5", "Y" to "y1"), schedule?.cursors?.mapValues { it.value.videoId })
        assertEquals(setOf("a", "b"), schedule?.history?.keys)
    }

    @Test
    fun `progress overwritten by another television at the same moment is stored again`() = runTest {
        repository.refresh()
        repository.changeSchedule { it.copy(cursors = mapOf("Y" to EpisodeCursor("y1", 0, 1))) }
        storage.runAfterWriting = {
            storage.runAfterWriting = {}
            storage.values["schedule"] = """{"cursors":{"X":{"videoId":"x1","index":0,"airingNumber":1}}}"""
        }
        repository.saveSchedule()
        repository.clear()
        repository.refresh()
        assertEquals(setOf("X", "Y"), repository.data.value?.schedule?.cursors?.keys)
    }

    @Test
    fun `an edit undone while it is being saved stays undone`() = runTest {
        storage.values["lineup"] = createLineup("original")
        repository.refresh()
        rename("edited")
        storage.runAfterWriting = {
            storage.runAfterWriting = {}
            rename("original")
        }
        repeat(2) { repository.saveLineup() }
        assertEquals("original", findGroup())
        assertEquals(createLineup("original"), storage.values["lineup"])
    }

    @Test
    fun `an edit undone after a save without answer stays undone`() = runTest {
        storage.values["lineup"] = createLineup("original")
        repository.refresh()
        rename("edited")
        storage.runAfterWriting = {
            storage.runAfterWriting = {}
            rename("original")
            throw TimeoutException()
        }
        assertEquals(true, runCatching { repository.saveLineup() }.isFailure)
        repository.saveLineup()
        assertEquals(createLineup("original"), storage.values["lineup"])
    }

    private fun rename(group: String) = repository.changeLineup { it.copy(groups = listOf(group)) }

    private fun findGroup(): String? = repository.data.value?.lineup?.groups?.single()

    private fun createLineup(group: String) = """{"groups":["$group"],"channels":[]}"""

    private class FakeStorage : PreferencesStorage {
        val values = mutableMapOf<String, String?>()
        var runWhileLoading: () -> Unit = {}
        var runAfterWriting: () -> Unit = {}

        override suspend fun load(): Map<String, String?> {
            val loaded = values.toMap()
            runWhileLoading()
            return loaded
        }

        override suspend fun update(change: (Map<String, String?>) -> Map<String, String>): Boolean {
            val changed = change(values.toMap())
            if (changed.all { (key, value) -> values[key] == value }) {
                return false
            }
            values += changed
            runAfterWriting()
            return true
        }
    }
}
