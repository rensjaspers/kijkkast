package nl.rensjaspers.kijkkast.ui.player

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.PlayerSurface

private const val SCREEN_RATIO = 16f / 9f

@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(player: Player, aspectRatio: Float, isWatching: Boolean) {
    KeepScreenOn(isWatching)
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        PlayerSurface(player, Modifier.aspectRatio(aspectRatio, matchHeightConstraintsFirst = aspectRatio < SCREEN_RATIO))
    }
}

@Composable
private fun KeepScreenOn(isWatching: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, isWatching) {
        view.keepScreenOn = isWatching
        onDispose { view.keepScreenOn = false }
    }
}
