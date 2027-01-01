package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.exception.TimeoutException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LineupServiceTest {
    private val storage = FailingStorage()
    private val repository = ChannelRepository(storage) { """{"groups":[],"channels":[]}""" }

    @Test
    fun `a later successful save takes the warning away`() = runTest {
        val lineups = createServiceWithFailedSave()
        storage.isFailing = false
        lineups.save()
        assertFalse(lineups.hasSaveFailed.value)
    }

    @Test
    fun `the next user does not see the warning`() = runTest {
        val lineups = createServiceWithFailedSave()
        lineups.clear()
        assertFalse(lineups.hasSaveFailed.value)
    }

    private suspend fun TestScope.createServiceWithFailedSave(): LineupService {
        repository.refresh()
        val lineups = LineupService(repository, SessionWork(TestScope(UnconfinedTestDispatcher(testScheduler))))
        lineups.change { it.copy(groups = listOf("mine")) }
        assertTrue(lineups.hasSaveFailed.value)
        return lineups
    }

    private class FailingStorage : PreferencesStorage {
        var isFailing = true

        override suspend fun load(): Map<String, String?> = emptyMap()

        override suspend fun update(change: (Map<String, String?>) -> Map<String, String>): Boolean {
            if (isFailing) {
                throw TimeoutException()
            }
            change(emptyMap())
            return false
        }
    }
}
