package nl.rensjaspers.kijkkast.ui.tv

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import nl.rensjaspers.kijkkast.domain.Channel
import nl.rensjaspers.kijkkast.domain.OnAirChannel
import nl.rensjaspers.kijkkast.playback.NowAiring
import nl.rensjaspers.kijkkast.playback.PlaybackProblem
import nl.rensjaspers.kijkkast.playback.PlayerState
import nl.rensjaspers.kijkkast.ui.components.Artwork
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.components.FollowSelection
import nl.rensjaspers.kijkkast.ui.components.KeyHint
import nl.rensjaspers.kijkkast.ui.components.MenuOverlay
import nl.rensjaspers.kijkkast.ui.player.BufferingSign
import nl.rensjaspers.kijkkast.ui.player.PausedSign
import nl.rensjaspers.kijkkast.ui.player.ProblemMessage
import nl.rensjaspers.kijkkast.ui.player.VideoSurface
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

private val panelFade = Brush.verticalGradient(listOf(Color.Transparent, Palette.scrim, Palette.background))

@Composable
fun TvScreen(presenter: TvPresenter) {
    val state by presenter.playback.state.collectAsStateWithLifecycle()
    val now by presenter.playback.now.collectAsStateWithLifecycle()
    val problem by presenter.playback.problem.collectAsStateWithLifecycle()
    val view by presenter.view.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        VideoSurface(presenter.playback.player, state.aspectRatio, isWatching = !state.isPaused && problem == null && view.channels.isNotEmpty())
        TvPicture(state, problem)
        now?.let { Banner(it, state.isPaused, problem == null && (view.isBannerVisible || !state.isPictureShown)) }
        NumberEntry(view.numberEntry)
        view.listIndex?.let { ChannelList(view.channels, it) }
        if (view.channels.isEmpty()) {
            ProblemMessage("Er staat niets op Tv", "OK zenders instellen   ·   Terug stoppen")
        }
        view.menu?.let { MenuOverlay(it) }
    }
}

@Composable
private fun TvPicture(state: PlayerState, problem: PlaybackProblem?) {
    when {
        problem != null -> TvProblem(problem)
        !state.isPictureShown -> TvCurtain(state.isPaused)
        state.isPaused -> PausedSign()
        state.isBuffering -> BufferingSign()
    }
}

@Composable
private fun TvCurtain(isPaused: Boolean) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (isPaused) {
            PausedSign()
        } else {
            BufferingSign()
        }
    }
}

@Composable
private fun TvProblem(problem: PlaybackProblem) {
    when (problem) {
        PlaybackProblem.SERVER_UNREACHABLE -> ProblemMessage("Jellyfin is niet bereikbaar", "OK opnieuw proberen   ·   ▲▼ andere zender   ·   Terug stoppen")
        PlaybackProblem.UNPLAYABLE -> ProblemMessage("Deze zender wil even niet", "OK opnieuw proberen   ·   ▲▼ andere zender   ·   Terug stoppen")
    }
}

@Composable
private fun BoxScope.NumberEntry(entry: ChannelNumberEntry?) {
    if (entry != null && entry.digits.isNotEmpty()) {
        Box(Modifier.align(Alignment.TopEnd).padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.screenVertical)) { ChannelNumber(entry.digits) }
    }
}

@Composable
private fun BoxScope.Banner(now: NowAiring, isPaused: Boolean, isVisible: Boolean) {
    AnimatedVisibility(isVisible, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
        Row(
            Modifier.fillMaxWidth().background(panelFade)
                .padding(horizontal = Spacing.screenHorizontal).padding(top = 70.dp, bottom = Spacing.screenVertical),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChannelNumber("${now.channel.number}")
            BannerText(now, isPaused)
        }
    }
}

@Composable
private fun ChannelNumber(number: String) {
    Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Palette.accent).padding(horizontal = 24.dp, vertical = 14.dp)) {
        Text(number, style = TextStyles.display, color = Palette.onFocus)
    }
}

@Composable
private fun BannerText(now: NowAiring, isPaused: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(now.channel.channel.name, style = TextStyles.title, color = Palette.accent)
        Text(TvScreenLook.describeNow(now), style = TextStyles.title, color = Palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        now.next?.let { Text("Straks: ${it.name}", style = TextStyles.body, color = Palette.muted, maxLines = 1) }
        KeyHint("▲▼ andere zender   ·   ◀ alle zenders   ·   OK ${TvScreenLook.describePause(isPaused)}   ·   OK vasthouden voor meer   ·   Terug stoppen")
    }
}

@Composable
private fun BoxScope.ChannelList(channels: List<OnAirChannel>, selected: Int) {
    val list = rememberLazyListState((selected - 3).coerceAtLeast(0))
    FollowSelection(list, selected - 3)
    Column(Modifier.align(Alignment.CenterStart).width(400.dp).fillMaxHeight().background(Palette.background.copy(alpha = 0.94f)).padding(start = Spacing.screenHorizontal, top = Spacing.screenVertical, end = 16.dp)) {
        Text("Zenders · ${selected + 1} van ${channels.size}", Modifier.padding(bottom = 10.dp), style = TextStyles.title, color = Palette.text)
        LazyColumn(state = list, userScrollEnabled = false) {
            itemsIndexed(channels) { index, channel -> ChannelRow(channel, index == selected) }
        }
    }
}

@Composable
private fun ChannelRow(onAir: OnAirChannel, isFocused: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(FocusColors.findFillColor(isFocused)).height(62.dp).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${onAir.number}", Modifier.width(28.dp), style = TextStyles.title, color = FocusColors.findContentColor(isFocused))
        Artwork(onAir.artwork, isFolder = true, CHANNEL_WIDTH_PX, Modifier.size(89.dp, 50.dp).clip(RoundedCornerShape(6.dp)))
        Text(onAir.channel.name, style = TextStyles.title, color = FocusColors.findContentColor(isFocused), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private const val CHANNEL_WIDTH_PX = 240

private object TvScreenLook {
    fun describePause(isPaused: Boolean): String = when {
        isPaused -> "verder"
        else -> "pauze"
    }

    fun describeNow(now: NowAiring): String {
        val episode = now.episode?.name ?: return "Geen programma's op deze zender"
        val programme = now.programme?.name.orEmpty()
        if (episode.contains(programme, ignoreCase = true)) {
            return episode
        }
        return "$programme · $episode"
    }
}
