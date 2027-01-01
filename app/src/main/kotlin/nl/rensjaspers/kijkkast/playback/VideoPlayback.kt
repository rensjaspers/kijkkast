package nl.rensjaspers.kijkkast.playback

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.PlayableStream
import nl.rensjaspers.kijkkast.data.PlaybackGateway
import nl.rensjaspers.kijkkast.domain.MediaItem
import org.jellyfin.sdk.api.client.exception.ApiClientException

interface VideoPlaybackEvents {
    fun handleOpened(stream: PlayableStream, startMs: Long)
    fun handlePictureShown()
    fun handleEnded()
    fun handleFailure(problem: PlaybackProblem)
}

class VideoPlayback(
    players: PlayerPool,
    private val scope: CoroutineScope,
    private val gateway: PlaybackGateway,
    private val events: VideoPlaybackEvents,
) : PlayerEvents {
    private val problems = ProblemClassifier()
    private val engine = PlayerEngine(players, scope, this)
    private var loading: Job? = null
    private var current: MediaItem? = null
    private var stream: PlayableStream? = null
    private var resumeMs = 0L
    val player get() = engine.player
    val state: StateFlow<PlayerState> = engine.state
    val position: StateFlow<Long> = engine.position
    val positionMs: Long get() = findPosition()

    fun play(item: MediaItem, startMs: Long) {
        engine.unpause()
        open(item, startMs)
    }

    fun open(item: MediaItem, startMs: Long) {
        current = item
        resumeMs = startMs
        engine.showLoading()
        load(item, allowDirectPlay = true)
    }

    fun retry() {
        current?.let { play(it, positionMs) }
    }

    fun pause() = engine.pause()

    fun unpause() = engine.unpause()

    fun togglePause() = engine.togglePause()

    fun seekTo(positionMs: Long) = engine.seekTo(positionMs)

    fun stop() {
        loading?.cancel()
        stream = null
        current = null
        engine.showLoading()
    }

    fun release() {
        loading?.cancel()
        engine.release()
    }

    override fun handlePictureShown() = events.handlePictureShown()

    override fun handleEnded() = events.handleEnded()

    override fun handleSessionRejected() {
        resumeMs = positionMs
        stream = null
        loading?.cancel()
        loading = scope.launch {
            checkSession()
            events.handleFailure(PlaybackProblem.SERVER_UNREACHABLE)
        }
    }

    override fun handleFailure(problem: PlaybackProblem) {
        val item = current ?: return
        val canFallBack = problem == PlaybackProblem.UNPLAYABLE && stream?.isTranscoded == false
        resumeMs = positionMs
        stream = null
        if (canFallBack) {
            load(item, allowDirectPlay = false)
        } else {
            events.handleFailure(problem)
        }
    }

    private fun findPosition(): Long {
        if (stream == null) {
            return resumeMs
        }
        return position.value
    }

    private fun load(item: MediaItem, allowDirectPlay: Boolean) {
        loading?.cancel()
        stream = null
        loading = scope.launch {
            try {
                start(gateway.openStream(item.id, allowDirectPlay), item)
            } catch (error: ApiClientException) {
                Log.w(LOG_TAG, "Stream could not be opened: ${error.javaClass.simpleName}")
                events.handleFailure(problems.classify(error))
            }
        }
    }

    private suspend fun checkSession() {
        try {
            gateway.checkSession()
        } catch (error: ApiClientException) {
            Log.w(LOG_TAG, "Session could not be checked: ${error.javaClass.simpleName}")
        }
    }

    private fun start(opened: PlayableStream, item: MediaItem) {
        engine.play(opened, item.name, resumeMs)
        stream = opened
        events.handleOpened(opened, resumeMs)
    }

    private companion object {
        const val LOG_TAG = "Kijkkast"
    }
}
