package nl.rensjaspers.kijkkast.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.domain.LibrarySearcher
import nl.rensjaspers.kijkkast.ui.components.DurationFormatter
import nl.rensjaspers.kijkkast.ui.components.KeyHints
import nl.rensjaspers.kijkkast.ui.components.KeyHint
import nl.rensjaspers.kijkkast.ui.components.MediaRow
import nl.rensjaspers.kijkkast.ui.components.MediaRowSize
import nl.rensjaspers.kijkkast.ui.components.MenuOverlay
import nl.rensjaspers.kijkkast.ui.components.Message
import nl.rensjaspers.kijkkast.ui.components.RowHighlight
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

private val durations = DurationFormatter()

@Composable
fun SearchScreen(presenter: SearchPresenter, isActive: Boolean) {
    val state by presenter.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        SearchContent(state, isActive)
        state.menu?.let { MenuOverlay(it) }
    }
}

@Composable
private fun SearchContent(state: SearchState, isActive: Boolean) {
    Row(Modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal), Arrangement.spacedBy(28.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.isVoiceAvailable) {
                VoiceButton(isActive && state.isVoiceFocused)
            }
            LetterPadView(state.pad, "Zoek een programma", isActive && state.resultIndex == null && !state.isVoiceFocused)
        }
        Column {
            KeyHint(SearchScreenLook.describeKeys(state, isActive), Modifier.padding(start = 6.dp, bottom = 8.dp))
            Results(state, isActive)
        }
    }
}

@Composable
private fun VoiceButton(isFocused: Boolean) {
    Row(
        Modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(FocusColors.findFillColor(isFocused, Palette.surface)).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Mic, contentDescription = null, tint = FocusColors.findContentColor(isFocused))
        Text("Inspreken", style = TextStyles.body, color = FocusColors.findContentColor(isFocused))
    }
}

@Composable
private fun Results(state: SearchState, isActive: Boolean) {
    when {
        state.pad.text.isBlank() -> Message(Icons.Rounded.Search, "Wat wil je zien?", "Typ een paar letters. Je vindt mappen, programma's en losse afleveringen.")
        !state.isLibraryLoaded -> Message(Icons.Rounded.HourglassTop, "Even laden", "Je kunt alvast typen.")
        state.results.isEmpty() -> Message(Icons.Rounded.Search, "Niets gevonden", "Probeer minder letters of een ander woord.")
        else -> ResultList(state, isActive)
    }
}

@Composable
private fun ResultList(state: SearchState, isActive: Boolean) {
    val list = rememberLazyListState()
    val target = ((state.resultIndex ?: 0) - 2).coerceAtLeast(0)
    LaunchedEffect(target) { list.animateScrollToItem(target) }
    LazyColumn(state = list, userScrollEnabled = false, contentPadding = PaddingValues(bottom = 16.dp)) {
        itemsIndexed(state.results, key = { _, result -> result.item.id }) { index, result ->
            MediaRow(result.item, result.artwork, SearchScreenLook.findHighlight(isActive && index == state.resultIndex), MediaRowSize.wide, durations.formatLength(result.item.runtimeMs), result.path)
        }
    }
}

private object SearchScreenLook {
    fun describeKeys(state: SearchState, isActive: Boolean): String = when {
        !isActive -> ""
        state.resultIndex != null -> describeResultKeys(state, state.resultIndex)
        state.isVoiceFocused -> "OK inspreken   ·   ▼ naar de letters"
        state.results.isEmpty() -> "OK letter kiezen   ·   Terug naar Start"
        else -> "OK letter kiezen   ·   ${countResults(state)} gevonden   ·   ▶ naar de resultaten"
    }

    fun describeResultKeys(state: SearchState, index: Int): String {
        return "${index + 1} van ${countResults(state)}   ·   OK openen   ·   ${KeyHints.describeHolding(state.results.getOrNull(index)?.item)}"
    }

    fun countResults(state: SearchState): String = when {
        state.results.size >= LibrarySearcher.RESULT_LIMIT -> "de eerste ${state.results.size}"
        else -> "${state.results.size}"
    }

    fun findHighlight(isFocused: Boolean): RowHighlight = when {
        isFocused -> RowHighlight.FOCUS
        else -> RowHighlight.NONE
    }
}
