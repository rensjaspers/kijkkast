package nl.rensjaspers.kijkkast.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

@Composable
fun MenuOverlay(menu: OptionMenu) {
    Box(Modifier.fillMaxSize().background(Palette.scrim), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(440.dp).clip(RoundedCornerShape(16.dp)).background(Palette.surface).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MenuHeading(menu)
            menu.options.forEachIndexed { index, option -> MenuRow(option, index == menu.selected) }
        }
    }
}

@Composable
private fun MenuHeading(menu: OptionMenu) {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
        Text(menu.title, style = TextStyles.title, color = Palette.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        menu.subtitle?.let { Text(it, style = TextStyles.meta, color = Palette.muted) }
    }
}

@Composable
private fun MenuRow(option: MenuOption, isFocused: Boolean) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(FocusColors.findFillColor(isFocused)).heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        option.icon?.let { Icon(it, contentDescription = null, tint = FocusColors.findContentColor(isFocused)) }
        Text(option.label, Modifier.weight(1f), style = TextStyles.body, color = FocusColors.findContentColor(isFocused), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (option.isChecked) {
            Icon(Icons.Rounded.Check, contentDescription = "Gekozen", tint = FocusColors.findContentColor(isFocused))
        }
    }
}

@Composable
fun Message(icon: ImageVector, title: String, explanation: String) {
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, Modifier.size(56.dp), tint = Palette.accent)
        Text(title, Modifier.padding(top = 16.dp), style = TextStyles.title, color = Palette.text)
        Text(explanation, Modifier.padding(top = 6.dp).width(520.dp), style = TextStyles.body, color = Palette.muted, textAlign = TextAlign.Center)
    }
}

@Composable
fun KeyHint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = TextStyles.meta, color = Palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
