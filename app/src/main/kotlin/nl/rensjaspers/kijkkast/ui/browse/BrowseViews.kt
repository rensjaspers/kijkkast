package nl.rensjaspers.kijkkast.ui.browse

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.components.Artwork
import nl.rensjaspers.kijkkast.ui.components.DurationFormatter
import nl.rensjaspers.kijkkast.ui.components.FolderBadge
import nl.rensjaspers.kijkkast.ui.components.MediaRow
import nl.rensjaspers.kijkkast.ui.components.MediaRowSize
import nl.rensjaspers.kijkkast.ui.components.MediaTile
import nl.rensjaspers.kijkkast.ui.components.RowHighlight
import nl.rensjaspers.kijkkast.ui.components.WatchProgress
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

private val durations = DurationFormatter()
private val columnWidth = 282.dp
private val columnGap = 9.dp
private const val ROWS_ABOVE_SELECTION = 2

@Composable
fun ColumnsView(state: BrowseState, details: BrowseDetails, isActive: Boolean) {
    val firstVisible = (state.columns.size - 2).coerceAtLeast(0)
    val shift by animateDpAsState(-(columnWidth + columnGap) * firstVisible, label = "columns")
    Box(Modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal).clipToBounds()) {
        state.columns.forEachIndexed { index, column ->
            key(column.folder?.id) {
                ItemColumn(column, details, BrowseViewsLook.findHighlight(state, index, isActive), Modifier.offset { IntOffset((shift + (columnWidth + columnGap) * index).roundToPx(), 0) })
            }
        }
        Preview(state, details, Modifier.offset { IntOffset((shift + (columnWidth + columnGap) * state.columns.size).roundToPx(), 0) })
    }
}

@Composable
private fun Preview(state: BrowseState, details: BrowseDetails, modifier: Modifier) {
    val preview = state.preview
    val selected = state.current?.selectedItem ?: return
    if (preview != null) {
        key(preview.folder?.id) { ItemColumn(preview, details, RowHighlight.NONE, modifier.alpha(0.75f)) }
    } else if (!selected.isFolder) {
        VideoDetails(selected, modifier)
    }
}

@Composable
private fun ItemColumn(column: BrowseColumn, details: BrowseDetails, highlight: RowHighlight, modifier: Modifier) {
    val list = rememberLazyListState((column.selected - ROWS_ABOVE_SELECTION).coerceAtLeast(0))
    FollowSelection(list, column.selected)
    LazyColumn(modifier.width(columnWidth).fillMaxHeight(), state = list, userScrollEnabled = false, contentPadding = PaddingValues(bottom = 16.dp)) {
        itemsIndexed(column.items, key = { _, item -> item.id }) { index, item ->
            MediaRow(item, details.findArtwork(item), BrowseViewsLook.findRowHighlight(highlight, index == column.selected), MediaRowSize.compact, BrowseViewsLook.describeSize(item, details))
        }
    }
}

@Composable
private fun FollowSelection(list: LazyListState, selected: Int) {
    LaunchedEffect(selected) {
        val target = (selected - ROWS_ABOVE_SELECTION).coerceAtLeast(0)
        if (list.isScrollInProgress) {
            list.scrollToItem(target)
        } else {
            list.animateScrollToItem(target)
        }
    }
}

@Composable
private fun VideoDetails(item: MediaItem, modifier: Modifier) {
    Column(modifier.width(columnWidth), Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp))) {
            Artwork(item, isFolder = false, DETAIL_WIDTH_PX, Modifier.fillMaxSize())
            WatchProgress(item)
        }
        Text(item.name, style = TextStyles.title, color = Palette.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Text(BrowseViewsLook.describeProgress(item), style = TextStyles.body, color = Palette.muted)
        Text(item.overview.orEmpty(), style = TextStyles.meta, color = Palette.muted, maxLines = 5, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ListView(state: BrowseState, details: BrowseDetails, isActive: Boolean) {
    val column = state.current ?: return
    key(column.folder?.id) {
        val list = rememberLazyListState((column.selected - ROWS_ABOVE_SELECTION).coerceAtLeast(0))
        FollowSelection(list, column.selected)
        LazyColumn(Modifier.padding(horizontal = Spacing.screenHorizontal), state = list, userScrollEnabled = false, contentPadding = PaddingValues(bottom = 16.dp)) {
            itemsIndexed(column.items, key = { _, item -> item.id }) { index, item ->
                val highlight = BrowseViewsLook.findRowHighlight(BrowseViewsLook.findActiveHighlight(isActive), index == column.selected)
                MediaRow(item, details.findArtwork(item), highlight, MediaRowSize.wide, BrowseViewsLook.describeSize(item, details))
            }
        }
    }
}

@Composable
fun TilesView(state: BrowseState, details: BrowseDetails, isActive: Boolean) {
    val column = state.current ?: return
    key(column.folder?.id) {
        val grid = rememberLazyGridState(BrowseViewsLook.findRowStart(column.selected))
        LaunchedEffect(column.selected) { grid.animateScrollToItem(BrowseViewsLook.findRowStart(column.selected)) }
        LazyVerticalGrid(
            GridCells.Fixed(BrowsePresenter.TILES_PER_ROW),
            state = grid,
            userScrollEnabled = false,
            contentPadding = PaddingValues(start = Spacing.screenHorizontal, end = Spacing.screenHorizontal, top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(column.items, key = { _, item -> item.id }) { index, item -> Tile(item, details, isActive && index == column.selected) }
        }
    }
}

@Composable
private fun Tile(item: MediaItem, details: BrowseDetails, isFocused: Boolean) {
    MediaTile(item.name, details.findArtwork(item), item.isFolder, isFocused, 204.dp) {
        if (item.isFolder) {
            FolderBadge(details.countVideos(item))
        } else {
            WatchProgress(item)
        }
    }
}

private const val DETAIL_WIDTH_PX = 560

private object BrowseViewsLook {
    fun findRowStart(index: Int): Int = index - index % BrowsePresenter.TILES_PER_ROW

    fun findActiveHighlight(isActive: Boolean): RowHighlight = when {
        isActive -> RowHighlight.FOCUS
        else -> RowHighlight.TRAIL
    }

    fun findHighlight(state: BrowseState, index: Int, isActive: Boolean): RowHighlight {
        return findActiveHighlight(isActive && index == state.columns.lastIndex)
    }

    fun findRowHighlight(highlight: RowHighlight, isSelected: Boolean): RowHighlight = when {
        isSelected -> highlight
        else -> RowHighlight.NONE
    }

    fun describeSize(item: MediaItem, details: BrowseDetails): String = when {
        item.isFolder -> "${details.countVideos(item)}"
        else -> durations.formatLength(item.runtimeMs)
    }

    fun describeProgress(item: MediaItem): String = when {
        item.watch.positionMs > 0 -> "Verder op ${durations.formatClock(item.watch.positionMs)} van ${durations.formatClock(item.runtimeMs)}"
        item.watch.isPlayed -> "${durations.formatLength(item.runtimeMs)} · Bekeken"
        else -> durations.formatLength(item.runtimeMs)
    }
}
