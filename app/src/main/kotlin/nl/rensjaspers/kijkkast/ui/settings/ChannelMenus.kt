package nl.rensjaspers.kijkkast.ui.settings

import nl.rensjaspers.kijkkast.domain.Channel
import nl.rensjaspers.kijkkast.ui.components.MenuOption
import nl.rensjaspers.kijkkast.ui.components.OptionMenu

class ChannelMenus(private val presenter: ChannelEditorPresenter) {
    fun createMenu(channel: Channel): OptionMenu = OptionMenu(
        channel.name,
        listOf(
            MenuOption("Programma's kiezen") { presenter.enterChoices() },
            MenuOption(describeToggle(channel)) { presenter.toggleEnabled(channel) },
            MenuOption("Naam wijzigen") { presenter.editName(channel) },
            MenuOption("Zender verwijderen") { confirmRemoval(channel) },
        ),
    )

    private fun confirmRemoval(channel: Channel) = presenter.showMenu(
        OptionMenu.createConfirmation("${channel.name} verwijderen?", "Nee, houden", "Ja, verwijderen") { presenter.remove(channel) },
    )

    fun confirmRestore() = presenter.showMenu(
        OptionMenu.createConfirmation("Alle zenders terugzetten? Je eigen zenders en keuzes verdwijnen.", "Nee, laat zo", "Ja, terugzetten") {
            presenter.restoreDefaults()
        },
    )

    private fun describeToggle(channel: Channel): String {
        if (channel.isEnabled) {
            return "Zender uitzetten"
        }
        return "Zender aanzetten"
    }
}
