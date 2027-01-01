package nl.rensjaspers.kijkkast.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.BuildConfig
import nl.rensjaspers.kijkkast.ui.components.KeyHint
import nl.rensjaspers.kijkkast.ui.components.MenuOverlay
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

@Composable
fun SettingsScreen(presenter: SettingsPresenter, isActive: Boolean) {
    val state by presenter.state.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
            state.rows.forEachIndexed { index, row -> SettingRowView(row, isActive && index == state.selected) }
            KeyHint(SettingsScreenLook.describeKeys(isActive), Modifier.padding(top = 4.dp, start = 18.dp))
        }
        state.menu?.let { MenuOverlay(it) }
    }
}

@Composable
private fun SettingRowView(row: SettingRow, isFocused: Boolean) {
    Row(
        Modifier.fillMaxWidth().height(66.dp).clip(RoundedCornerShape(12.dp)).background(FocusColors.findFillColor(isFocused, Palette.surface)).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.title, style = TextStyles.body, color = FocusColors.findContentColor(isFocused))
            Text(row.explanation, style = TextStyles.meta, color = FocusColors.findMutedColor(isFocused))
        }
        Text(row.value, style = TextStyles.title, color = FocusColors.findContentColor(isFocused))
    }
}

private object SettingsScreenLook {
    fun describeKeys(isActive: Boolean): String = when {
        isActive -> "OK kiezen   ·   Terug naar Start   ·   Kijkkast ${BuildConfig.VERSION_NAME}"
        else -> "Kijkkast ${BuildConfig.VERSION_NAME}"
    }
}
