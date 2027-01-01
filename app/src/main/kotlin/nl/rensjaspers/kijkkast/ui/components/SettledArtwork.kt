package nl.rensjaspers.kijkkast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.theme.Palette

private const val SETTLE_MS = 180L

@Composable
fun SettledArtwork(item: MediaItem?, widthPx: Int, modifier: Modifier) {
    if (rememberIsSettled(item?.id)) {
        Artwork(item, isFolder = false, widthPx, modifier)
    } else {
        Box(modifier.background(Palette.raised))
    }
}

@Composable
private fun rememberIsSettled(id: String?): Boolean {
    val pace = remember { SelectionPace() }
    val isRapid = remember(id) { pace.isRapid() }
    var settledId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(id) {
        delay(SETTLE_MS)
        settledId = id
    }
    return !isRapid || settledId == id
}
