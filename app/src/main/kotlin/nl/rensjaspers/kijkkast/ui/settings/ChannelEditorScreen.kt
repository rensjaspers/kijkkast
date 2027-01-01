package nl.rensjaspers.kijkkast.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.domain.Channel
import nl.rensjaspers.kijkkast.ui.components.Artwork
import nl.rensjaspers.kijkkast.ui.components.KeyHint
import nl.rensjaspers.kijkkast.ui.components.MenuOverlay
import nl.rensjaspers.kijkkast.ui.components.Message
import nl.rensjaspers.kijkkast.ui.components.VideoCountLabel
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.search.LetterPad
import nl.rensjaspers.kijkkast.ui.search.LetterPadView
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

@Composable
fun ChannelEditorScreen(presenter: ChannelEditorPresenter) {
    val state by presenter.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize().background(Palette.background)) {
        when {
            state.isLoaded -> Editor(state)
            else -> Message(Icons.Rounded.HourglassTop, "Even geduld", "Je zenders worden opgehaald. Met Terug ga je naar Instellingen.")
        }
        state.menu?.let { MenuOverlay(it) }
        state.nameEntry?.let { NameDialog(it.pad) }
    }
}

@Composable
private fun Editor(state: ChannelEditorState) {
    Column(Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.screenVertical)) {
        EditorTitle(state)
        KeyHint(ChannelEditorScreenLook.findHint(state), Modifier.padding(bottom = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Channels(state)
            key(state.selectedChannel?.id) { Choices(state) }
        }
    }
}

@Composable
private fun EditorTitle(state: ChannelEditorState) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Tv-zenders", style = TextStyles.display, color = Palette.text)
        Text(ChannelEditorScreenLook.describePosition(state), style = TextStyles.meta, color = Palette.muted)
    }
}

@Composable
private fun Channels(state: ChannelEditorState) {
    val list = rememberLazyListState()
    LaunchedEffect(state.channelIndex) { list.animateScrollToItem((state.channelIndex - 3).coerceAtLeast(0)) }
    LazyColumn(Modifier.width(260.dp), state = list, userScrollEnabled = false, contentPadding = PaddingValues(bottom = 16.dp)) {
        itemsIndexed(state.channels, key = { _, channel -> channel.id }) { index, channel ->
            EditorRow(ChannelEditorScreenLook.describe(channel, state.numbers[channel.id]), ChannelEditorScreenLook.findFill(state, index == state.channelIndex), index == state.channelIndex && state.choiceIndex == null)
        }
        item { EditorRow("+ Nieuwe zender", ChannelEditorScreenLook.findFill(state, state.isCreationSelected), state.isCreationSelected) }
        item { EditorRow("Standaard terugzetten", ChannelEditorScreenLook.findFill(state, state.isRestoreSelected), state.isRestoreSelected) }
    }
}

@Composable
private fun EditorRow(label: String, fill: Color, isFocused: Boolean) {
    Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(10.dp)).background(fill).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
        Text(label, style = TextStyles.body, color = FocusColors.findContentColor(isFocused), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Choices(state: ChannelEditorState) {
    val list = rememberLazyListState()
    LaunchedEffect(state.choiceIndex) { list.animateScrollToItem(((state.choiceIndex ?: 0) - 2).coerceAtLeast(0)) }
    LazyColumn(Modifier.fillMaxWidth(), state = list, userScrollEnabled = false, contentPadding = PaddingValues(bottom = 16.dp)) {
        itemsIndexed(state.choices, key = { _, choice -> choice.programme.path }) { index, choice -> ChoiceRow(choice, index == state.choiceIndex) }
    }
}

@Composable
private fun ChoiceRow(choice: ProgrammeChoice, isFocused: Boolean) {
    val fill = FocusColors.findFillColor(isFocused)
    Row(
        Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(10.dp)).background(fill).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ChannelEditorScreenLook.findCheckIcon(choice.isIncluded), contentDescription = null, tint = FocusColors.findContentColor(isFocused))
        Artwork(choice.programme.artwork, isFolder = true, 240, Modifier.size(89.dp, 50.dp).clip(RoundedCornerShape(6.dp)))
        Column {
            Text(choice.programme.name, style = TextStyles.body, color = FocusColors.findContentColor(isFocused), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ChannelEditorScreenLook.describe(choice), style = TextStyles.meta, color = FocusColors.findMutedColor(isFocused), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun NameDialog(pad: LetterPad) {
    Box(Modifier.fillMaxSize().background(Palette.scrim), contentAlignment = Alignment.Center) {
        Column(Modifier.clip(RoundedCornerShape(16.dp)).background(Palette.background).padding(24.dp), Arrangement.spacedBy(10.dp)) {
            Text("Naam van de zender", style = TextStyles.title, color = Palette.text)
            LetterPadView(pad, "Typ een naam", isActive = true)
            KeyHint("Terug zonder opslaan")
        }
    }
}

private object ChannelEditorScreenLook {
    fun findCheckIcon(isIncluded: Boolean) = when {
        isIncluded -> Icons.Rounded.CheckBox
        else -> Icons.Rounded.CheckBoxOutlineBlank
    }

    fun findFill(state: ChannelEditorState, isSelected: Boolean): Color = when {
        !isSelected -> Color.Transparent
        state.choiceIndex == null -> Palette.text
        else -> Palette.raised
    }

    fun describePosition(state: ChannelEditorState): String = when {
        state.choiceIndex != null -> "${state.selectedChannel?.name}: programma ${state.choiceIndex + 1} van ${state.choices.size}"
        state.selectedChannel == null -> ""
        else -> "Zender ${state.channelIndex + 1} van ${state.channels.size}"
    }

    fun findHint(state: ChannelEditorState): String = when {
        state.hasSaveFailed -> "Opslaan is niet gelukt. Controleer of Jellyfin bereikbaar is."
        state.choiceIndex != null -> "OK zet een programma aan of uit voor deze zender   ·   ◀ terug naar de zenders"
        state.isRestoreSelected -> "OK alle standaardzenders terugzetten"
        state.isCreationSelected -> "OK nieuwe zender maken"
        else -> "▶ programma's kiezen   ·   OK naam, uitzetten of verwijderen"
    }

    fun describe(channel: Channel, number: Int?): String = when {
        !channel.isEnabled -> "${channel.name} (uit)"
        number == null -> "${channel.name} (leeg)"
        else -> "$number  ${channel.name}"
    }

    fun describe(choice: ProgrammeChoice): String {
        return "${choice.programme.path.substringBeforeLast('/').replace("/", " › ")} · ${VideoCountLabel.describe(choice.programme.episodes.size)}"
    }
}
