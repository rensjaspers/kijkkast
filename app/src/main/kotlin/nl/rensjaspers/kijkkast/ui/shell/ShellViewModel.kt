package nl.rensjaspers.kijkkast.ui.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.AppContainer
import nl.rensjaspers.kijkkast.BuildConfig
import nl.rensjaspers.kijkkast.data.Session
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.ui.browse.BrowsePresenter
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.login.LoginPresenter
import nl.rensjaspers.kijkkast.ui.player.PlayerPresenter
import nl.rensjaspers.kijkkast.ui.search.SearchPresenter
import nl.rensjaspers.kijkkast.ui.settings.ChannelEditorPresenter
import nl.rensjaspers.kijkkast.ui.settings.SettingsActions
import nl.rensjaspers.kijkkast.ui.settings.SettingsPresenter
import nl.rensjaspers.kijkkast.ui.start.StartPresenter
import nl.rensjaspers.kijkkast.ui.tv.TvPresenter

enum class Tab { START, TV, FOLDERS, SEARCH, SETTINGS }

enum class ShellEvent { START_VOICE_INPUT, CLOSE_APP }

data class ShellState(
    val tab: Tab = Tab.START,
    val focusedTab: Tab? = null,
    val login: LoginPresenter? = null,
    val player: PlayerPresenter? = null,
    val tv: TvPresenter? = null,
    val channelEditor: ChannelEditorPresenter? = null,
    val pinPrompt: PinPrompt? = null,
    val isLoading: Boolean = false,
    val hasLoadFailed: Boolean = false,
    val isExitHintVisible: Boolean = false,
)

class ShellViewModel(private val container: AppContainer, isVoiceAvailable: Boolean) : ViewModel(), Navigator, SettingsActions {
    private val mutableState = MutableStateFlow(ShellState())
    private val isInForeground = MutableStateFlow(false)
    private val mutableEvents = MutableSharedFlow<ShellEvent>(extraBufferCapacity = 1)
    private val playback = PlaybackFactory(container, viewModelScope, this)
    private val loader = LibraryLoader(container.library, container.channels, container.lineups, container.overviews, viewModelScope, mutableState, ::showLoadedContent)
    private val pinGate = PinGate(container.settings, mutableState)
    private val exitGuard = ExitGuard(viewModelScope, mutableState) { mutableEvents.tryEmit(ShellEvent.CLOSE_APP) }
    private val actions = ItemActions(container.library, container.queues, this)
    private val resumer = PlaybackResumer(container.leftPlayback, container.library, ::openPlayer, ::openTv)
    val tabs = TabContents(container.overviews, container.library)
    private var tabBeforeFolders = Tab.START
    val state: StateFlow<ShellState> = mutableState.asStateFlow()
    val events: SharedFlow<ShellEvent> = mutableEvents.asSharedFlow()
    val start = StartPresenter(viewModelScope, container.overviews, actions, this)
    val browse = BrowsePresenter(viewModelScope, container.library, container.settings, actions, this)
    val search = SearchPresenter(viewModelScope, container.library, actions, this, isVoiceAvailable) { mutableEvents.tryEmit(ShellEvent.START_VOICE_INPUT) }
    val settings = SettingsPresenter(viewModelScope, container.settings, this, this)
    private val lastPlayed = LastPlayedSelector(start, browse, search)
    val images = container.libraryGateway

    init {
        viewModelScope.launch { container.connection.session.collect(::handleSession) }
    }

    fun handle(press: RemotePress) {
        val current = state.value
        when {
            current.pinPrompt != null -> pinGate.handle(current.pinPrompt, press)
            current.player != null -> current.player.handle(press)
            current.tv != null -> current.tv.handle(press)
            current.login != null -> handleLogin(press)
            current.hasLoadFailed -> handleFailure(press)
            else -> handleContent(current, press)
        }
    }

    private fun handleContent(current: ShellState, press: RemotePress) {
        when {
            current.channelEditor != null -> current.channelEditor.handle(press)
            current.focusedTab != null -> handleTabs(current.focusedTab, press)
            else -> handleTab(current.tab, press)
        }
    }

    fun handleForeground() {
        isInForeground.value = true
        resumePlayback()
        loader.refreshIfOld()
    }

    fun handleBackground() {
        isInForeground.value = false
        if (state.value.player != null || state.value.tv != null) {
            resumer.remember(state.value)
            closePlayback()
        }
        leaveWaitingTv()
        mutableState.update { it.copy(pinPrompt = null) }
        if (pinGate.isLocked && state.value.tab == Tab.SETTINGS) {
            closeChannelEditor()
            openStart()
        }
    }

    override fun play(queue: PlaybackQueue, isResuming: Boolean) {
        openPlayer(queue).playback.start(isResuming)
    }

    private fun openPlayer(queue: PlaybackQueue): PlayerPresenter {
        val player = playback.createPlayer(queue)
        mutableState.update { it.copy(player = player) }
        return player
    }

    override fun openFolder(folder: MediaItem) {
        browse.openFolder(folder)
        tabBeforeFolders = state.value.tab.takeUnless { it == Tab.FOLDERS } ?: Tab.START
        showTab(Tab.FOLDERS)
    }

    override fun watchChannel(channelId: String?) {
        val tv = openTv()
        if (tv == null) {
            showTab(Tab.TV)
            return
        }
        tv.start(channelId)
    }

