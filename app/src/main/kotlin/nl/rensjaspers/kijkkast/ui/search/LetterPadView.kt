package nl.rensjaspers.kijkkast.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

private val keySize = 44.dp
private val keyGap = 4.dp
private val padWidth = keySize * 6 + keyGap * 5

@Composable
fun LetterPadView(pad: LetterPad, placeholder: String, isActive: Boolean) {
    Column(Modifier.width(padWidth), Arrangement.spacedBy(keyGap)) {
        TypedText(pad.text, placeholder)
        LetterPad.ROWS.forEachIndexed { row, letters -> LetterRow(letters, pad.column.takeIf { isActive && row == pad.row }) }
        ActionRow(pad.actions, pad.action.takeIf { isActive })
    }
}

@Composable
private fun TypedText(text: String, placeholder: String) {
    Box(Modifier.fillMaxWidth().padding(bottom = 6.dp).height(46.dp).clip(RoundedCornerShape(10.dp)).background(Palette.surface).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
        if (text.isEmpty()) {
            Text(placeholder, style = TextStyles.body, color = Palette.muted, maxLines = 1)
        } else {
            Text("$text▏", style = TextStyles.title, color = Palette.text, maxLines = 1, overflow = TextOverflow.StartEllipsis)
        }
    }
}

@Composable
private fun LetterRow(letters: String, focusedColumn: Int?) {
    Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
        letters.forEachIndexed { column, letter -> PadKey(letter.toString(), column == focusedColumn, Modifier.size(keySize)) }
    }
}

@Composable
private fun ActionRow(actions: List<PadAction>, focused: PadAction?) {
    Row(horizontalArrangement = Arrangement.spacedBy(keyGap)) {
        actions.forEach { action -> PadKey(LetterPadViewLook.describe(action), action == focused, Modifier.size(keySize * 2 + keyGap, keySize)) }
    }
}

@Composable
private fun PadKey(label: String, isFocused: Boolean, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(FocusColors.findFillColor(isFocused, Palette.surface)), contentAlignment = Alignment.Center) {
        Text(label, style = TextStyles.body, color = FocusColors.findContentColor(isFocused))
    }
}

private object LetterPadViewLook {
    fun describe(action: PadAction): String = when (action) {
        PadAction.SPACE -> "Spatie"
        PadAction.ERASE -> "Wis letter"
        PadAction.CLEAR -> "Wis alles"
        PadAction.SAVE -> "Opslaan"
    }
}
