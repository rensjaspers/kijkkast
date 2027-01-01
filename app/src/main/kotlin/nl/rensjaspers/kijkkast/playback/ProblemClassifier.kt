package nl.rensjaspers.kijkkast.playback

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import org.jellyfin.sdk.api.client.exception.ApiClientException
import org.jellyfin.sdk.api.client.exception.InvalidContentException
import org.jellyfin.sdk.api.client.exception.InvalidStatusException

class ProblemClassifier {
    fun classify(error: ApiClientException): PlaybackProblem = when (error) {
        is InvalidStatusException -> classifyStatus(error.status)
        is InvalidContentException -> PlaybackProblem.UNPLAYABLE
        else -> PlaybackProblem.SERVER_UNREACHABLE
    }

    @OptIn(UnstableApi::class)
    fun classify(error: PlaybackException): PlaybackProblem {
        val response = error.cause as? HttpDataSource.InvalidResponseCodeException
        return when {
            response != null -> classifyStatus(response.responseCode)
            error.errorCode in CONNECTION_ERRORS -> PlaybackProblem.SERVER_UNREACHABLE
            else -> PlaybackProblem.UNPLAYABLE
        }
    }

    @OptIn(UnstableApi::class)
    fun isSessionRejected(error: PlaybackException): Boolean {
        return (error.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode == UNAUTHORIZED
    }

    private fun classifyStatus(status: Int): PlaybackProblem {
        if (status in TEMPORARY_STATUSES) {
            return PlaybackProblem.SERVER_UNREACHABLE
        }
        return PlaybackProblem.UNPLAYABLE
    }

    private companion object {
        const val UNAUTHORIZED = 401
        val TEMPORARY_STATUSES = setOf(UNAUTHORIZED, 408, 429, 502, 503, 504)
        val CONNECTION_ERRORS = setOf(
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        )
    }
}
