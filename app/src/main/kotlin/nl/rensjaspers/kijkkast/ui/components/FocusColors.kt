package nl.rensjaspers.kijkkast.ui.components

import androidx.compose.ui.graphics.Color
import nl.rensjaspers.kijkkast.ui.theme.Palette

object FocusColors {
    fun findContentColor(isFocused: Boolean): Color = when {
        isFocused -> Palette.onFocus
        else -> Palette.text
    }

    fun findMutedColor(isFocused: Boolean): Color = when {
        isFocused -> Palette.onFocusMuted
        else -> Palette.muted
    }

    fun findFillColor(isFocused: Boolean, resting: Color = Color.Transparent): Color = when {
        isFocused -> Palette.text
        else -> resting
    }
}
