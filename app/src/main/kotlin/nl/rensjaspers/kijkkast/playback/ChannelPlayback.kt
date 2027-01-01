package nl.rensjaspers.kijkkast.playback

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.PlayableStream
import nl.rensjaspers.kijkkast.data.PlaybackGateway
import nl.rensjaspers.kijkkast.data.ScheduleSaver
import nl.rensjaspers.kijkkast.data.SettingsStore
import nl.rensjaspers.kijkkast.domain.OnAirChannel

class ChannelPlayback(
    context: Context,
    players: PlayerPool,
    private val scope: CoroutineScope,
    gateway: PlaybackGateway,
    private val schedules: ScheduleSaver,
    private val guide: ChannelGuide,
    private val settings: SettingsStore,
) : VideoPlaybackEvents, SkipActions {
    private val video = VideoPlayback(players, scope, gateway, this)
    private val systemControls = SystemMediaControls(context, video.player, this)
    private val mutableNow = MutableStateFlow<NowAiring?>(null)
    private val mutableProblem = MutableStateFlow<PlaybackProblem?>(null)
    private val positionSaves: Job = scope.launch { savePositionRegularly() }
    private var tuning: Job? = null
    private var pending: AiringPlan? = null
    private var failuresInRow = 0
    private var isOnAir = false
    val player get() = video.player
    val state: StateFlow<PlayerState> = video.state
    val now: StateFlow<NowAiring?> = mutableNow.asStateFlow()
    val problem: StateFlow<PlaybackProblem?> = mutableProblem.asStateFlow()

    fun tuneTo(channel: OnAirChannel) {
        failuresInRow = 0
        leaveChannel()
        playNewest(TUNING_DELAY_MS) { guide.planTuneIn(channel) }
    }

    fun airNext() {
        val finished = now.value ?: return
        if (isOnAir) {
            guide.finish(finished)
            isOnAir = false
            schedules.save()
        }
        replaceAiring(finished)
    }

    fun retry() {
        if (problem.value == PlaybackProblem.UNPLAYABLE) {
            now.value?.channel?.let(::tuneTo)
            return
        }
        failuresInRow = 0
        mutableProblem.value = null
        video.retry()
    }

    fun stop() {
        leaveChannel()
        mutableNow.value = null
    }

    fun togglePause() = video.togglePause()

    override fun skipToNext() {
        if (settings.settings.value.pin == null) {
            airNext()
        }
    }

    override fun skipToPrevious() = Unit

    override fun handleOpened(stream: PlayableStream, startMs: Long) = Unit

    override fun handlePictureShown() {
        commitPending()
        isOnAir = true
        failuresInRow = 0
    }

    override fun handleEnded() = airNext()

    override fun handleFailure(problem: PlaybackProblem) {
        failuresInRow++
        val failed = now.value ?: return
        if (problem == PlaybackProblem.UNPLAYABLE && failuresInRow < MAX_FAILURES) {
            replaceAiring(failed)
        } else {
            giveUp(problem)
        }
    }

    fun release() {
        leaveChannel()
        positionSaves.cancel()
        systemControls.release()
        video.release()
    }

    private fun giveUp(reason: PlaybackProblem) {
        if (reason == PlaybackProblem.UNPLAYABLE) {
            pending = null
        }
        mutableProblem.value = reason
    }

    private fun replaceAiring(current: NowAiring) {
        val unseen = pending
        leaveChannel()
        if (unseen == null) {
            playNewest(0) { guide.planNext(current, null) }
            return
        }
        val plan = guide.planNext(current, unseen)
        announce(plan)
        play(plan)
    }

    private fun playNewest(minimumDelayMs: Long, createPlan: () -> AiringPlan) {
        val plan = createPlan()
        announce(plan)
        tuning = scope.launch {
            coroutineScope {
                launch { delay(minimumDelayMs) }
                schedules.synchronize()
            }
            play(findNewest(plan, createPlan))
        }
    }

    private fun findNewest(plan: AiringPlan, createPlan: () -> AiringPlan): AiringPlan {
        if (guide.isUpToDate(plan)) {
            return plan
        }
        return createPlan().also(::announce)
    }

    private fun leaveChannel() {
        tuning?.cancel()
        savePosition()
        pending = null
        isOnAir = false
        mutableProblem.value = null
        video.stop()
    }

    private fun announce(plan: AiringPlan) {
        pending = plan
        mutableNow.value = plan.now
    }

    private fun play(plan: AiringPlan) {
        plan.now.episode?.let { video.open(it, plan.now.positionMs) }
    }

    private fun commitPending() {
        pending?.let(guide::commit) ?: return
        pending = null
        schedules.save()
    }

    private fun savePosition() {
        val current = now.value ?: return
        if (isOnAir) {
            guide.savePosition(current, video.positionMs)
            schedules.save()
        }
    }

    private suspend fun savePositionRegularly() {
        while (true) {
            delay(SAVE_INTERVAL_MS)
            if (state.value.isPlaying) {
                savePosition()
            }
        }
    }

    private companion object {
        const val TUNING_DELAY_MS = 350L
        const val SAVE_INTERVAL_MS = 15_000L
        const val MAX_FAILURES = 4
    }
}
