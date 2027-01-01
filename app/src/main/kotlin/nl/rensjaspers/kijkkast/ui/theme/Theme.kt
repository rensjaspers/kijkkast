package nl.rensjaspers.kijkkast.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import nl.rensjaspers.kijkkast.R

object Palette {
    val background = Color(0xFF0E1219)
    val surface = Color(0xFF1A202C)
    val raised = Color(0xFF2B3446)
    val text = Color(0xFFFFFFFF)
    val muted = Color(0xFFC3CBD9)
    val accent = Color(0xFFFFC94D)
    val onFocus = Color(0xFF10141C)
    val onFocusMuted = Color(0xFF444C5C)
    val scrim = Color(0xD90A0D13)
}

object Spacing {
    val screenHorizontal = 48.dp
    val screenVertical = 27.dp
}

private object Nunito {
    val family = FontFamily(createFont(500), createFont(700), createFont(800))

    @OptIn(ExperimentalTextApi::class)
    private fun createFont(weight: Int) = Font(
        R.font.nunito,
        FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )
}

object TextStyles {
    val display = TextStyle(fontFamily = Nunito.family, fontWeight = FontWeight(800), fontSize = 30.sp, lineHeight = 36.sp)
    val title = TextStyle(fontFamily = Nunito.family, fontWeight = FontWeight(800), fontSize = 22.sp, lineHeight = 28.sp)
    val body = TextStyle(fontFamily = Nunito.family, fontWeight = FontWeight(700), fontSize = 17.sp, lineHeight = 21.sp, hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph, localeList = LocaleList("nl"))
    val meta = TextStyle(fontFamily = Nunito.family, fontWeight = FontWeight(700), fontSize = 14.sp, lineHeight = 18.sp)
}

@Composable
fun KijkkastTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.accent,
            onPrimary = Palette.onFocus,
            background = Palette.background,
            onBackground = Palette.text,
            surface = Palette.surface,
            onSurface = Palette.text,
        ),
        content = content,
    )
}
