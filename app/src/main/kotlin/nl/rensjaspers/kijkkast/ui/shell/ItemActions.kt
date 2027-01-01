package nl.rensjaspers.kijkkast.ui.shell

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.SortOrder
import nl.rensjaspers.kijkkast.playback.QueueFactory
import nl.rensjaspers.kijkkast.ui.components.DurationFormatter
import nl.rensjaspers.kijkkast.ui.components.MenuOption
import nl.rensjaspers.kijkkast.ui.components.OptionMenu
import nl.rensjaspers.kijkkast.ui.components.VideoCountLabel

class ItemActions(private val repository: LibraryRepository, private val queues: QueueFactory, private val navigator: Navigator) {
    private val durations = DurationFormatter()

    fun playVideo(video: MediaItem, order: SortOrder = SortOrder.IN_ORDER, isResuming: Boolean = true) {
        queues.createAround(video, order)?.let { navigator.play(it, isResuming) }
    }

    fun playAll(folder: MediaItem, order: SortOrder = SortOrder.IN_ORDER) {
        queues.createFromFolder(folder, order)?.let { navigator.play(it, isResuming = false) }
    }

    fun shuffle(folder: MediaItem, order: SortOrder = SortOrder.IN_ORDER) {
        queues.createShuffled(folder, order)?.let { navigator.play(it, isResuming = false) }
    }

    fun createMenu(item: MediaItem, order: SortOrder = SortOrder.IN_ORDER): OptionMenu {
        return OptionMenu(item.name, listOptions(item, order), subtitle = describeContents(item))
    }

    fun createMenuWithFolder(item: MediaItem): OptionMenu {
        val menu = createMenu(item)
        val folder = item.parentId?.let { repository.library.value?.find(it) }
        if (item.isFolder || folder == null) {
            return menu
        }
        return menu.copy(options = menu.options + MenuOption("Map ${folder.name} openen") { navigator.openFolder(folder) })
    }

    private fun describeContents(item: MediaItem): String? {
        val library = repository.library.value?.takeIf { item.isFolder } ?: return null
        val size = VideoCountLabel.describe(library.listVideosUnder(item).size)
        if (library.listChildren(item.id).any { it.isFolder }) {
            return "$size, ook uit alle submappen"
        }
        return size
    }

    private fun listOptions(item: MediaItem, order: SortOrder): List<MenuOption> = when {
        item.isFolder -> listFolderOptions(item, order)
        item.watch.positionMs > 0 -> listStartedOptions(item, order)
        else -> listOf(MenuOption("Afspelen") { playVideo(item, order) })
    }

    private fun listFolderOptions(folder: MediaItem, order: SortOrder): List<MenuOption> = listOf(
        MenuOption("Alles afspelen", icon = Icons.Rounded.PlayArrow) { playAll(folder, order) },
        MenuOption("Shuffle", icon = Icons.Rounded.Shuffle) { shuffle(folder, order) },
    )

    private fun listStartedOptions(item: MediaItem, order: SortOrder): List<MenuOption> = listOf(
        MenuOption("Verder op ${durations.formatClock(item.watch.positionMs)}") { playVideo(item, order) },
        MenuOption("Vanaf het begin") { playVideo(item, order, isResuming = false) },
    )
}
