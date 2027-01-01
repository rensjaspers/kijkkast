package nl.rensjaspers.kijkkast.ui.browse

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.data.Settings
import nl.rensjaspers.kijkkast.data.SettingsStore
import nl.rensjaspers.kijkkast.data.ViewMode
import nl.rensjaspers.kijkkast.domain.Library
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.components.MenuOption
import nl.rensjaspers.kijkkast.ui.components.OptionMenu
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.input.ScrollPace
import nl.rensjaspers.kijkkast.ui.shell.ItemActions
import nl.rensjaspers.kijkkast.ui.shell.Navigator
import nl.rensjaspers.kijkkast.ui.shell.RemoteScreen

class BrowsePresenter(
    private val scope: CoroutineScope,
    private val repository: LibraryRepository,
    private val settings: SettingsStore,
    private val actions: ItemActions,
    private val navigator: Navigator,
) : RemoteScreen {
    private val pace = ScrollPace()
    private val menus = BrowseMenus(settings)
    private val mutableState = MutableStateFlow(BrowseState())
    private var trail = FolderTrail()
    private var openedFolderId: String? = null
    private var previewUpdate: Job? = null
    val state: StateFlow<BrowseState> = mutableState.asStateFlow()
    val details = BrowseDetails(
        findArtwork = { item -> repository.library.value?.findArtwork(item) },
        countVideos = { folder -> repository.library.value?.listVideosUnder(folder)?.size ?: 0 },
    )

    init {
        scope.launch {
            combine(repository.library, settings.settings.distinctUntilChangedBy { it.viewMode to it.sortOrder }, ::Pair).collect { (library, current) -> showLibrary(library, current) }
        }
    }

    fun openFolder(folder: MediaItem) {
        val library = repository.library.value ?: return
        trail = trail.openPath(library, folder)
        openedFolderId = folder.id
        focusContent()
        refresh()
    }

    fun openRoot() {
        openedFolderId = null
        mutableState.update { it.copy(isAtEntrance = false) }
    }

    fun showVideo(video: MediaItem) {
        val library = repository.library.value ?: return
        trail = trail.showVideo(library, video)
        focusContent()
        refresh()
    }

    override fun handle(press: RemotePress) {
        val current = state.value
        when {
            current.menu != null -> current.menu.handle(press, ::showMenu)
            current.toolbarFocus != null -> handleToolbar(current.toolbarFocus, press)
            else -> handleContent(press)
        }
    }

    private fun focusToolbar() = mutableState.update { it.copy(toolbarFocus = it.toolbarButtons.firstOrNull()) }

    private fun focusContent() = mutableState.update { it.copy(menu = null).focusItems() }

    private fun showMenu(menu: OptionMenu?) = mutableState.update { it.copy(menu = menu) }

    private fun openItemMenu(item: MediaItem) {
        val menu = actions.createMenu(item, state.value.sortOrder)
        showMenu(menu.copy(options = menu.options + MenuOption("Naar de knoppen bovenaan") { focusToolbar() }))
    }

    private fun handleToolbar(focus: ToolbarButton, press: RemotePress) {
        when (press.key) {
            RemoteKey.LEFT -> moveToolbar(focus, -1)
            RemoteKey.RIGHT -> moveToolbar(focus, 1)
            RemoteKey.UP -> leaveToolbarUpwards(press)
            RemoteKey.DOWN -> focusContent()
            RemoteKey.BACK -> leaveToolbar()
            RemoteKey.OK -> runToolbar(focus)
            else -> Unit
        }
    }

    private fun leaveToolbar() {
        if (!state.value.hasItems) {
            goBack()
        }
        focusContent()
    }

    private fun leaveToolbarUpwards(press: RemotePress) {
        if (!press.isRepeat) {
            focusContent()
            navigator.moveToTabs()
        }
    }

    private fun moveToolbar(focus: ToolbarButton, step: Int) = mutableState.update {
        val index = (it.toolbarButtons.indexOf(focus) + step).coerceIn(it.toolbarButtons.indices)
        it.copy(toolbarFocus = it.toolbarButtons[index])
    }

    private fun runToolbar(button: ToolbarButton) {
        val folder = state.value.current?.folder
        when (button) {
            ToolbarButton.PLAY_ALL -> folder?.let { actions.playAll(it, state.value.sortOrder) }
            ToolbarButton.SHUFFLE -> folder?.let { actions.shuffle(it, state.value.sortOrder) }
            ToolbarButton.SORT -> showMenu(menus.createSortMenu(state.value.sortOrder))
            ToolbarButton.VIEW -> showMenu(menus.createViewMenu(state.value.viewMode))
        }
    }

    private fun handleContent(press: RemotePress) {
        when (press.key) {
            RemoteKey.UP -> moveUp(press)
            RemoteKey.DOWN -> moveVertically(press, 1)
            RemoteKey.LEFT -> handleLeft(press)
            RemoteKey.RIGHT -> handleRight(press)
            RemoteKey.OK, RemoteKey.PLAY_PAUSE -> openSelected()
            RemoteKey.HOLD_OK -> state.value.current?.selectedItem?.let(::openItemMenu)
            RemoteKey.BACK -> goBack()
            else -> Unit
        }
    }

    private fun moveUp(press: RemotePress) {
        val column = state.value.current
        if (column == null || ItemGrid(column.items.size, findRowSize()).isInFirstRow(column.selected)) {
            leaveUpwards(press)
        } else {
            moveVertically(press, -1)
        }
    }

    private fun moveVertically(press: RemotePress, direction: Int) {
        val column = state.value.current?.takeIf { it.items.isNotEmpty() } ?: return
        val grid = ItemGrid(column.items.size, findRowSize())
        select(grid.moveRows(column.selected, direction * pace.findStep(press)))
    }

    private fun leaveUpwards(press: RemotePress) {
        when {
            press.isRepeat -> Unit
            state.value.toolbarButtons.isEmpty() -> navigator.moveToTabs()
            else -> focusToolbar()
        }
    }

    private fun findRowSize(): Int {
        if (state.value.viewMode == ViewMode.TILES) {
            return TILES_PER_ROW
        }
        return 1
    }

    private fun handleLeft(press: RemotePress) {
        val selected = state.value.current?.selected ?: 0
        if (state.value.viewMode != ViewMode.TILES) {
            leaveFolder(press)
        } else if (selected % TILES_PER_ROW > 0) {
            select(selected - 1)
        }
    }

    private fun handleRight(press: RemotePress) {
        val column = state.value.current ?: return
        if (state.value.viewMode != ViewMode.TILES) {
            column.selectedItem?.takeIf { it.isFolder && !press.isRepeat }?.let(::enterFolder)
        } else if (column.selected % TILES_PER_ROW < TILES_PER_ROW - 1) {
            select(column.selected + 1)
        }
    }

    private fun leaveFolder(press: RemotePress) {
        if (trail.depth > 1 && !press.isRepeat) {
            closeFolder()
        }
    }

    private fun goBack() {
        if (trail.depth == 1 || state.value.isAtEntrance) {
            navigator.leaveFolders()
        } else {
            closeFolder()
        }
    }

    private fun closeFolder() {
        if (isAtEntrance()) {
            openedFolderId = null
        }
        trail = trail.leave()
        refresh()
    }

    private fun select(index: Int) {
        val column = state.value.current ?: return
        val item = column.items.getOrNull(index) ?: return
        trail = trail.select(item.id)
        mutableState.update { it.copy(columns = it.columns.dropLast(1) + column.copy(selected = index)) }
        schedulePreview()
    }

    private fun openSelected() {
        val item = state.value.current?.selectedItem ?: return
        if (item.isFolder) {
            enterFolder(item)
        } else {
            actions.playVideo(item, state.value.sortOrder)
        }
    }

    private fun enterFolder(folder: MediaItem) {
        trail = trail.enter(folder)
        refresh()
    }

    private fun refresh() = repository.library.value?.let { rebuild(it, settings.settings.value) }

    private fun showLibrary(library: Library?, current: Settings) {
        if (library == null) {
            trail = FolderTrail()
            openedFolderId = null
            mutableState.value = BrowseState()
            return
        }
        rebuild(library, current)
    }

    private fun rebuild(library: Library, current: Settings) {
        trail = trail.keepExisting(library)
        val columns = trail.buildColumns(library, current.sortOrder)
        mutableState.update { it.copy(columns = columns, viewMode = current.viewMode, sortOrder = current.sortOrder, isAtEntrance = isAtEntrance()) }
        showToolbar(listToolbarButtons(columns.last()))
        showPreview()
    }

    private fun isAtEntrance(): Boolean = openedFolderId != null && trail.folderIds.last() == openedFolderId

    private fun showToolbar(buttons: List<ToolbarButton>) = mutableState.update {
        val shown = it.copy(toolbarButtons = buttons)
        if (shown.hasItems && it.toolbarFocus in buttons) {
            return@update shown
        }
        shown.focusItems()
    }

    private fun listToolbarButtons(column: BrowseColumn): List<ToolbarButton> {
        if (column.folder == null) {
            return listOf(ToolbarButton.SORT, ToolbarButton.VIEW)
        }
        return ToolbarButton.entries
    }

    private fun schedulePreview() {
        previewUpdate?.cancel()
        previewUpdate = scope.launch {
            delay(PREVIEW_DELAY_MS)
            showPreview()
        }
    }

    private fun showPreview() {
        val library = repository.library.value ?: return
        val folder = state.value.current?.selectedItem?.takeIf { it.isFolder }
        val preview = folder?.let { trail.buildColumn(library, it.id, state.value.sortOrder) }
        mutableState.update { it.copy(preview = preview) }
    }

    companion object {
        const val TILES_PER_ROW = 4
        private const val PREVIEW_DELAY_MS = 180L
    }
}
