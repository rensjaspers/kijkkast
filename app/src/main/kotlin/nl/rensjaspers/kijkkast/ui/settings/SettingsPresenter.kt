package nl.rensjaspers.kijkkast.ui.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.SettingsStore
import nl.rensjaspers.kijkkast.ui.components.OptionMenu
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress
import nl.rensjaspers.kijkkast.ui.shell.Navigator
import nl.rensjaspers.kijkkast.ui.shell.RemoteScreen

data class SettingRow(val title: String, val value: String, val explanation: String, val run: () -> Unit)

data class SettingsState(val rows: List<SettingRow> = emptyList(), val selected: Int = 0, val menu: OptionMenu? = null)

interface SettingsActions {
    fun refreshLibrary()
    fun choosePin()
    fun logOut()
}

class SettingsPresenter(
    scope: CoroutineScope,
    private val settings: SettingsStore,
    private val navigator: Navigator,
    private val actions: SettingsActions,
) : RemoteScreen {
    private val mutableState = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = mutableState.asStateFlow()

    init {
        scope.launch { settings.settings.collect { mutableState.update { state -> state.copy(rows = listRows()) } } }
    }

    override fun handle(press: RemotePress) {
        val menu = state.value.menu
        if (menu != null) {
            menu.handle(press) { next -> mutableState.update { it.copy(menu = next) } }
        } else {
            handleRows(press)
        }
    }

    private fun handleRows(press: RemotePress) {
        when (press.key) {
            RemoteKey.UP -> moveUp(press)
            RemoteKey.DOWN -> mutableState.update { it.copy(selected = (it.selected + 1).coerceAtMost(it.rows.lastIndex)) }
            RemoteKey.OK -> state.value.rows[state.value.selected].run()
            RemoteKey.BACK -> navigator.openStart()
            else -> Unit
        }
    }

    private fun moveUp(press: RemotePress) {
        if (state.value.selected > 0) {
            mutableState.update { it.copy(selected = it.selected - 1) }
        } else if (!press.isRepeat) {
            navigator.moveToTabs()
        }
    }

    private fun listRows(): List<SettingRow> = listOf(
        SettingRow("Tv-zenders", "", "Kies welke programma's op welke zender komen", navigator::openChannelSettings),
        createAutoplayRow(),
        createPinRow(),
        SettingRow("Bibliotheek vernieuwen", "", "Haal nieuwe video's meteen op", actions::refreshLibrary),
        SettingRow("Uitloggen", "", "Daarna moet je opnieuw koppelen met Jellyfin") { confirmLogOut() },
    )

    private fun createAutoplayRow(): SettingRow {
        return SettingRow("Automatisch doorspelen", describe(settings.settings.value.isAutoplayOn), "Ga vanzelf door met de volgende video") {
            settings.update { it.copy(isAutoplayOn = !it.isAutoplayOn) }
        }
    }

    private fun createPinRow(): SettingRow {
        val hasPin = settings.settings.value.pin != null
        return SettingRow("Pincode", describe(hasPin), "Houdt kinderen uit Instellingen en de zenderkeuzes") {
            if (hasPin) {
                settings.update { it.copy(pin = null) }
            } else {
                actions.choosePin()
            }
        }
    }

    private fun confirmLogOut() = mutableState.update {
        it.copy(menu = OptionMenu.createConfirmation("Uitloggen?", "Nee, blijf ingelogd", "Ja, uitloggen", actions::logOut))
    }

    private fun describe(isOn: Boolean): String {
        if (isOn) {
            return "Aan"
        }
        return "Uit"
    }
}
