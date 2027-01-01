package nl.rensjaspers.kijkkast.ui.shell

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import nl.rensjaspers.kijkkast.data.SettingsStore
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress

class PinGate(private val settings: SettingsStore, private val state: MutableStateFlow<ShellState>) {
    val isLocked: Boolean get() = settings.settings.value.pin != null

    fun ask(proceed: () -> Unit) {
        val pin = settings.settings.value.pin
        if (pin == null) {
            proceed()
            return
        }
        show(PinPrompt("Pincode", pin) { proceed() })
    }

    fun choose() = show(PinPrompt("Kies een pincode", null, acceptPin = ::confirm))

    fun handle(prompt: PinPrompt, press: RemotePress) {
        if (press.key == RemoteKey.BACK) {
            show(null)
            return
        }
        val next = prompt.handle(press)
        show(next.takeUnless(PinPrompt::isAccepted))
        if (next.isAccepted) {
            next.acceptPin(next.entered)
        }
    }

    private fun confirm(pin: String) = show(PinPrompt("Nog een keer dezelfde pincode", pin) { settings.update { it.copy(pin = pin) } })

    private fun show(prompt: PinPrompt?) = state.update { it.copy(pinPrompt = prompt) }
}
