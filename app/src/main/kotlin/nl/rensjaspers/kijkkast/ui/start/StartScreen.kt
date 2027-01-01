package nl.rensjaspers.kijkkast.ui.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.components.ChannelBadge
import nl.rensjaspers.kijkkast.ui.components.DurationFormatter
import nl.rensjaspers.kijkkast.ui.components.FolderBadge
import nl.rensjaspers.kijkkast.ui.components.FollowSelection
import nl.rensjaspers.kijkkast.ui.components.KeyHints
import nl.rensjaspers.kijkkast.ui.components.KeyHint
import nl.rensjaspers.kijkkast.ui.components.MediaTile
import nl.rensjaspers.kijkkast.ui.components.MenuOverlay
import nl.rensjaspers.kijkkast.ui.components.SettledArtwork
import nl.rensjaspers.kijkkast.ui.components.VideoCountLabel
import nl.rensjaspers.kijkkast.ui.components.WatchProgress
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

private val durations = DurationFormatter()
private val sideFade = Brush.horizontalGradient(0.1f to Palette.background, 0.7f to Color.Transparent)
private val bottomFade = Brush.verticalGradient(0.6f to Color.Transparent, 1f to Palette.background)

@Composable
fun StartScreen(presenter: StartPresenter, isActive: Boolean) {
    val state by presenter.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Hero(state.selectedTile, isActive)
            TileRows(state, isActive)
        }
        state.menu?.let { MenuOverlay(it) }
    }
}

@Composable
private fun Hero(tile: StartTile?, isActive: Boolean) {
    Box(Modifier.fillMaxWidth().height(126.dp)) {
        if (tile != null) {
            HeroArtwork(tile.artwork, Modifier.align(Alignment.CenterEnd))
            HeroText(tile, isActive, Modifier.align(Alignment.CenterStart).padding(start = Spacing.screenHorizontal).width(540.dp))
        }
    }
}

@Composable
private fun HeroArtwork(artwork: MediaItem?, modifier: Modifier) {
    Box(modifier.width(460.dp).fillMaxHeight()) {
        SettledArtwork(artwork, HERO_WIDTH_PX, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(sideFade))
        Box(Modifier.fillMaxSize().background(bottomFade))
    }
}

@Composable
private fun HeroText(tile: StartTile, isActive: Boolean, modifier: Modifier) {
    Column(modifier, Arrangement.spacedBy(4.dp)) {
        Text(StartScreenLook.findTitle(tile), style = TextStyles.display, color = Palette.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(StartScreenLook.describe(tile), style = TextStyles.body, color = Palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        KeyHint(StartScreenLook.describeKeys(tile, isActive))
    }
}

@Composable
private fun TileRows(state: StartState, isActive: Boolean) {
    val list = rememberLazyListState()
    FollowSelection(list, state.rowIndex)
    LazyColumn(state = list, userScrollEnabled = false, contentPadding = PaddingValues(top = 6.dp, bottom = 300.dp)) {
        itemsIndexed(state.rows, key = { _, row -> row.id }) { index, row ->
            TileRow(row, state.findSelectedIndex(row), isActive && index == state.rowIndex)
        }
    }
}

@Composable
private fun TileRow(row: StartRow, selected: Int, isActive: Boolean) {
    val list = rememberLazyListState(selected)
    FollowSelection(list, selected)
    Column(Modifier.height(212.dp)) {
        RowTitle(row, selected, isActive)
        LazyRow(
            state = list,
            userScrollEnabled = false,
            contentPadding = PaddingValues(start = Spacing.screenHorizontal, end = 760.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            itemsIndexed(row.tiles, key = { _, tile -> tile.id }) { index, tile -> Tile(tile, isActive && index == selected) }
        }
    }
}

@Composable
private fun RowTitle(row: StartRow, selected: Int, isActive: Boolean) {
    Row(Modifier.padding(start = Spacing.screenHorizontal), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Text(row.title, style = TextStyles.title, color = Palette.text)
        if (isActive) {
            Text("${selected + 1} van ${row.tiles.size}", style = TextStyles.meta, color = Palette.muted)
        }
    }
}

@Composable
private fun Tile(tile: StartTile, isFocused: Boolean) {
    MediaTile(StartScreenLook.findTitle(tile), tile.artwork, tile is StartTile.ItemTile && tile.item.isFolder, isFocused, 204.dp) {
        when (tile) {
            is StartTile.ChannelTile -> ChannelBadge(tile.onAir.number)
            is StartTile.ItemTile -> ItemOverlay(tile)
        }
    }
}

@Composable
private fun BoxScope.ItemOverlay(tile: StartTile.ItemTile) {
    if (tile.item.isFolder) {
        FolderBadge(tile.videoCount)
    } else {
        WatchProgress(tile.item)
    }
}

private const val HERO_WIDTH_PX = 960

private object StartScreenLook {
    fun findTitle(tile: StartTile): String = when (tile) {
        is StartTile.ChannelTile -> tile.onAir.channel.name
        is StartTile.ItemTile -> tile.item.name
    }

    fun describe(tile: StartTile): String = when (tile) {
        is StartTile.ChannelTile -> "Zender ${tile.onAir.number}"
        is StartTile.ItemTile -> describeItem(tile)
    }

    fun describeKeys(tile: StartTile, isActive: Boolean): String = when {
        !isActive -> ""
        tile is StartTile.ItemTile && tile.item.isFolder -> "OK openen   ·   ${KeyHints.describeHolding(tile.item)}"
        else -> "OK kijken   ·   OK vasthouden voor meer"
    }

    fun describeItem(tile: StartTile.ItemTile): String {
        val size = when {
            tile.item.isFolder -> VideoCountLabel.describe(tile.videoCount)
            tile.item.watch.positionMs > 0 -> "Nog ${durations.formatLength(tile.item.runtimeMs - tile.item.watch.positionMs)}"
            else -> durations.formatLength(tile.item.runtimeMs)
        }
        return listOf(tile.path, size).filter { it.isNotEmpty() }.joinToString(" · ")
    }
}
