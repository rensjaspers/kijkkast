package nl.rensjaspers.kijkkast.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

private val tileShape = RoundedCornerShape(10.dp)

@Composable
fun MediaTile(title: String, artwork: MediaItem?, isFolder: Boolean, isFocused: Boolean, width: Dp, overlay: @Composable BoxScope.() -> Unit) {
    val scale = animateFloatAsState(MediaTileLook.findScale(isFocused), label = "tile")
    Column(Modifier.width(width)) {
        Box(Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }.fillMaxWidth().aspectRatio(16f / 9f).clip(tileShape).border(3.dp, FocusColors.findFillColor(isFocused), tileShape)) {
            Artwork(artwork, isFolder, TILE_WIDTH_PX, Modifier.fillMaxSize().padding(MediaTileLook.findInset(isFocused)).clip(tileShape))
            Box(Modifier.fillMaxSize().padding(MediaTileLook.findInset(isFocused)).clip(tileShape), content = overlay)
        }
        Text(title, Modifier.padding(top = 9.dp, start = 2.dp), style = TextStyles.body, color = MediaTileLook.findTitleColor(isFocused), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun BoxScope.FolderBadge(videoCount: Int) {
    TileBadge(Modifier.align(Alignment.TopEnd)) {
        Icon(Icons.Rounded.Folder, contentDescription = "Map", Modifier.size(14.dp), tint = Palette.accent)
        Text(" $videoCount", style = TextStyles.meta, color = Palette.text)
    }
}

@Composable
fun BoxScope.ChannelBadge(number: Int) {
    TileBadge(Modifier.align(Alignment.TopStart)) {
        Text("$number", style = TextStyles.title, color = Palette.accent)
    }
}

@Composable
private fun TileBadge(modifier: Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Palette.scrim).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

private const val TILE_WIDTH_PX = 480

private object MediaTileLook {
    fun findScale(isFocused: Boolean): Float = when {
        isFocused -> 1.06f
        else -> 1f
    }

    fun findInset(isFocused: Boolean): Dp = when {
        isFocused -> 4.dp
        else -> 0.dp
    }

    fun findTitleColor(isFocused: Boolean): Color = when {
        isFocused -> Palette.text
        else -> Palette.muted
    }
}
