package nl.rensjaspers.kijkkast.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.components.KeyHint
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

@Composable
fun TabBar(state: ShellState, hasItemsBelow: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(start = Spacing.screenHorizontal, end = Spacing.screenHorizontal, top = 22.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Tab.entries.forEach { tab -> TabItem(tab, isFocused = tab == state.focusedTab, isOpen = tab == state.tab) }
        if (state.focusedTab != null) {
            KeyHint(TabBarLook.describeKeys(hasItemsBelow), Modifier.weight(1f).align(Alignment.CenterVertically).padding(start = 12.dp))
        }
    }
}

@Composable
private fun TabItem(tab: Tab, isFocused: Boolean, isOpen: Boolean) {
    Row(
        Modifier.height(42.dp).clip(RoundedCornerShape(21.dp)).background(FocusColors.findFillColor(isFocused, TabBarLook.findRestingFill(isOpen))).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(TabBarLook.findIcon(tab), contentDescription = null, Modifier.size(20.dp), tint = FocusColors.findContentColor(isFocused))
        Text(TabBarLook.findLabel(tab), style = TextStyles.body, color = FocusColors.findContentColor(isFocused))
    }
}

@Composable
fun PinPromptView(prompt: PinPrompt) {
    Column(Modifier.fillMaxSize().background(Palette.background), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(prompt.title, style = TextStyles.display, color = Palette.text)
        Row(Modifier.padding(vertical = 20.dp), Arrangement.spacedBy(14.dp)) {
            repeat(PinPrompt.LENGTH) { index -> Box(Modifier.size(20.dp).clip(CircleShape).background(TabBarLook.findDotColor(index < prompt.entered.length))) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(PinPrompt.DIGITS) { digit -> DigitKey(digit, digit == prompt.digit) }
        }
        Text(TabBarLook.findPinHint(prompt), Modifier.padding(top = 18.dp), style = TextStyles.body, color = Palette.muted)
    }
}

@Composable
private fun DigitKey(digit: Int, isFocused: Boolean) {
    Box(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(FocusColors.findFillColor(isFocused, Palette.surface)), contentAlignment = Alignment.Center) {
        Text("$digit", style = TextStyles.title, color = FocusColors.findContentColor(isFocused))
    }
}

private object TabBarLook {
    fun describeKeys(hasItemsBelow: Boolean): String = when {
        hasItemsBelow -> "OK openen   ·   ▼ naar beneden"
        else -> "OK openen"
    }

    fun findPinHint(prompt: PinPrompt): String = when {
        prompt.isWrong -> "Die code klopt niet, probeer het nog eens"
        else -> "Kies vier cijfers met ◀ ▶ en OK"
    }

    fun findDotColor(isFilled: Boolean): Color = when {
        isFilled -> Palette.accent
        else -> Palette.raised
    }

    fun findRestingFill(isOpen: Boolean): Color = when {
        isOpen -> Palette.raised
        else -> Color.Transparent
    }

    fun findIcon(tab: Tab): ImageVector = when (tab) {
        Tab.START -> Icons.Rounded.Home
        Tab.TV -> Icons.Rounded.LiveTv
        Tab.FOLDERS -> Icons.Rounded.Folder
        Tab.SEARCH -> Icons.Rounded.Search
        Tab.SETTINGS -> Icons.Rounded.Settings
    }

    fun findLabel(tab: Tab): String = when (tab) {
        Tab.START -> "Start"
        Tab.TV -> "Tv"
        Tab.FOLDERS -> "Mappen"
        Tab.SEARCH -> "Zoeken"
        Tab.SETTINGS -> "Instellingen"
    }
}
