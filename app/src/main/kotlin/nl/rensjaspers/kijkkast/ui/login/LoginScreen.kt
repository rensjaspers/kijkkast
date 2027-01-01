package nl.rensjaspers.kijkkast.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.ui.components.FocusColors
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles

@Composable
fun LoginScreen(presenter: LoginPresenter) {
    val state by presenter.state.collectAsStateWithLifecycle()
    val serverUrl = rememberTextFieldState(state.serverUrl)
    Row(
        Modifier.fillMaxSize().padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.screenVertical),
        horizontalArrangement = Arrangement.spacedBy(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CodePanel(state, Modifier.weight(1f))
        LoginForm(serverUrl, { presenter.requestCode(serverUrl.text.toString()) }) { name, password ->
            presenter.logIn(serverUrl.text.toString(), name, password)
        }
    }
}

@Composable
private fun CodePanel(state: LoginState, modifier: Modifier) {
    Column(modifier, Arrangement.spacedBy(12.dp)) {
        Text("Welkom bij Kijkkast", style = TextStyles.display, color = Palette.text)
        Text("Open Jellyfin op je telefoon of computer. Ga naar je gebruiker, kies Quick Connect en vul deze code in:", style = TextStyles.body, color = Palette.muted)
        Text(state.code ?: "······", style = TextStyles.display.copy(fontSize = 64.sp, lineHeight = 72.sp, letterSpacing = 8.sp), color = Palette.accent)
        Text(LoginScreenLook.describeStatus(state), style = TextStyles.body, color = Palette.text)
    }
}

@Composable
private fun LoginForm(serverUrl: TextFieldState, requestCode: () -> Unit, logIn: (String, String) -> Unit) {
    val userName = rememberTextFieldState()
    val password = remember { TextFieldState() }
    DisposableEffect(password) { onDispose { password.clearText() } }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.width(360.dp), Arrangement.spacedBy(10.dp)) {
        Field("Adres van Jellyfin") { PlainInput(serverUrl, KeyboardType.Uri, it) }
        Button(requestCode, Modifier.focusRequester(focus)) { Text("Nieuwe code", style = TextStyles.body) }
        Text("Of log in met je wachtwoord", Modifier.padding(top = 12.dp), style = TextStyles.body, color = Palette.muted)
        Field("Gebruikersnaam") { PlainInput(userName, KeyboardType.Text, it) }
        Field("Wachtwoord") { SecretInput(password, it) }
        Button({ logIn(userName.text.toString(), password.text.toString()) }) { Text("Inloggen", style = TextStyles.body) }
    }
}

@Composable
private fun Field(label: String, input: @Composable (Modifier) -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Palette.surface).border(3.dp, FocusColors.findFillColor(isFocused), shape).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(label, style = TextStyles.meta, color = Palette.muted)
        input(Modifier.fillMaxWidth().onFocusChanged { isFocused = it.isFocused })
    }
}

@Composable
private fun PlainInput(state: TextFieldState, keyboard: KeyboardType, modifier: Modifier) {
    BasicTextField(
        state,
        modifier,
        textStyle = inputStyle,
        cursorBrush = SolidColor(Palette.accent),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next, autoCorrectEnabled = false),
    )
}

@Composable
private fun SecretInput(state: TextFieldState, modifier: Modifier) {
    BasicSecureTextField(state, modifier, textStyle = inputStyle, cursorBrush = SolidColor(Palette.accent))
}

private val inputStyle = TextStyles.body.copy(color = Palette.text)

private object LoginScreenLook {
    fun describeStatus(state: LoginState): String = when {
        state.error == LoginError.SERVER_UNREACHABLE -> "Jellyfin is niet bereikbaar op dit adres."
        state.error == LoginError.WRONG_PASSWORD -> "Dat is niet gelukt. Controleer naam en wachtwoord."
        state.error == LoginError.CODE_EXPIRED -> "De code is verlopen. Kies Nieuwe code."
        state.error == LoginError.INVALID_ADDRESS -> "Dit adres klopt niet. Voorbeeld: 192.168.1.10:8096"
        state.isBusy -> "Verbinden met Jellyfin…"
        state.code != null -> "Zodra je de code bevestigt, gaat Kijkkast vanzelf open."
        else -> "Vul rechts het adres van Jellyfin in."
    }
}
