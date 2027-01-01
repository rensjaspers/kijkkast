package nl.rensjaspers.kijkkast.ui.search

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.domain.Library
import nl.rensjaspers.kijkkast.domain.LibrarySearcher
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.components.OptionMenu
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.input.ScrollPace
import nl.rensjaspers.kijkkast.ui.shell.ItemActions
import nl.rensjaspers.kijkkast.ui.shell.Navigator
import nl.rensjaspers.kijkkast.ui.shell.RemoteScreen

data class SearchResult(val item: MediaItem, val artwork: MediaItem?, val path: String)

data class SearchState(
    val pad: LetterPad = LetterPad(),
    val results: List<SearchResult> = emptyList(),
    val resultIndex: Int? = null,
    val isVoiceAvailable: Boolean = false,
    val isVoiceFocused: Boolean = false,
    val menu: OptionMenu? = null,
    val isLibraryLoaded: Boolean = false,
)

@OptIn(FlowPreview::class)
class SearchPresenter(
    private val scope: CoroutineScope,
    private val repository: LibraryRepository,
    private val actions: ItemActions,
    private val navigator: Navigator,
    isVoiceAvailable: Boolean,
    private val startVoiceInput: () -> Unit,
) : RemoteScreen {
    private val pace = ScrollPace()
    private val mutableState = MutableStateFlow(SearchState(isVoiceAvailable = isVoiceAvailable))
    val state: StateFlow<SearchState> = mutableState.asStateFlow()

    init {
        scope.launch { updateResults() }
    }

    fun fillIn(text: String) = mutableState.update { it.copy(pad = it.pad.copy(text = text.lowercase())) }

    fun clear() = mutableState.update { SearchState(isVoiceAvailable = it.isVoiceAvailable) }

    override fun handle(press: RemotePress) {
        val current = state.value
        when {
            current.menu != null -> current.menu.handle(press, ::showMenu)
            press.key == RemoteKey.BACK -> goBack(current)
            current.resultIndex != null -> handleResults(current, current.resultIndex, press)
            current.isVoiceFocused -> handleVoice(press)
            else -> handlePad(current, press)
        }
    }

    fun selectItem(item: MediaItem) = mutableState.update { current ->
        val index = current.results.indexOfFirst { it.item.id == item.id }
        current.copy(resultIndex = index.takeIf { it >= 0 } ?: current.resultIndex)
    }

    private fun showMenu(menu: OptionMenu?) = mutableState.update { it.copy(menu = menu) }

    private fun goBack(current: SearchState) {
        if (current.resultIndex != null) {
            mutableState.update { it.copy(resultIndex = null) }
        } else {
            navigator.openStart()
        }
    }

    private fun handleVoice(press: RemotePress) {
        when (press.key) {
            RemoteKey.OK -> startVoiceInput()
            RemoteKey.DOWN -> mutableState.update { it.copy(isVoiceFocused = false) }
            RemoteKey.UP -> leaveVoiceUpwards(press)
            RemoteKey.RIGHT -> enterResults()
            else -> Unit
        }
    }

    private fun handlePad(current: SearchState, press: RemotePress) {
        when {
            press.key == RemoteKey.RIGHT && current.pad.isAtRightEdge -> enterResults()
            press.key == RemoteKey.UP && current.pad.isAtTop -> leaveUpwards(press)
            else -> mutableState.update { it.copy(pad = it.pad.handle(press)) }
        }
    }

    private fun leaveUpwards(press: RemotePress) {
        when {
            press.isRepeat -> Unit
            state.value.isVoiceAvailable -> mutableState.update { it.copy(isVoiceFocused = true) }
            else -> navigator.moveToTabs()
        }
    }

    private fun leaveVoiceUpwards(press: RemotePress) {
        if (!press.isRepeat) {
            navigator.moveToTabs()
        }
    }

    private fun enterResults() = mutableState.update {
        if (it.results.isEmpty()) {
            return@update it
        }
        it.copy(resultIndex = 0, isVoiceFocused = false)
    }

    private fun handleResults(current: SearchState, index: Int, press: RemotePress) {
        when (press.key) {
            RemoteKey.LEFT -> mutableState.update { it.copy(resultIndex = null) }
            RemoteKey.UP -> moveUpInResults(index, press)
            RemoteKey.DOWN -> moveInResults(index + pace.findStep(press))
            RemoteKey.OK, RemoteKey.PLAY_PAUSE -> open(current.results[index].item)
            RemoteKey.HOLD_OK -> showMenu(actions.createMenuWithFolder(current.results[index].item))
            else -> Unit
        }
    }

    private fun moveUpInResults(index: Int, press: RemotePress) {
        if (index > 0) {
            moveInResults(index - pace.findStep(press))
        } else if (!press.isRepeat) {
            navigator.moveToTabs()
        }
    }

    private fun moveInResults(index: Int) = mutableState.update { it.copy(resultIndex = index.coerceIn(it.results.indices)) }

    private fun open(item: MediaItem) {
        if (item.isFolder) {
            navigator.openFolder(item)
        } else {
            actions.playVideo(item)
        }
    }

    private suspend fun updateResults() {
        val searchers = repository.library.runningFold(null, ::advance)
        val queries = state.map { it.pad.text }.distinctUntilChanged().debounce(TYPING_PAUSE_MS)
        combine(searchers, queries) { searcher, query -> searcher?.let { search(it.first, it.second, query) } }
            .flowOn(Dispatchers.Default)
            .collectLatest(::showResults)
    }

    private fun advance(previous: Pair<Library, LibrarySearcher>?, library: Library?): Pair<Library, LibrarySearcher>? {
        if (library == null) {
            return null
        }
        return library to (previous?.second?.takeIf { it.structure === library.structure } ?: LibrarySearcher(library))
    }

    private fun search(library: Library, searcher: LibrarySearcher, query: String): List<SearchResult> {
        return searcher.search(query).mapNotNull { library.find(it.id) }.map { item ->
            SearchResult(item, library.findArtwork(item), library.listAncestors(item.id).joinToString(" › ") { it.name })
        }
    }

    private fun showResults(results: List<SearchResult>?) = mutableState.update {
        if (results == null) {
            return@update it.copy(results = emptyList(), resultIndex = null, isLibraryLoaded = false)
        }
        val index = it.resultIndex?.coerceAtMost(results.lastIndex)?.takeIf { index -> index >= 0 }
        it.copy(results = results, resultIndex = index, isLibraryLoaded = true)
    }

    private companion object {
        const val TYPING_PAUSE_MS = 120L
    }
}
