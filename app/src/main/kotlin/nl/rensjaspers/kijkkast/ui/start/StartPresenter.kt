package nl.rensjaspers.kijkkast.ui.start

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.ChannelRepository
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.domain.Library
import nl.rensjaspers.kijkkast.domain.Lineup
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.components.MenuOption
import nl.rensjaspers.kijkkast.ui.components.OptionMenu
import nl.rensjaspers.kijkkast.ui.input.ScrollPace
import nl.rensjaspers.kijkkast.ui.shell.ItemActions
import nl.rensjaspers.kijkkast.ui.shell.Navigator
import nl.rensjaspers.kijkkast.ui.shell.RemoteScreen

class StartPresenter(
    scope: CoroutineScope,
    library: LibraryRepository,
    channels: ChannelRepository,
    private val actions: ItemActions,
    private val navigator: Navigator,
) : RemoteScreen {
    private val builder = StartRowsBuilder()
    private val pace = ScrollPace()
    private val mutableState = MutableStateFlow(StartState())
    val state: StateFlow<StartState> = mutableState.asStateFlow()
    val hasMenu: Boolean get() = state.value.menu != null

    init {
        val lineups = channels.data.map { it?.lineup }.distinctUntilChanged()
        scope.launch {
            combine(library.library, lineups, ::buildRows).flowOn(Dispatchers.Default).collect(::showRows)
        }
    }

    override fun handle(press: RemotePress) {
        val menu = state.value.menu
        if (menu != null) {
            menu.handle(press, ::showMenu)
        } else {
            handleRows(press)
        }
    }

    fun moveToTop(): Boolean {
        if (state.value.rowIndex == 0) {
            return false
        }
        mutableState.update { it.moveToRow(0) }
        return true
    }

    fun selectItem(item: MediaItem) = mutableState.update { it.selectItem(item.id) }

    private fun handleRows(press: RemotePress) {
        when (press.key) {
            RemoteKey.LEFT -> mutableState.update { it.moveInRow(-pace.findStep(press)) }
            RemoteKey.RIGHT -> mutableState.update { it.moveInRow(pace.findStep(press)) }
            RemoteKey.UP -> moveUp(press)
            RemoteKey.DOWN -> mutableState.update { it.moveToRow(it.rowIndex + 1) }
            RemoteKey.OK, RemoteKey.PLAY_PAUSE -> state.value.selectedTile?.let(::open)
            RemoteKey.HOLD_OK -> state.value.selectedTile?.let { showMenu(createMenu(it)) }
            else -> Unit
        }
    }

    private fun buildRows(library: Library?, lineup: Lineup?): List<StartRow> {
        if (library == null) {
            return emptyList()
        }
        return builder.build(library, lineup)
    }

    private fun showRows(rows: List<StartRow>) {
        if (rows.isEmpty()) {
            mutableState.value = StartState()
        } else {
            mutableState.update { it.replaceRows(rows) }
        }
    }

    private fun showMenu(menu: OptionMenu?) = mutableState.update { it.copy(menu = menu) }

    private fun createMenu(tile: StartTile): OptionMenu = when (tile) {
        is StartTile.ItemTile -> actions.createMenuWithFolder(tile.item)
        is StartTile.ChannelTile -> createChannelMenu(tile)
    }

    private fun createChannelMenu(tile: StartTile.ChannelTile): OptionMenu = OptionMenu(
        tile.onAir.channel.name,
        listOf(
            MenuOption("Kijken") { open(tile) },
            MenuOption("Zenders instellen") { navigator.askPin(navigator::openChannelSettings) },
        ),
    )

    private fun moveUp(press: RemotePress) {
        if (state.value.rowIndex > 0) {
            mutableState.update { it.moveToRow(it.rowIndex - 1) }
        } else if (!press.isRepeat) {
            navigator.moveToTabs()
        }
    }

    private fun open(tile: StartTile) {
        when (tile) {
            is StartTile.ChannelTile -> navigator.watchChannel(tile.onAir.channel.id)
            is StartTile.ItemTile -> openItem(tile.item)
        }
    }

    private fun openItem(item: MediaItem) {
        if (item.isFolder) {
            navigator.openFolder(item)
        } else {
            actions.playVideo(item)
        }
    }
}
