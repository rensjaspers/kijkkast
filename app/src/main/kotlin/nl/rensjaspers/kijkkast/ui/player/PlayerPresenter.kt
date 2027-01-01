package nl.rensjaspers.kijkkast.ui.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.SettingsStore
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.playback.QueuePlayback
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.input.ScrollPace
import nl.rensjaspers.kijkkast.ui.shell.Navigator
import nl.rensjaspers.kijkkast.ui.shell.RemoteScreen

enum class PlayerButton { PREVIOUS, PLAY_PAUSE, NEXT, SHUFFLE, REPEAT, AUTOPLAY, QUEUE }

enum class PlayerPanel { NONE, SEEK_BAR, CONTROLS, QUEUE }

data class PlayerViewState(
    val panel: PlayerPanel = PlayerPanel.NONE,
    val button: PlayerButton? = PlayerButton.PLAY_PAUSE,
    val queueIndex: Int = 0,
    val seekTargetMs: Long? = null,
    val dismissedCardFor: String? = null,
)

class PlayerPresenter(
    private val scope: CoroutineScope,
    val playback: QueuePlayback,
    private val settings: SettingsStore,
    private val navigator: Navigator,
) : RemoteScreen {
    private val pace = ScrollPace()
    private val mutableView = MutableStateFlow(PlayerViewState())
    private var hiding: Job? = null
    private var seeking: Job? = null
    private var isJustReturned = false
    private val nextUp = NextUpFinder()
    val view: StateFlow<PlayerViewState> = mutableView.asStateFlow()
    val nextUpCard: StateFlow<MediaItem?> = combine(playback.position, playback.state, playback.queue, playback.problem, view) { _, _, _, _, _ -> findNextUpCard() }
        .stateIn(scope, SharingStarted.Eagerly, null)

    init {
        scope.launch { playback.queue.map { it.current.id to it.position }.distinctUntilChanged().collect { cancelSeek() } }
        scope.launch { playback.problem.filterNotNull().collect { hidePanel() } }
    }

    override fun handle(press: RemotePress) {
        val isLeavingAtOnce = isJustReturned && press.key == RemoteKey.BACK
        isJustReturned = false
        if (isLeavingAtOnce) {
            navigator.closePlayback()
        } else {
            handleWatching(press)
        }
    }

    private fun handleWatching(press: RemotePress) {
        if (playback.problem.value != null && view.value.panel != PlayerPanel.QUEUE) {
            handleProblem(press)
        } else if (!handleMediaKey(press)) {
            handlePanelKey(press)
        }
        scheduleHiding()
    }

    fun startPaused(positionMs: Long) {
        playback.startPaused(positionMs)
        showControls()
        isJustReturned = true
    }

    fun close() {
        playback.release()
        scope.cancel()
    }

    private fun findNextUpCard(): MediaItem? {
        val queue = playback.queue.value
        val isHidden = view.value.panel != PlayerPanel.NONE || view.value.dismissedCardFor == queue.current.id
        if (isHidden || playback.problem.value != null || !isNearEnd()) {
            return null
        }
        return nextUp.find(queue, settings.settings.value.isAutoplayOn)
    }

    private fun isNearEnd(): Boolean {
        val durationMs = playback.state.value.durationMs
        return durationMs > 0 && durationMs - playback.position.value in 0..findNoticeMs(durationMs)
    }

    private fun findNoticeMs(durationMs: Long): Long = (durationMs / 4).coerceAtMost(NEXT_UP_MS)

    private fun handleProblem(press: RemotePress) {
        when (press.key) {
            RemoteKey.OK, RemoteKey.PLAY_PAUSE -> playback.retry()
            RemoteKey.NEXT, RemoteKey.CHANNEL_UP, RemoteKey.RIGHT -> playback.skipToNext()
            RemoteKey.PREVIOUS, RemoteKey.CHANNEL_DOWN, RemoteKey.LEFT -> playback.skipToPrevious()
            RemoteKey.UP -> openQueue()
            RemoteKey.BACK -> navigator.closePlayback()
            else -> Unit
        }
    }

    private fun handleMediaKey(press: RemotePress): Boolean {
        when (press.key) {
            RemoteKey.PLAY_PAUSE -> togglePause()
            RemoteKey.NEXT, RemoteKey.CHANNEL_UP -> playback.skipToNext()
            RemoteKey.PREVIOUS, RemoteKey.CHANNEL_DOWN -> playback.skipToPrevious()
            RemoteKey.REWIND -> seek(press, -1)
            RemoteKey.FORWARD -> seek(press, 1)
            else -> return false
        }
        return true
    }

    private fun handlePanelKey(press: RemotePress) {
        when (view.value.panel) {
            PlayerPanel.QUEUE -> handleQueue(press)
            PlayerPanel.CONTROLS -> handleControls(press)
            PlayerPanel.NONE, PlayerPanel.SEEK_BAR -> handleHidden(press)
        }
    }

    private fun handleHidden(press: RemotePress) {
        when (press.key) {
            RemoteKey.LEFT -> seek(press, -1)
            RemoteKey.RIGHT -> seek(press, 1)
            RemoteKey.OK -> togglePause()
            RemoteKey.DOWN, RemoteKey.HOLD_OK -> showControls()
            RemoteKey.UP -> openQueue()
            RemoteKey.BACK -> goBack()
            else -> Unit
        }
    }

    private fun goBack() {
        when {
            view.value.panel == PlayerPanel.SEEK_BAR -> hidePanel()
            findNextUpCard() != null -> mutableView.update { it.copy(dismissedCardFor = playback.queue.value.current.id) }
            else -> navigator.closePlayback()
        }
    }

    private fun handleControls(press: RemotePress) {
        val button = view.value.button
        when (press.key) {
            RemoteKey.BACK -> hidePanel()
            RemoteKey.UP -> mutableView.update { it.copy(button = null) }
            RemoteKey.DOWN -> mutableView.update { it.copy(button = it.button ?: PlayerButton.PLAY_PAUSE) }
            RemoteKey.LEFT -> moveOrSeek(press, button, -1)
            RemoteKey.RIGHT -> moveOrSeek(press, button, 1)
            RemoteKey.OK -> runButton(button ?: PlayerButton.PLAY_PAUSE)
            else -> Unit
        }
    }

    private fun moveOrSeek(press: RemotePress, button: PlayerButton?, direction: Int) {
        if (button == null) {
            seek(press, direction)
            return
        }
        val index = (button.ordinal + direction).coerceIn(PlayerButton.entries.indices)
        mutableView.update { it.copy(button = PlayerButton.entries[index]) }
    }

    private fun runButton(button: PlayerButton) {
        when (button) {
            PlayerButton.PREVIOUS -> playback.skipToPrevious()
            PlayerButton.PLAY_PAUSE -> playback.togglePause()
            PlayerButton.NEXT -> playback.skipToNext()
            PlayerButton.SHUFFLE -> playback.toggleShuffle()
            PlayerButton.REPEAT -> playback.cycleRepeat()
            PlayerButton.AUTOPLAY -> settings.update { it.copy(isAutoplayOn = !it.isAutoplayOn) }
            PlayerButton.QUEUE -> openQueue()
        }
    }

    private fun handleQueue(press: RemotePress) {
        when (press.key) {
            RemoteKey.UP -> moveInQueue(-pace.findStep(press))
            RemoteKey.DOWN -> moveInQueue(pace.findStep(press))
            RemoteKey.OK -> playFromQueue()
            RemoteKey.BACK, RemoteKey.LEFT -> hidePanel()
            else -> Unit
        }
    }

    private fun moveInQueue(step: Int) = mutableView.update {
        it.copy(queueIndex = (it.queueIndex + step).coerceIn(playback.queue.value.order.indices))
    }

    private fun playFromQueue() {
        playback.jumpTo(view.value.queueIndex)
        hidePanel()
    }

    private fun openQueue() = mutableView.update {
        it.copy(panel = PlayerPanel.QUEUE, queueIndex = playback.queue.value.position)
    }

    private fun togglePause() {
        playback.togglePause()
        showControls()
    }

    private fun showControls() = mutableView.update { it.copy(panel = PlayerPanel.CONTROLS, button = PlayerButton.PLAY_PAUSE) }

    private fun hidePanel() = mutableView.update { it.copy(panel = PlayerPanel.NONE) }

    private fun seek(press: RemotePress, direction: Int) {
        val state = playback.state.value
        if (state.durationMs <= 0) {
            return
        }
        val from = view.value.seekTargetMs ?: playback.position.value
        val target = (from + direction * findSeekStep(press)).coerceIn(0, state.durationMs)
        mutableView.update { it.copy(seekTargetMs = target, panel = findSeekPanel(it.panel)) }
        scheduleSeek(target)
    }

    private fun findSeekPanel(panel: PlayerPanel): PlayerPanel {
        if (panel == PlayerPanel.CONTROLS) {
            return panel
        }
        return PlayerPanel.SEEK_BAR
    }

    private fun findSeekStep(press: RemotePress): Long = when {
        press.heldMs < 1_500 -> 10_000L
        press.heldMs < 4_000 -> 20_000L
        else -> 40_000L
    }

    private fun scheduleSeek(target: Long) {
        seeking?.cancel()
        seeking = scope.launch {
            delay(SEEK_COMMIT_MS)
            playback.seekTo(target)
            mutableView.update { it.copy(seekTargetMs = null) }
        }
    }

    private fun cancelSeek() {
        seeking?.cancel()
        mutableView.update { it.copy(seekTargetMs = null) }
    }

    private fun scheduleHiding() {
        hiding?.cancel()
        hiding = scope.launch {
            delay(HIDE_AFTER_MS)
            if (!playback.state.value.isPaused && view.value.panel != PlayerPanel.QUEUE) {
                hidePanel()
            }
        }
    }

    private companion object {
        const val NEXT_UP_MS = 15_000L
        const val HIDE_AFTER_MS = 4_000L
        const val SEEK_COMMIT_MS = 350L
    }
}
