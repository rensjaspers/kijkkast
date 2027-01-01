package nl.rensjaspers.kijkkast.ui.shell

import nl.rensjaspers.kijkkast.data.ChannelOverviewRepository
import nl.rensjaspers.kijkkast.data.LibraryRepository

class TabContents(private val overviews: ChannelOverviewRepository, private val library: LibraryRepository) {
    fun findEntryFocus(tab: Tab): Tab? = tab.takeIf(::isWithoutItems)

    fun isWithoutItems(tab: Tab): Boolean {
        val shown = overviews.overview.value?.library
        return when (tab) {
            Tab.START, Tab.TV -> shown == null || shown.topLevel.isEmpty()
            Tab.FOLDERS -> library.library.value == null
            else -> false
        }
    }
}
