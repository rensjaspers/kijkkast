package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleSaverTest {
    private val storage = SlowStorage()
    private val repository = ChannelRepository(storage) { """{"groups":[],"channels":[]}""" }

    @Test
    fun `saves behind a slow server become one save with the last state`() = runTest {
        repository.refresh()
        val saver = ScheduleSaver(repository, SessionWork(TestScope(UnconfinedTestDispatcher(testScheduler))))
        listOf("a", "b", "c").forEach { channelId ->
            repository.changeSchedule { it.copy(lastChannelId = channelId) }
            saver.save()
        }
        storage.answer.complete(Unit)
        assertEquals(2, storage.saved.size)
        assertTrue(storage.saved.last().getValue("schedule").contains("\"c\""))
    }

    private class SlowStorage : PreferencesStorage {
        val answer = CompletableDeferred<Unit>()
        val saved = mutableListOf<Map<String, String>>()

        override suspend fun load(): Map<String, String?> = emptyMap()

        override suspend fun update(change: (Map<String, String?>) -> Map<String, String>): Boolean {
            saved += change(emptyMap())
            answer.await()
            return false
        }
    }
}
