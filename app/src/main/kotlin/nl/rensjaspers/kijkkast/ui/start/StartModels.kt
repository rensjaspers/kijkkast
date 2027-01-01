package nl.rensjaspers.kijkkast.ui.start

import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.OnAirChannel
import nl.rensjaspers.kijkkast.ui.components.OptionMenu

sealed interface StartTile {
    val id: String
    val artwork: MediaItem?

    data class ItemTile(val item: MediaItem, override val artwork: MediaItem?, val path: String, val videoCount: Int) : StartTile {
        override val id: String get() = item.id
    }

    data class ChannelTile(val onAir: OnAirChannel) : StartTile {
        override val id: String get() = onAir.channel.id
        override val artwork: MediaItem? get() = onAir.artwork
    }
}

data class StartRow(val id: String, val title: String, val tiles: List<StartTile>)

data class StartState(
    val rows: List<StartRow> = emptyList(),
    val rowIndex: Int = 0,
    val selectedIds: Map<String, String> = emptyMap(),
    val menu: OptionMenu? = null,
) {
    val selectedTile: StartTile? get() = rows.getOrNull(rowIndex)?.let { it.tiles.getOrNull(findSelectedIndex(it)) }

    fun findSelectedIndex(row: StartRow): Int = row.tiles.indexOfFirst { it.id == selectedIds[row.id] }.coerceAtLeast(0)

    fun moveInRow(step: Int): StartState {
        val row = rows.getOrNull(rowIndex) ?: return this
        val index = (findSelectedIndex(row) + step).coerceIn(row.tiles.indices)
        return copy(selectedIds = selectedIds + (row.id to row.tiles[index].id))
    }

    fun moveToRow(index: Int): StartState = copy(rowIndex = index.coerceIn(0, rows.lastIndex.coerceAtLeast(0)))

    fun selectItem(id: String): StartState {
        val row = rows.getOrNull(rowIndex)?.takeIf { row -> row.tiles.any { it.id == id } } ?: return this
        return copy(selectedIds = selectedIds + (row.id to id))
    }

    fun replaceRows(changed: List<StartRow>): StartState {
        val currentId = rows.getOrNull(rowIndex)?.id
        val index = changed.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        return copy(rows = changed, rowIndex = index, selectedIds = keepPositions(changed))
    }

    private fun keepPositions(changed: List<StartRow>): Map<String, String> {
        val previous = rows.associateBy { it.id }
        return changed.associate { row -> row.id to findNearestId(row, previous[row.id]) }
    }

    private fun findNearestId(row: StartRow, previous: StartRow?): String {
        val selectedId = selectedIds[row.id]
        if (previous == null || row.tiles.any { it.id == selectedId }) {
            return selectedId ?: row.tiles.first().id
        }
        return row.tiles[findSelectedIndex(previous).coerceAtMost(row.tiles.lastIndex)].id
    }
}
