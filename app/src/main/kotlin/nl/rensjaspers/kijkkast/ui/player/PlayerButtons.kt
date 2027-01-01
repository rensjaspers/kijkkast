package nl.rensjaspers.kijkkast.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.domain.RepeatMode
import nl.rensjaspers.kijkkast.playback.PlayerState
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

private data class ButtonLook(val icon: ImageVector, val label: String, val isOn: Boolean = false)

@Composable
fun PlayerButtons(focused: PlayerButton?, state: PlayerState, queue: PlaybackQueue, isAutoplayOn: Boolean) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
        PlayerButton.entries.forEach { button -> RoundButton(PlayerButtonsLook.findLook(button, state, queue, isAutoplayOn), button == focused) }
    }
}

@Composable
private fun RoundButton(look: ButtonLook, isFocused: Boolean) {
    Column(Modifier.width(112.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(52.dp).clip(CircleShape).background(FocusColors.findFillColor(isFocused, Palette.surface)), contentAlignment = Alignment.Center) {
            Icon(look.icon, contentDescription = look.label, Modifier.size(30.dp), tint = PlayerButtonsLook.findTint(look.isOn, isFocused))
        }
        Text(look.label, style = TextStyles.meta, color = PlayerButtonsLook.findLabelColor(look.isOn, isFocused), maxLines = 1, textAlign = TextAlign.Center)
    }
}

private object PlayerButtonsLook {
    fun findLook(button: PlayerButton, state: PlayerState, queue: PlaybackQueue, isAutoplayOn: Boolean): ButtonLook = when (button) {
        PlayerButton.PREVIOUS -> ButtonLook(Icons.Rounded.SkipPrevious, "Vorige")
        PlayerButton.PLAY_PAUSE -> findPlayLook(state.isPaused)
        PlayerButton.NEXT -> ButtonLook(Icons.Rounded.SkipNext, "Volgende")
        PlayerButton.SHUFFLE -> ButtonLook(Icons.Rounded.Shuffle, describe("Shuffle", queue.isShuffled), queue.isShuffled)
        PlayerButton.REPEAT -> findRepeatLook(queue.repeat)
        PlayerButton.AUTOPLAY -> ButtonLook(Icons.AutoMirrored.Rounded.PlaylistPlay, describe("Doorspelen", isAutoplayOn), isAutoplayOn)
        PlayerButton.QUEUE -> ButtonLook(Icons.AutoMirrored.Rounded.QueueMusic, "Wachtrij")
    }

    fun findPlayLook(isPaused: Boolean): ButtonLook = when {
        isPaused -> ButtonLook(Icons.Rounded.PlayArrow, "Verder")
        else -> ButtonLook(Icons.Rounded.Pause, "Pauze")
    }

    fun findRepeatLook(repeat: RepeatMode): ButtonLook = when (repeat) {
        RepeatMode.OFF -> ButtonLook(Icons.Rounded.Repeat, "Herhaal uit")
        RepeatMode.ALL -> ButtonLook(Icons.Rounded.Repeat, "Herhaal alles", isOn = true)
        RepeatMode.ONE -> ButtonLook(Icons.Rounded.RepeatOne, "Herhaal deze", isOn = true)
    }

    fun describe(label: String, isOn: Boolean): String = when {
        isOn -> "$label aan"
        else -> "$label uit"
    }

    fun findTint(isOn: Boolean, isFocused: Boolean): Color = when {
        isFocused -> Palette.onFocus
        isOn -> Palette.accent
        else -> Palette.text
    }

    fun findLabelColor(isOn: Boolean, isFocused: Boolean): Color = when {
        isFocused -> Palette.text
        isOn -> Palette.accent
        else -> Palette.muted
    }
}
