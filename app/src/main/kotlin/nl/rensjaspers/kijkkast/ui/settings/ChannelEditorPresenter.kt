package nl.rensjaspers.kijkkast.ui.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.ChannelRepository
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.data.LineupService
import nl.rensjaspers.kijkkast.domain.Channel
import nl.rensjaspers.kijkkast.domain.Library
import nl.rensjaspers.kijkkast.domain.Lineup
import nl.rensjaspers.kijkkast.domain.LineupEditor
import nl.rensjaspers.kijkkast.domain.ProgrammeGuide
import nl.rensjaspers.kijkkast.ui.components.OptionMenu
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.input.ScrollPace
import nl.rensjaspers.kijkkast.ui.search.LetterPad
import nl.rensjaspers.kijkkast.ui.search.PadAction
import nl.rensjaspers.kijkkast.ui.shell.RemoteScreen
import java.util.UUID

class ChannelEditorPresenter(
    scope: CoroutineScope,
    library: LibraryRepository,
    repository: ChannelRepository,
    private val lineups: LineupService,
    private val closeEditor: () -> Unit,
) : RemoteScreen {
    private val editor = LineupEditor()
    private val menus = ChannelMenus(this)
    private val choices = ProgrammeChoices()
    private val pace = ScrollPace()
    private val mutableState = MutableStateFlow(ChannelEditorState())
    private var guide: ProgrammeGuide? = null
    private val updates: Job
    val state: StateFlow<ChannelEditorState> = mutableState.asStateFlow()

    init {
        val shownLineups = repository.data.filterNotNull().map { it.lineup }.distinctUntilChanged()
        updates = scope.launch {
            launch { combine(library.library.filterNotNull(), shownLineups, ::Pair).collect { (items, lineup) -> rebuild(items, lineup) } }
            launch { lineups.hasSaveFailed.collect { hasFailed -> mutableState.update { it.copy(hasSaveFailed = hasFailed) } } }
        }
    }

    fun release() = updates.cancel()

    override fun handle(press: RemotePress) {
        val current = state.value
        when {
            !current.isLoaded -> handleWaiting(press)
            current.nameEntry != null -> handleName(current.nameEntry, press)
            current.menu != null -> current.menu.handle(press, ::showMenu)
            current.choiceIndex != null -> handleChoices(current, current.choiceIndex, press)
            else -> handleChannels(current, press)
        }
    }

    private fun handleWaiting(press: RemotePress) {
        if (press.key == RemoteKey.BACK) {
            closeEditor()
        }
    }

    fun showMenu(menu: OptionMenu?) = mutableState.update { it.copy(menu = menu) }

    fun enterChoices() = mutableState.update { current -> current.copy(choiceIndex = 0.takeIf { current.choices.isNotEmpty() }) }

    fun toggleEnabled(channel: Channel) = lineups.change { editor.toggleEnabled(it, channel.id) }

    fun remove(channel: Channel) = lineups.change { editor.remove(it, channel.id) }

    fun restoreDefaults() {
        lineups.restoreDefaults()
        selectChannel(0)
    }

    fun editName(channel: Channel?) {
        val pad = LetterPad(channel?.name.orEmpty().lowercase(), actions = LetterPad.NAME_ACTIONS)
        mutableState.update { it.copy(nameEntry = NameEntry(channel?.id, pad)) }
    }

    private fun rebuild(library: Library, lineup: Lineup) {
        val changedGuide = ProgrammeGuide(library, lineup.groups)
        guide = changedGuide
        val numbers = changedGuide.listOnAir(lineup).associate { it.channel.id to it.number }
        mutableState.update {
            it.copy(isLoaded = true, channels = lineup.channels, numbers = numbers, channelIndex = it.channelIndex.coerceIn(0, lineup.channels.size + 1))
        }
        showChoices()
    }

    private fun showChoices() = mutableState.update { current ->
        val channel = current.selectedChannel
        val shown = choices.list(channel, guide)
        val index = current.choiceIndex?.coerceAtMost(shown.lastIndex)?.takeIf { it >= 0 }
        current.copy(choices = shown, choiceIndex = index)
    }

    private fun handleChannels(current: ChannelEditorState, press: RemotePress) {
        when (press.key) {
            RemoteKey.UP -> selectChannel(current.channelIndex - 1)
            RemoteKey.DOWN -> selectChannel(current.channelIndex + 1)
            RemoteKey.RIGHT -> enterChoices()
            RemoteKey.OK, RemoteKey.HOLD_OK -> openSelected(current)
            RemoteKey.BACK -> closeEditor()
            else -> Unit
        }
    }

    private fun selectChannel(index: Int) {
        mutableState.update { it.copy(channelIndex = index.coerceIn(0, it.lastIndex)) }
        showChoices()
    }

    private fun openSelected(current: ChannelEditorState) {
        val channel = current.selectedChannel
        when {
            channel != null -> showMenu(menus.createMenu(channel))
            current.isRestoreSelected -> menus.confirmRestore()
            else -> editName(null)
        }
    }

    private fun handleChoices(current: ChannelEditorState, index: Int, press: RemotePress) {
        when (press.key) {
            RemoteKey.UP -> moveChoice(index - pace.findStep(press))
            RemoteKey.DOWN -> moveChoice(index + pace.findStep(press))
            RemoteKey.OK -> toggleChoice(current, index)
            RemoteKey.LEFT, RemoteKey.BACK -> mutableState.update { it.copy(choiceIndex = null) }
            else -> Unit
        }
    }

    private fun moveChoice(index: Int) = mutableState.update { it.copy(choiceIndex = index.coerceIn(it.choices.indices)) }

    private fun toggleChoice(current: ChannelEditorState, index: Int) {
        val channel = current.selectedChannel ?: return
        val currentGuide = guide ?: return
        val programme = current.choices[index].programme
        lineups.change { editor.toggleProgramme(it, channel.id, currentGuide, programme) }
    }

    private fun handleName(entry: NameEntry, press: RemotePress) {
        when {
            press.key == RemoteKey.BACK -> mutableState.update { it.copy(nameEntry = null) }
            press.key == RemoteKey.OK && entry.pad.action == PadAction.SAVE -> saveName(entry)
            else -> mutableState.update { it.copy(nameEntry = entry.copy(pad = entry.pad.handle(press))) }
        }
    }

    private fun saveName(entry: NameEntry) {
        if (entry.name.isEmpty()) {
            return
        }
        mutableState.update { it.copy(nameEntry = null) }
        lineups.change { applyName(it, entry) }
    }

    private fun applyName(lineup: Lineup, entry: NameEntry): Lineup {
        if (entry.channelId == null) {
            return editor.add(lineup, UUID.randomUUID().toString(), entry.name)
        }
        return editor.rename(lineup, entry.channelId, entry.name)
    }
}
