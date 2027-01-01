package nl.rensjaspers.kijkkast.playback

import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.client.exception.TimeoutException
import org.junit.Assert.assertEquals
import org.junit.Test

class ProblemClassifierTest {
    private val classifier = ProblemClassifier()

    @Test
    fun `a busy, silent or refusing server is worth another try`() {
        listOf(InvalidStatusException(503), InvalidStatusException(429), InvalidStatusException(401), TimeoutException()).forEach {
            assertEquals(PlaybackProblem.SERVER_UNREACHABLE, classifier.classify(it))
        }
    }

    @Test
    fun `a refused video is skipped`() {
        listOf(InvalidStatusException(404), InvalidStatusException(500)).forEach {
            assertEquals(PlaybackProblem.UNPLAYABLE, classifier.classify(it))
        }
    }
}
