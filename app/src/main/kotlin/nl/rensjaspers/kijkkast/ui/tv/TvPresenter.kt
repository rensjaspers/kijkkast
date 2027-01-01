package nl.rensjaspers.kijkkast.ui.tv

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.LineupService
import nl.rensjaspers.kijkkast.domain.LineupEditor
import nl.rensjaspers.kijkkast.domain.OnAirChannel
import nl.rensjaspers.kijkkast.domain.Programme
import nl.rensjaspers.kijkkast.playback.ChannelGuide
import nl.rensjaspers.kijkkast.playback.ChannelPlayback
import nl.rensjaspers.kijkkast.playback.NowAiring
import nl.rensjaspers.kijkkast.ui.components.MenuOption
import nl.rensjaspers.kijkkast.ui.components.OptionMenu
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.shell.Navigator
import nl.rensjaspers.kijkkast.ui.shell.RemoteScreen

data class TvViewState(
    val channels: List<OnAirChannel> = emptyList(),
    val isBannerVisible: Boolean = true,
    val listIndex: Int? = null,
    val menu: OptionMenu? = null,
    val numberEntry: ChannelNumberEntry? = null,
)

class TvPresenter(
    private val scope: CoroutineScope,
    private val guide: ChannelGuide,
    val playback: ChannelPlayback,
    private val lineups: LineupService,
    private val navigator: Navigator,
) : RemoteScreen {
    private val editor = LineupEditor()
    private val mutableView = MutableStateFlow(TvViewState(guide.listOnAir()))
    private var hiding: Job? = null
    private var entering: Job? = null
    val view: StateFlow<TvViewState> = mutableView.asStateFlow()
    private val channels: List<OnAirChannel> get() = view.value.channels

    init {
        scope.launch { playback.now.collect { showBanner() } }
    }

    fun start(channelId: String?) {
        val wanted = channelId ?: guide.lastChannelId
        val channel = channels.find { it.channel.id == wanted } ?: channels.firstOrNull() ?: return
        playback.tuneTo(channel)
    }

    fun startPaused(channelId: String?) {
        start(channelId)
        playback.pause()
    }

    fun close() {
        playback.release()
        scope.cancel()
    }

    override fun handle(press: RemotePress) {
        val entry = view.value.numberEntry
        if (press.key != RemoteKey.DIGIT) {
            cancelNumberEntry()
        }
        if (entry != null && press.key == RemoteKey.OK) {
            tuneTo(entry)
        } else {
            handlePart(press)
        }
    }

    private fun handlePart(press: RemotePress) {
        val current = view.value
        when {
            current.menu != null -> current.menu.handle(press, ::showMenu)
            current.channels.isEmpty() -> handleEmpty(press)
            current.listIndex != null -> handleList(current.listIndex, press)
            else -> handleWatching(press)
        }
    }

    private fun handleEmpty(press: RemotePress) {
        when (press.key) {
            RemoteKey.OK -> navigator.askPin(navigator::openChannelSettings)
            RemoteKey.BACK -> navigator.closePlayback()
            else -> Unit
        }
    }

    private fun handleWatching(press: RemotePress) {
        when (press.key) {
            RemoteKey.UP, RemoteKey.CHANNEL_UP -> zap(1)
            RemoteKey.DOWN, RemoteKey.CHANNEL_DOWN -> zap(-1)
            RemoteKey.DIGIT -> enterDigit(press.digit)
            RemoteKey.OK, RemoteKey.PLAY_PAUSE -> pauseOrRetry()
            RemoteKey.LEFT -> openList()
            RemoteKey.HOLD_OK -> navigator.askPin(::openMenu)
            RemoteKey.BACK -> navigator.closePlayback()
            else -> showBanner()
        }
    }

    private fun handleList(index: Int, press: RemotePress) {
        when (press.key) {
            RemoteKey.UP -> showList((index - 1).coerceAtLeast(0))
            RemoteKey.DOWN -> showList((index + 1).coerceAtMost(channels.lastIndex))
            RemoteKey.OK -> chooseFromList(index)
            RemoteKey.BACK, RemoteKey.RIGHT -> showList(null)
            else -> Unit
        }
    }

    private fun showList(index: Int?) = mutableView.update { it.copy(listIndex = index) }

    private fun showMenu(menu: OptionMenu?) = mutableView.update { it.copy(menu = menu) }

    private fun chooseFromList(index: Int) {
        showList(null)
        if (index != findCurrentIndex()) {
            playback.tuneTo(channels[index])
        }
    }

    private fun openList() = showList(findCurrentIndex())

    private fun openMenu() {
        val now = playback.now.value ?: return
        val settings = MenuOption("Zenders instellen") { navigator.openChannelSettings() }
        showMenu(OptionMenu(now.channel.channel.name, listProgrammeOptions(now) + settings))
    }

    private fun listProgrammeOptions(now: NowAiring): List<MenuOption> {
        val programme = now.programme ?: return emptyList()
        return listOf(
            MenuOption("Volgende programma") { playback.airNext() },
            MenuOption("${programme.name} niet meer op deze zender") { removeProgramme(now.channel, programme) },
        )
    }

    private fun removeProgramme(channel: OnAirChannel, programme: Programme) {
        val index = findCurrentIndex() ?: 0
        lineups.change { editor.excludeProgramme(it, channel.channel.id, programme) }
        mutableView.update { it.copy(channels = guide.listOnAir()) }
        val changed = channels.find { it.channel.id == channel.channel.id } ?: channels.getOrNull(index) ?: channels.firstOrNull()
        if (changed == null) {
            playback.stop()
        } else {
            playback.tuneTo(changed)
        }
    }

    private fun zap(direction: Int) {
        val current = findCurrentIndex() ?: return
        playback.tuneTo(channels[(current + direction).mod(channels.size)])
    }

    private fun enterDigit(digit: Int) {
        val entry = (view.value.numberEntry ?: ChannelNumberEntry()).add(digit)
        if (entry.digits.isNotEmpty()) {
            mutableView.update { it.copy(numberEntry = entry) }
            scheduleTuning(entry)
        }
    }

    private fun scheduleTuning(entry: ChannelNumberEntry) {
        entering?.cancel()
        entering = scope.launch {
            delay(findEntryDelay(entry))
            mutableView.update { it.copy(numberEntry = null) }
            tuneTo(entry)
        }
    }

    private fun tuneTo(entry: ChannelNumberEntry) = entry.find(channels)?.let(playback::tuneTo)

    private fun cancelNumberEntry() {
        entering?.cancel()
        mutableView.update { it.copy(numberEntry = null) }
    }

    private fun findEntryDelay(entry: ChannelNumberEntry): Long {
        if (entry.isComplete(channels)) {
            return NUMBER_VISIBLE_MS
        }
        return NEXT_DIGIT_MS
    }

    private fun findCurrentIndex(): Int? {
        val currentId = playback.now.value?.channel?.channel?.id
        return channels.indexOfFirst { it.channel.id == currentId }.takeIf { it >= 0 }
    }

    private fun pauseOrRetry() {
        if (playback.problem.value == null) {
            playback.togglePause()
        } else {
            playback.retry()
        }
        showBanner()
    }

    private fun showBanner() {
        mutableView.update { it.copy(isBannerVisible = true) }
        hiding?.cancel()
        hiding = scope.launch {
            delay(BANNER_MS)
            mutableView.update { it.copy(isBannerVisible = playback.state.value.isPaused) }
        }
    }

    private companion object {
        const val BANNER_MS = 5_000L
        const val NUMBER_VISIBLE_MS = 350L
        const val NEXT_DIGIT_MS = 1_200L
    }
}
