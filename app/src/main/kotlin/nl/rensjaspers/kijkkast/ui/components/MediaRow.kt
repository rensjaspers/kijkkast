package nl.rensjaspers.kijkkast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

enum class RowHighlight { NONE, TRAIL, FOCUS }

data class MediaRowSize(val height: Int, val thumbnail: DpSize, val thumbnailPx: Int, val gap: Int) {
    companion object {
        val compact = MediaRowSize(64, DpSize(72.dp, 41.dp), 220, gap = 6)
        val wide = MediaRowSize(76, DpSize(112.dp, 63.dp), 280, gap = 14)
    }
}

@Composable
fun MediaRow(item: MediaItem, artwork: MediaItem?, highlight: RowHighlight, size: MediaRowSize, detail: String, subtitle: String? = null) {
    val isFocused = highlight == RowHighlight.FOCUS
    Row(
        Modifier.fillMaxWidth().height(size.height.dp).padding(vertical = 2.dp).clip(RoundedCornerShape(10.dp)).background(MediaRowLook.findRowColor(highlight)).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(size.gap.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(item, artwork, size)
        RowTitle(item.name, subtitle, isFocused, Modifier.weight(1f))
        RowEnd(item, detail, isFocused)
    }
}

@Composable
private fun Thumbnail(item: MediaItem, artwork: MediaItem?, size: MediaRowSize) {
    Box(Modifier.size(size.thumbnail).clip(RoundedCornerShape(6.dp))) {
        Artwork(artwork, item.isFolder, size.thumbnailPx, Modifier.size(size.thumbnail))
        WatchProgress(item)
    }
}

@Composable
private fun RowTitle(name: String, subtitle: String?, isFocused: Boolean, modifier: Modifier) {
    Column(modifier) {
        Text(name, style = TextStyles.body, color = FocusColors.findContentColor(isFocused), maxLines = MediaRowLook.findTitleLines(subtitle), overflow = TextOverflow.Ellipsis)
        if (subtitle != null) {
            Text(subtitle, style = TextStyles.meta, color = FocusColors.findMutedColor(isFocused), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RowEnd(item: MediaItem, detail: String, isFocused: Boolean) {
    Column(horizontalAlignment = Alignment.End) {
        if (item.isFolder) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Map", tint = FocusColors.findMutedColor(isFocused))
        } else if (item.watch.isPlayed) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = "Bekeken", Modifier.size(16.dp), tint = FocusColors.findMutedColor(isFocused))
        }
        if (detail.isNotEmpty()) {
            Text(detail, style = TextStyles.meta, color = FocusColors.findMutedColor(isFocused), maxLines = 1)
        }
    }
}

private object MediaRowLook {
    fun findTitleLines(subtitle: String?): Int = when (subtitle) {
        null -> 2
        else -> 1
    }

    fun findRowColor(highlight: RowHighlight): Color = when (highlight) {
        RowHighlight.NONE -> Color.Transparent
        RowHighlight.TRAIL -> Palette.raised
        RowHighlight.FOCUS -> Palette.text
    }
}
