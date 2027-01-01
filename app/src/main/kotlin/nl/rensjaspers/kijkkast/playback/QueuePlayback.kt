package nl.rensjaspers.kijkkast.playback

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.PlayableStream
import nl.rensjaspers.kijkkast.data.PlaybackGateway
import nl.rensjaspers.kijkkast.data.SettingsStore
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import kotlin.random.Random

class QueuePlayback(
    context: Context,
    players: PlayerPool,
    private val scope: CoroutineScope,
    gateway: PlaybackGateway,
    reporter: ProgressReporter,
    private val settings: SettingsStore,
    private val random: Random,
    initialQueue: PlaybackQueue,
    private val finishPlayback: () -> Unit,
) : VideoPlaybackEvents, SkipActions {
    private val video = VideoPlayback(players, scope, gateway, this)
    private val report = PlaybackReport(scope, reporter, { video.positionMs }, { state.value.isPaused })
    private val systemControls = SystemMediaControls(context, video.player, this)
    private val mutableQueue = MutableStateFlow(initialQueue)
    private val mutableProblem = MutableStateFlow<PlaybackProblem?>(null)
    private var skipping: Job? = null
    private var failuresInRow = 0
    val positionMs: Long get() = video.positionMs
    val player get() = video.player
    val state: StateFlow<PlayerState> = video.state
    val position: StateFlow<Long> = video.position
    val queue: StateFlow<PlaybackQueue> = mutableQueue.asStateFlow()
    val problem: StateFlow<PlaybackProblem?> = mutableProblem.asStateFlow()

    fun start(isResuming: Boolean) {
        val item = queue.value.current
        if (isResuming) {
            video.play(item, item.watch.positionMs)
        } else {
            video.play(item, 0)
        }
    }

    fun startPaused(positionMs: Long) {
        video.pause()
        video.open(queue.value.current, positionMs)
    }

    fun continuesAfterFailure(): Boolean = findNextAfterFailure() != null

    fun retry() {
        skipping?.cancel()
        mutableProblem.value = null
        video.retry()
    }

    fun togglePause() = video.togglePause()

    fun seekTo(positionMs: Long) = video.seekTo(positionMs)

    fun toggleShuffle() {
        mutableQueue.value = queue.value.toggleShuffle(random)
    }

    fun cycleRepeat() {
        mutableQueue.value = queue.value.cycleRepeat()
    }

    fun jumpTo(index: Int) = show(queue.value.moveTo(index))

    override fun skipToNext() {
        queue.value.moveToNext()?.let(::show)
    }

    override fun skipToPrevious() {
        if (problem.value == null && (video.positionMs > RESTART_AFTER_MS || !queue.value.hasPrevious)) {
            video.seekTo(0)
            return
        }
        queue.value.moveToPrevious()?.let(::show)
    }

    override fun handleOpened(stream: PlayableStream, startMs: Long) = report.start(stream, startMs)

    override fun handlePictureShown() {
        failuresInRow = 0
    }

    override fun handleEnded() {
        report.stop(state.value.durationMs)
        showOrFinish(queue.value.continueAfterEnd(settings.settings.value.isAutoplayOn))
    }

    override fun handleFailure(problem: PlaybackProblem) {
        report.stop(video.positionMs)
        mutableProblem.value = problem
        if (problem == PlaybackProblem.UNPLAYABLE) {
            failuresInRow++
            scheduleSkip()
        }
    }

    fun release() {
        report.stop(video.positionMs)
        systemControls.release()
        video.release()
    }

    private fun scheduleSkip() {
        skipping?.cancel()
        skipping = scope.launch {
            delay(FAILURE_NOTICE_MS)
            skipFailed()
        }
    }

    private fun skipFailed() {
        val next = findNextAfterFailure()
        if (next == null) {
            finishPlayback()
            return
        }
        select(next)
        video.open(next.current, 0)
    }

    private fun findNextAfterFailure(): PlaybackQueue? {
        if (failuresInRow >= MAX_FAILURES) {
            return null
        }
        return queue.value.continueAfterFailure(settings.settings.value.isAutoplayOn)
    }

    private fun showOrFinish(next: PlaybackQueue?) {
        if (next == null) {
            finishPlayback()
        } else {
            show(next)
        }
    }

    private fun show(next: PlaybackQueue) {
        skipping?.cancel()
        select(next)
        video.play(next.current, 0)
    }

    private fun select(next: PlaybackQueue) {
        report.stop(video.positionMs)
        mutableQueue.value = next
        mutableProblem.value = null
    }

    private companion object {
        const val RESTART_AFTER_MS = 5_000L
        const val FAILURE_NOTICE_MS = 4_000L
        const val MAX_FAILURES = 3
    }
}
