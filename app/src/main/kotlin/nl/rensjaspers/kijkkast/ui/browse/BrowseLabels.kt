package nl.rensjaspers.kijkkast.ui.browse

import nl.rensjaspers.kijkkast.data.ViewMode
import nl.rensjaspers.kijkkast.domain.SortOrder

object BrowseLabels {
    fun describe(order: SortOrder): String = when (order) {
        SortOrder.IN_ORDER -> "Op volgorde"
        SortOrder.NEWEST -> "Nieuwste eerst"
        SortOrder.SHORTEST -> "Kortste eerst"
        SortOrder.LONGEST -> "Langste eerst"
    }

    fun describe(mode: ViewMode): String = when (mode) {
        ViewMode.COLUMNS -> "Kolommen"
        ViewMode.LIST -> "Lijst"
        ViewMode.TILES -> "Tegels"
    }
}
