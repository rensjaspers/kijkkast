package nl.rensjaspers.kijkkast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.theme.Palette

typealias ImageFinder = (item: MediaItem, widthPx: Int) -> Any?

val LocalImages = staticCompositionLocalOf<ImageFinder> { { _, _ -> null } }

@Composable
fun Artwork(item: MediaItem?, isFolder: Boolean, widthPx: Int, modifier: Modifier = Modifier) {
    val image = item?.let { LocalImages.current(it, widthPx) }
    Box(modifier.background(Palette.raised), contentAlignment = Alignment.Center) {
        when (image) {
            null -> FallbackIcon(isFolder)
            else -> key(image) { LoadedImage(image, isFolder) }
        }
    }
}

@Composable
private fun LoadedImage(image: Any, isFolder: Boolean) {
    var hasFailed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    if (hasFailed) {
        FallbackIcon(isFolder)
        LaunchedEffect(attempt) {
            delay(ArtworkLook.RETRY_AFTER_MS)
            attempt++
        }
    }
    key(attempt) {
        AsyncImage(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, onSuccess = { hasFailed = false }, onError = { hasFailed = true })
    }
}

@Composable
private fun FallbackIcon(isFolder: Boolean) {
    Icon(ArtworkLook.findFallbackIcon(isFolder), contentDescription = null, tint = Palette.muted)
}

@Composable
fun BoxScope.WatchProgress(item: MediaItem) {
    if (item.watch.positionMs <= 0 || item.runtimeMs <= 0) {
        return
    }
    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(5.dp).background(Color.Black.copy(alpha = 0.6f))) {
        Box(Modifier.fillMaxWidth(item.watch.positionMs.toFloat() / item.runtimeMs).fillMaxHeight().background(Palette.accent))
    }
}

private object ArtworkLook {
    const val RETRY_AFTER_MS = 61_000L

    fun findFallbackIcon(isFolder: Boolean) = when {
        isFolder -> Icons.Rounded.Folder
        else -> Icons.Rounded.Movie
    }
}
