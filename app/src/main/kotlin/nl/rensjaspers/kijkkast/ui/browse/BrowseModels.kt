package nl.rensjaspers.kijkkast.ui.browse

import nl.rensjaspers.kijkkast.data.ViewMode
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.SortOrder
import nl.rensjaspers.kijkkast.ui.components.OptionMenu

data class BrowseColumn(val folder: MediaItem?, val items: List<MediaItem>, val selected: Int) {
    val selectedItem: MediaItem? get() = items.getOrNull(selected)
}

enum class ToolbarButton { PLAY_ALL, SHUFFLE, SORT, VIEW }

data class BrowseState(
    val columns: List<BrowseColumn> = emptyList(),
    val preview: BrowseColumn? = null,
    val viewMode: ViewMode = ViewMode.COLUMNS,
    val sortOrder: SortOrder = SortOrder.IN_ORDER,
    val toolbarFocus: ToolbarButton? = null,
    val toolbarButtons: List<ToolbarButton> = emptyList(),
    val menu: OptionMenu? = null,
    val isAtEntrance: Boolean = false,
) {
    val current: BrowseColumn? get() = columns.lastOrNull()
    val hasItems: Boolean get() = current?.items.orEmpty().isNotEmpty()

    fun focusItems(): BrowseState = copy(toolbarFocus = toolbarButtons.firstOrNull().takeUnless { hasItems })
}
