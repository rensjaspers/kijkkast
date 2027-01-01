package nl.rensjaspers.kijkkast.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.PlayableStream

class PlaybackReport(
    private val scope: CoroutineScope,
    private val reporter: ProgressReporter,
    private val readPosition: () -> Long,
    private val isPaused: () -> Boolean,
) {
    private var reported: PlayableStream? = null
    private var progress: Job? = null

    fun start(stream: PlayableStream, positionMs: Long) {
        stop(positionMs)
        reported = stream
        reporter.reportStart(stream, positionMs, isPaused())
        progress = scope.launch { reportRegularly(stream) }
    }

    fun stop(positionMs: Long) {
        progress?.cancel()
        reported?.let { reporter.reportStop(it, positionMs) }
        reported = null
    }

    private suspend fun reportRegularly(stream: PlayableStream) {
        while (true) {
            delay(REPORT_INTERVAL_MS)
            reporter.reportProgress(stream, readPosition(), isPaused())
        }
    }

    private companion object {
        const val REPORT_INTERVAL_MS = 10_000L
    }
}
