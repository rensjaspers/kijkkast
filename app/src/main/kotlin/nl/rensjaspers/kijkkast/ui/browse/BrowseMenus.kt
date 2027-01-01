package nl.rensjaspers.kijkkast.ui.browse

import nl.rensjaspers.kijkkast.data.SettingsStore
import nl.rensjaspers.kijkkast.data.ViewMode
import nl.rensjaspers.kijkkast.domain.SortOrder
import nl.rensjaspers.kijkkast.ui.components.MenuOption
import nl.rensjaspers.kijkkast.ui.components.OptionMenu

class BrowseMenus(private val settings: SettingsStore) {
    fun createSortMenu(current: SortOrder): OptionMenu {
        return OptionMenu.createPicker("Sorteren", SortOrder.entries.map { order ->
            MenuOption(BrowseLabels.describe(order), order == current) { settings.update { it.copy(sortOrder = order) } }
        })
    }

    fun createViewMenu(current: ViewMode): OptionMenu {
        return OptionMenu.createPicker("Weergave", ViewMode.entries.map { mode ->
            MenuOption(BrowseLabels.describe(mode), mode == current) { settings.update { it.copy(viewMode = mode) } }
        })
    }
}
