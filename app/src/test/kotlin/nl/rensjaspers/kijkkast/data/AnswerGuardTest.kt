package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.test.runTest
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class AnswerGuardTest {
    @Test
    fun `an unreadable answer is a server problem`() = runTest {
        val result = runCatching { AnswerGuard().read { UUID.fromString("zz") } }
        assertTrue(result.exceptionOrNull() is ApiClientException)
    }
}
