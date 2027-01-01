package nl.rensjaspers.kijkkast.playback

import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.data.PlayableStream
import nl.rensjaspers.kijkkast.data.PlaybackGateway
import nl.rensjaspers.kijkkast.data.SessionWork
import org.jellyfin.sdk.api.client.exception.ApiClientException

class ProgressReporter(
    private val work: SessionWork,
    private val gateway: PlaybackGateway,
    private val library: LibraryRepository,
) {
    private val order = Mutex()
    private var progress: Job? = null

    fun reportStart(stream: PlayableStream, positionMs: Long, isPaused: Boolean) = report { gateway.reportStart(stream, positionMs, isPaused) }

    fun reportProgress(stream: PlayableStream, positionMs: Long, isPaused: Boolean) {
        progress?.cancel()
        progress = report { gateway.reportProgress(stream, positionMs, isPaused) }
    }

    fun reportStop(stream: PlayableStream, positionMs: Long) {
        progress?.cancel()
        report {
            gateway.reportStop(stream, positionMs)
            library.refreshWatchState(stream.itemId)
        }
    }

    private fun report(send: suspend () -> Unit): Job = work.launch { order.withLock { sendSafely(send) } }

    private suspend fun sendSafely(send: suspend () -> Unit) {
        try {
            send()
        } catch (_: ApiClientException) {
            return
        }
    }
}
