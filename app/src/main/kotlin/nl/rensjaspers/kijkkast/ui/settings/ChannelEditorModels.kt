package nl.rensjaspers.kijkkast.ui.settings

import nl.rensjaspers.kijkkast.domain.Channel
import nl.rensjaspers.kijkkast.domain.Programme
import nl.rensjaspers.kijkkast.ui.components.OptionMenu
import nl.rensjaspers.kijkkast.ui.search.LetterPad

data class ProgrammeChoice(val programme: Programme, val isIncluded: Boolean)

data class NameEntry(val channelId: String?, val pad: LetterPad) {
    val name: String get() = pad.text.trim().replaceFirstChar(Char::uppercase)
}

data class ChannelEditorState(
    val isLoaded: Boolean = false,
    val channels: List<Channel> = emptyList(),
    val numbers: Map<String, Int> = emptyMap(),
    val channelIndex: Int = 0,
    val choices: List<ProgrammeChoice> = emptyList(),
    val choiceIndex: Int? = null,
    val menu: OptionMenu? = null,
    val nameEntry: NameEntry? = null,
    val hasSaveFailed: Boolean = false,
) {
    val selectedChannel: Channel? get() = channels.getOrNull(channelIndex)
    val isCreationSelected: Boolean get() = channelIndex == channels.size
    val isRestoreSelected: Boolean get() = channelIndex == lastIndex
    val lastIndex: Int get() = channels.size + 1
}