    private fun openTv(): TvPresenter? {
        val tv = playback.createTv() ?: return null
        leaveTabWithoutContent()
        mutableState.update { it.copy(tv = tv, focusedTab = null) }
        return tv
    }

    override fun moveToTabs() = mutableState.update { it.copy(focusedTab = it.tab) }

    override fun openStart() = showTab(Tab.START)

    override fun leaveFolders() = showTab(tabBeforeFolders)

    override fun closePlayback() {
        val closing = state.value
        mutableState.update { it.copy(player = null, tv = null, focusedTab = it.focusedTab ?: tabs.findEntryFocus(it.tab)) }
        closing.player?.let {
            lastPlayed.select(closing.tab, it.playback.queue.value.current)
            it.close()
        }
        closing.tv?.close()
    }

    override fun openChannelSettings() {
        closePlayback()
        val editor = ChannelEditorPresenter(viewModelScope, container.overviews, container.lineups, ::closeChannelEditor)
        mutableState.update { it.copy(tab = Tab.SETTINGS, focusedTab = null, channelEditor = editor) }
    }

    override fun askPin(proceed: () -> Unit) = pinGate.ask(proceed)

    override fun refreshLibrary() {
        openStart()
        loader.refresh()
    }

    override fun choosePin() = pinGate.choose()

    override fun logOut() = container.connection.logOut()

    private fun handleSession(session: Session?) {
        endSessionWork()
        if (session != null) {
            mutableState.value = ShellState(focusedTab = Tab.START)
            loader.refresh()
            return
        }
        resumer.forget()
        viewModelScope.launch { container.imageCaches.clear() }
        val serverUrl = container.sessionStore.loadServerUrl() ?: BuildConfig.DEFAULT_SERVER_URL
        mutableState.value = ShellState(login = LoginPresenter(viewModelScope, container.connection, isInForeground, serverUrl))
    }

    private fun endSessionWork() {
        closePlayback()
        closeChannelEditor()
        search.clear()
        container.sessionWork.cancelAll()
        loader.clear()
    }

    private fun showLoadedContent() {
        val tab = state.value.tab
        when {
            tab == Tab.TV && state.value.focusedTab == tab -> watchChannel(null)
            tab == Tab.TV -> mutableState.update { it.copy(tab = Tab.START) }
            tab == state.value.focusedTab || tabs.isWithoutItems(tab) -> showTab(tab)
        }
        resumePlayback()
    }

    private fun resumePlayback() {
        if (isInForeground.value && container.overviews.overview.value != null) {
            resumer.resume(state.value)
        }
    }

    private fun leaveWaitingTv() {
        if (state.value.tab == Tab.TV) {
            openStart()
        }
    }

    private fun leaveTabWithoutContent() {
        if (state.value.tab == Tab.TV || state.value.tab == Tab.SETTINGS) {
            openStart()
        }
    }

    private fun handleLogin(press: RemotePress) {
        if (press.key == RemoteKey.BACK) {
            exitGuard.leaveApp()
        }
    }

    private fun handleFailure(press: RemotePress) {
        when (press.key) {
            RemoteKey.OK -> loader.refresh()
            RemoteKey.BACK -> exitGuard.leaveApp()
            else -> Unit
        }
    }

    private fun handleTabs(focused: Tab, press: RemotePress) {
        when (press.key) {
            RemoteKey.LEFT -> focusTab(focused.ordinal - 1)
            RemoteKey.RIGHT -> focusTab(focused.ordinal + 1)
            RemoteKey.OK -> openTab(focused)
            RemoteKey.DOWN -> showTab(state.value.tab)
            RemoteKey.BACK -> leaveTabs()
            else -> Unit
        }
    }

    private fun focusTab(index: Int) = mutableState.update { it.copy(focusedTab = Tab.entries[index.coerceIn(Tab.entries.indices)]) }

    private fun openTab(tab: Tab) {
        when (tab) {
            Tab.TV -> watchChannel(null)
            Tab.SETTINGS -> askPin { showTab(tab) }
            Tab.FOLDERS -> openFolders()
            else -> showTab(tab)
        }
    }

    private fun openFolders() {
        browse.openRoot()
        tabBeforeFolders = Tab.START
        showTab(Tab.FOLDERS)
    }

    private fun showTab(tab: Tab) = mutableState.update { it.copy(tab = tab, focusedTab = tabs.findEntryFocus(tab)) }

    private fun leaveTabs() {
        if (state.value.tab == Tab.START) {
            exitGuard.leaveApp()
        } else {
            openStart()
        }
    }

    private fun handleTab(tab: Tab, press: RemotePress) {
        when (tab) {
            Tab.START, Tab.TV -> handleStart(press)
            Tab.FOLDERS -> browse.handle(press)
            Tab.SEARCH -> search.handle(press)
            Tab.SETTINGS -> settings.handle(press)
        }
    }

    private fun handleStart(press: RemotePress) {
        if (press.key != RemoteKey.BACK || start.hasMenu) {
            start.handle(press)
        } else if (!start.moveToTop()) {
            exitGuard.leaveApp()
        }
    }

    private fun closeChannelEditor() {
        state.value.channelEditor?.release()
        mutableState.update { it.copy(channelEditor = null) }
    }
}
