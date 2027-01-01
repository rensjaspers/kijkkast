package nl.rensjaspers.kijkkast.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.data.ViewMode
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.components.KeyHints
import nl.rensjaspers.kijkkast.ui.components.KeyHint
import nl.rensjaspers.kijkkast.ui.components.MenuOverlay
import nl.rensjaspers.kijkkast.ui.components.Message
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

data class BrowseDetails(val findArtwork: (MediaItem) -> MediaItem?, val countVideos: (MediaItem) -> Int)

@Composable
fun BrowseScreen(presenter: BrowsePresenter, isActive: Boolean) {
    val state by presenter.state.collectAsStateWithLifecycle()
    val isContentActive = isActive && state.toolbarFocus == null
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Toolbar(state, isActive)
            Box(Modifier.weight(1f)) { BrowseContent(state, presenter.details, isContentActive) }
            KeyHint(BrowseScreenLook.describeKeys(state, isActive), Modifier.padding(start = Spacing.screenHorizontal, top = 4.dp, bottom = 20.dp))
        }
        state.menu?.let { MenuOverlay(it) }
    }
}

@Composable
private fun BrowseContent(state: BrowseState, details: BrowseDetails, isActive: Boolean) {
    when {
        state.current == null -> Message(Icons.Rounded.HourglassTop, "Even laden", "Je mappen komen eraan.")
        state.columns.size == 1 && !state.hasItems -> Message(Icons.Rounded.FolderOff, "Nog geen video's", "Deze Jellyfin-gebruiker ziet geen mappen met video's.")
        else -> BrowseItems(state, details, isActive)
    }
}

@Composable
private fun BrowseItems(state: BrowseState, details: BrowseDetails, isActive: Boolean) {
    when (state.viewMode) {
        ViewMode.COLUMNS -> ColumnsView(state, details, isActive)
        ViewMode.LIST -> ListView(state, details, isActive)
        ViewMode.TILES -> TilesView(state, details, isActive)
    }
}

@Composable
private fun Toolbar(state: BrowseState, isActive: Boolean) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = Spacing.screenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Breadcrumb(state, Modifier.weight(1f))
        state.toolbarButtons.forEach { button -> ToolbarChip(button, state, isActive && state.toolbarFocus == button) }
    }
}

@Composable
private fun Breadcrumb(state: BrowseState, modifier: Modifier) {
    val column = state.current
    Column(modifier) {
        Text(BrowseScreenLook.describePath(state), style = TextStyles.body, color = Palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (column != null && column.items.isNotEmpty()) {
            Text("${column.selected + 1} van ${column.items.size}", style = TextStyles.meta, color = Palette.muted)
        }
    }
}

@Composable
private fun ToolbarChip(button: ToolbarButton, state: BrowseState, isFocused: Boolean) {
    Row(
        Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(FocusColors.findFillColor(isFocused, Palette.surface)).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(BrowseScreenLook.findIcon(button), contentDescription = null, Modifier.size(20.dp), tint = FocusColors.findContentColor(isFocused))
        Text(BrowseScreenLook.findLabel(button, state), style = TextStyles.meta, color = FocusColors.findContentColor(isFocused))
    }
}

private const val MAX_PATH_LENGTH = 34

private object BrowseScreenLook {
    fun findIcon(button: ToolbarButton): ImageVector = when (button) {
        ToolbarButton.PLAY_ALL -> Icons.Rounded.PlayArrow
        ToolbarButton.SHUFFLE -> Icons.Rounded.Shuffle
        ToolbarButton.SORT -> Icons.AutoMirrored.Rounded.Sort
        ToolbarButton.VIEW -> Icons.Rounded.GridView
    }

    fun findLabel(button: ToolbarButton, state: BrowseState): String = when (button) {
        ToolbarButton.PLAY_ALL -> "Alles afspelen"
        ToolbarButton.SHUFFLE -> "Shuffle"
        ToolbarButton.SORT -> BrowseLabels.describe(state.sortOrder)
        ToolbarButton.VIEW -> BrowseLabels.describe(state.viewMode)
    }

    fun describeKeys(state: BrowseState, isActive: Boolean): String = when {
        !isActive -> ""
        state.current == null -> "Terug naar het vorige scherm"
        !state.hasItems -> "OK kiezen   ·   ◀ ▶ andere knop   ·   Terug naar het vorige scherm"
        state.toolbarFocus != null -> "OK kiezen   ·   ◀ ▶ andere knop   ·   ▼ terug naar de map"
        else -> describeItemKeys(state)
    }

    fun describeItemKeys(state: BrowseState): String {
        val holding = KeyHints.describeHolding(state.current?.selectedItem)
        return listOfNotNull(describeOpening(state), describeLeaving(state), holding).joinToString("   ·   ")
    }

    fun describeOpening(state: BrowseState): String = when {
        state.current?.selectedItem?.isFolder == false -> "OK afspelen"
        state.viewMode == ViewMode.TILES -> "OK map openen"
        else -> "OK of ▶ map openen"
    }

    fun describeLeaving(state: BrowseState): String? = when {
        state.columns.size < 2 -> null
        state.viewMode == ViewMode.TILES && state.isAtEntrance -> "Terug: vorig scherm"
        state.viewMode == ViewMode.TILES -> "Terug: één map omhoog"
        else -> "◀ één map terug"
    }

    fun describePath(state: BrowseState): String {
        val names = state.columns.mapNotNull { it.folder?.name }
        val shown = names.indices.map(names::drop).find { it.sumOf { name -> name.length + 3 } <= MAX_PATH_LENGTH } ?: names.takeLast(1)
        return when {
            names.isEmpty() -> "Mappen"
            shown.size < names.size -> "… › " + shown.joinToString(" › ")
            else -> shown.joinToString(" › ")
        }
    }
}
