package nl.rensjaspers.kijkkast.ui.player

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.playback.PlaybackProblem
import nl.rensjaspers.kijkkast.playback.PlayerState
import nl.rensjaspers.kijkkast.playback.QueuePlayback
import nl.rensjaspers.kijkkast.ui.components.Artwork
import nl.rensjaspers.kijkkast.ui.components.DurationFormatter
import nl.rensjaspers.kijkkast.ui.components.ImageFinder
import nl.rensjaspers.kijkkast.ui.components.LocalImages
import nl.rensjaspers.kijkkast.ui.components.MediaRow
import nl.rensjaspers.kijkkast.ui.components.MediaRowSize
import nl.rensjaspers.kijkkast.ui.components.Message
import nl.rensjaspers.kijkkast.ui.components.RowHighlight
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

private val durations = DurationFormatter()
private val panelFade = Brush.verticalGradient(listOf(Color.Transparent, Palette.scrim, Palette.background))

@Composable
fun PlayerScreen(presenter: PlayerPresenter, isAutoplayOn: Boolean, findStoredImage: ImageFinder) {
    val state by presenter.playback.state.collectAsStateWithLifecycle()
    val queue by presenter.playback.queue.collectAsStateWithLifecycle()
    val view by presenter.view.collectAsStateWithLifecycle()
    val problem by presenter.playback.problem.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        VideoSurface(presenter.playback.player, state.aspectRatio, isWatching = !state.isPaused && problem == null)
        CompositionLocalProvider(LocalImages provides findStoredImage) {
            PlayerStatus(queue.current, state, problem?.let { PlayerScreenLook.describe(it, presenter.playback.continuesAfterFailure()) }, isTitleVisible = view.panel == PlayerPanel.NONE)
        }
        ControlsPanel(presenter.playback, view, state, isAutoplayOn)
        NextUpCard(presenter, state.durationMs)
        QueuePanel(view, queue)
    }
}

@Composable
private fun PlayerStatus(item: MediaItem, state: PlayerState, problem: ProblemText?, isTitleVisible: Boolean) {
    when {
        problem != null -> ProblemMessage(problem.title, problem.explanation)
        !state.isPictureShown -> LoadingCurtain(item, isTitleVisible)
        state.isPaused -> PausedSign()
        state.isBuffering -> BufferingSign()
    }
}

@Composable
fun ProblemMessage(title: String, explanation: String) {
    Box(Modifier.fillMaxSize().background(Color.Black)) { Message(Icons.Rounded.ErrorOutline, title, explanation) }
}

@Composable
private fun LoadingCurtain(item: MediaItem, isTitleVisible: Boolean) {
    Column(Modifier.fillMaxSize().background(Color.Black), Arrangement.Center, Alignment.CenterHorizontally) {
        Artwork(item, isFolder = false, CURTAIN_WIDTH_PX, Modifier.width(400.dp).height(225.dp).clip(RoundedCornerShape(14.dp)))
        if (isTitleVisible) {
            Text(item.name, Modifier.padding(top = 18.dp, start = 80.dp, end = 80.dp), style = TextStyles.title, color = Palette.text, maxLines = 2)
        }
    }
}

@Composable
fun PausedSign() = PictureSign(Icons.Rounded.Pause, "Gepauzeerd")

@Composable
fun BufferingSign() {
    var isSlow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(BUFFERING_NOTICE_MS)
        isSlow = true
    }
    if (isSlow) {
        PictureSign(Icons.Rounded.HourglassTop, "Even laden")
    }
}

@Composable
private fun PictureSign(icon: ImageVector, description: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(88.dp).clip(CircleShape).background(Palette.scrim), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, Modifier.size(52.dp), tint = Palette.text)
        }
    }
}

@Composable
private fun BoxScope.ControlsPanel(playback: QueuePlayback, view: PlayerViewState, state: PlayerState, isAutoplayOn: Boolean) {
    val queue by playback.queue.collectAsStateWithLifecycle()
    val isVisible = view.panel == PlayerPanel.CONTROLS || view.panel == PlayerPanel.SEEK_BAR
    AnimatedVisibility(isVisible, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
        Column(
            Modifier.fillMaxWidth().background(panelFade)
                .padding(horizontal = Spacing.screenHorizontal).padding(top = 60.dp, bottom = Spacing.screenVertical),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(queue.current.name, style = TextStyles.title, color = Palette.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            TimeBar(playback.position, view, state.durationMs)
            if (view.panel == PlayerPanel.CONTROLS) {
                PlayerButtons(view.button, state, queue, isAutoplayOn)
            }
        }
    }
}

@Composable
private fun TimeBar(position: StateFlow<Long>, view: PlayerViewState, durationMs: Long) {
    val playedMs by position.collectAsStateWithLifecycle()
    val positionMs = view.seekTargetMs ?: playedMs
    val isFocused = view.panel == PlayerPanel.SEEK_BAR || view.button == null
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(durations.formatClock(positionMs), style = TextStyles.body, color = Palette.text)
        SeekBar(PlayerScreenLook.findFraction(positionMs, durationMs), isFocused, Modifier.weight(1f))
        Text(durations.formatClock(durationMs), style = TextStyles.body, color = Palette.muted)
    }
}

