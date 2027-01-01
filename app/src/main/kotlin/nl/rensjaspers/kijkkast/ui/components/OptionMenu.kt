package nl.rensjaspers.kijkkast.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import nl.rensjaspers.kijkkast.ui.input.RemoteKey
import nl.rensjaspers.kijkkast.ui.input.RemotePress

data class MenuOption(val label: String, val isChecked: Boolean = false, val icon: ImageVector? = null, val run: () -> Unit)

data class OptionMenu(val title: String, val options: List<MenuOption>, val selected: Int = 0, val subtitle: String? = null) {
    fun handle(press: RemotePress, replaceMenu: (OptionMenu?) -> Unit) {
        when (press.key) {
            RemoteKey.UP -> replaceMenu(copy(selected = (selected - 1).coerceAtLeast(0)))
            RemoteKey.DOWN -> replaceMenu(copy(selected = (selected + 1).coerceAtMost(options.lastIndex)))
            RemoteKey.BACK -> replaceMenu(null)
            RemoteKey.OK -> {
                replaceMenu(null)
                options[selected].run()
            }
            else -> Unit
        }
    }

    companion object {
        fun createPicker(title: String, options: List<MenuOption>): OptionMenu {
            return OptionMenu(title, options, options.indexOfFirst { it.isChecked }.coerceAtLeast(0))
        }

        fun createConfirmation(question: String, refusal: String, consent: String, run: () -> Unit): OptionMenu {
            return OptionMenu(question, listOf(MenuOption(refusal) {}, MenuOption(consent, run = run)))
        }
    }
}
