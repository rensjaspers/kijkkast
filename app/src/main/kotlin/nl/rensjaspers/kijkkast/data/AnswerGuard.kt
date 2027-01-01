package nl.rensjaspers.kijkkast.data

import org.jellyfin.sdk.api.client.exception.InvalidContentException

class AnswerGuard {
    suspend fun <T> read(request: suspend () -> T): T {
        try {
            return request()
        } catch (error: IllegalArgumentException) {
            throw InvalidContentException("Unreadable answer", error)
        }
    }
}