@Composable
private fun SeekBar(fraction: Float, isFocused: Boolean, modifier: Modifier) {
    Box(modifier.height(28.dp), contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(PlayerScreenLook.findBarHeight(isFocused)).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(Palette.accent))
        }
        if (isFocused) {
            Box(Modifier.fillMaxWidth().wrapContentWidth(BiasAlignment.Horizontal(fraction * 2 - 1))) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(Palette.text))
            }
        }
    }
}

@Composable
private fun BoxScope.NextUpCard(presenter: PlayerPresenter, durationMs: Long) {
    val card by presenter.nextUpCard.collectAsStateWithLifecycle()
    val next = card ?: return
    val positionMs by presenter.playback.position.collectAsStateWithLifecycle()
    val seconds = (durationMs - positionMs).coerceAtLeast(0) / 1000
    Row(
        Modifier.align(Alignment.BottomEnd).padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.screenVertical)
            .width(380.dp).clip(RoundedCornerShape(14.dp)).background(Palette.scrim).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(next, isFolder = false, NEXT_WIDTH_PX, Modifier.width(128.dp).height(72.dp).clip(RoundedCornerShape(8.dp)))
        Column {
            Text("Hierna over $seconds sec", style = TextStyles.meta, color = Palette.accent)
            Text(next.name, style = TextStyles.body, color = Palette.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BoxScope.QueuePanel(view: PlayerViewState, queue: PlaybackQueue) {
    if (view.panel != PlayerPanel.QUEUE) {
        return
    }
    val list = rememberLazyListState((view.queueIndex - 2).coerceAtLeast(0))
    LaunchedEffect(view.queueIndex) { list.scrollToItem((view.queueIndex - 2).coerceAtLeast(0)) }
    Column(Modifier.align(Alignment.CenterEnd).width(430.dp).fillMaxHeight().background(Palette.background.copy(alpha = 0.94f)).padding(24.dp)) {
        Text("Wachtrij · ${view.queueIndex + 1} van ${queue.order.size}", Modifier.padding(bottom = 12.dp), style = TextStyles.title, color = Palette.text)
        LazyColumn(state = list, userScrollEnabled = false) {
            itemsIndexed(queue.order) { index, item ->
                MediaRow(item, item, PlayerScreenLook.findHighlight(index, view, queue), MediaRowSize.compact, PlayerScreenLook.findDetail(index, item, queue))
            }
        }
    }
}

private const val BUFFERING_NOTICE_MS = 800L
private const val CURTAIN_WIDTH_PX = 960
private const val NEXT_WIDTH_PX = 280

private data class ProblemText(val title: String, val explanation: String)

private object PlayerScreenLook {
    fun describe(problem: PlaybackProblem, isContinuing: Boolean): ProblemText = when {
        problem == PlaybackProblem.SERVER_UNREACHABLE -> ProblemText("Jellyfin is niet bereikbaar", "OK opnieuw proberen   ·   Terug stoppen")
        isContinuing -> ProblemText("Deze video wil niet afspelen", "De volgende begint zo vanzelf   ·   OK opnieuw proberen")
        else -> ProblemText("Deze video wil niet afspelen", "Je gaat zo vanzelf terug   ·   OK opnieuw proberen")
    }

    fun findHighlight(index: Int, view: PlayerViewState, queue: PlaybackQueue): RowHighlight = when (index) {
        view.queueIndex -> RowHighlight.FOCUS
        queue.position -> RowHighlight.TRAIL
        else -> RowHighlight.NONE
    }

    fun findDetail(index: Int, item: MediaItem, queue: PlaybackQueue): String = when (index) {
        queue.position -> "Speelt nu"
        else -> durations.formatLength(item.runtimeMs)
    }

    fun findBarHeight(isFocused: Boolean) = when {
        isFocused -> 12.dp
        else -> 6.dp
    }

    fun findFraction(positionMs: Long, durationMs: Long): Float = when {
        durationMs <= 0 -> 0f
        else -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    }
}
