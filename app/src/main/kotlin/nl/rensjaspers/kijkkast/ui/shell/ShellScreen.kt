package nl.rensjaspers.kijkkast.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Text
import nl.rensjaspers.kijkkast.data.Settings
import nl.rensjaspers.kijkkast.ui.browse.BrowseScreen
import nl.rensjaspers.kijkkast.ui.components.LocalImages
import nl.rensjaspers.kijkkast.ui.components.Message
import nl.rensjaspers.kijkkast.ui.input.RemoteInput
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.login.LoginScreen
import nl.rensjaspers.kijkkast.ui.player.PlayerScreen
import nl.rensjaspers.kijkkast.ui.search.SearchScreen
import nl.rensjaspers.kijkkast.ui.settings.ChannelEditorScreen
import nl.rensjaspers.kijkkast.ui.settings.SettingsScreen
import nl.rensjaspers.kijkkast.ui.start.StartScreen
import nl.rensjaspers.kijkkast.ui.theme.Palette
import nl.rensjaspers.kijkkast.ui.theme.Spacing
import nl.rensjaspers.kijkkast.ui.theme.TextStyles
import nl.rensjaspers.kijkkast.ui.tv.TvScreen

@Composable
fun ShellScreen(viewModel: ShellViewModel, settings: Settings) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler { viewModel.handle(RemotePress(RemoteKey.BACK)) }
    CompositionLocalProvider(LocalImages provides viewModel.images::findImage) {
        Box(Modifier.fillMaxSize().background(Palette.background)) {
            val login = state.login
            if (login != null) {
                LoginScreen(login)
            } else {
                RemoteArea(viewModel) { ActiveScreen(viewModel, state, settings) }
            }
            ExitHint(state.isExitHintVisible)
        }
    }
}

@Composable
private fun RemoteArea(viewModel: ShellViewModel, content: @Composable () -> Unit) {
    val focus = remember { FocusRequester() }
    val input = remember(viewModel) { RemoteInput(viewModel::handle) }
    Box(Modifier.fillMaxSize().onPreviewKeyEvent { input.handle(it.nativeKeyEvent) }.focusRequester(focus).focusable()) { content() }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

@Composable
private fun ActiveScreen(viewModel: ShellViewModel, state: ShellState, settings: Settings) {
    when {
        state.player != null -> StoredImages(viewModel) { PlayerScreen(state.player, settings.isAutoplayOn) }
        state.tv != null -> StoredImages(viewModel) { TvScreen(state.tv) }
        state.hasLoadFailed -> Message(Icons.Rounded.CloudOff, "Jellyfin is niet bereikbaar", "Staat de server aan? Druk op OK om het opnieuw te proberen.")
        state.channelEditor != null -> ChannelEditorScreen(state.channelEditor)
        else -> TabbedContent(viewModel, state)
    }
    state.pinPrompt?.let { PinPromptView(it) }
}

@Composable
private fun StoredImages(viewModel: ShellViewModel, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalImages provides viewModel.images::findStoredImage, content = content)
}

@Composable
private fun TabbedContent(viewModel: ShellViewModel, state: ShellState) {
    val isActive = state.focusedTab == null && state.pinPrompt == null
    Column(Modifier.fillMaxSize()) {
        TabBar(state, hasItemsBelow = !viewModel.tabs.isWithoutItems(state.tab))
        when (state.tab) {
            Tab.START, Tab.TV -> StartContent(viewModel, state, isActive)
            Tab.FOLDERS -> BrowseScreen(viewModel.browse, isActive)
            Tab.SEARCH -> SearchScreen(viewModel.search, isActive)
            Tab.SETTINGS -> SettingsScreen(viewModel.settings, isActive)
        }
    }
}

@Composable
private fun StartContent(viewModel: ShellViewModel, state: ShellState, isActive: Boolean) {
    val start by viewModel.start.state.collectAsStateWithLifecycle()
    when {
        start.rows.isNotEmpty() -> StartScreen(viewModel.start, isActive)
        state.isLoading -> Message(Icons.Rounded.HourglassTop, "Even geduld", "Je video's worden opgehaald.")
        else -> Message(Icons.Rounded.CloudOff, "Nog geen video's", "Deze Jellyfin-gebruiker ziet geen mappen met video's.")
    }
}

@Composable
private fun BoxScope.ExitHint(isVisible: Boolean) {
    if (isVisible) {
        Text(
            "Druk nog een keer op Terug om te stoppen",
            Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.screenVertical).clip(RoundedCornerShape(24.dp)).background(Palette.accent).padding(horizontal = 24.dp, vertical = 12.dp),
            style = TextStyles.body,
            color = Palette.onFocus,
        )
    }
}
