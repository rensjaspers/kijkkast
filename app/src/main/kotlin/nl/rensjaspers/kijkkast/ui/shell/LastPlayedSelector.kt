package nl.rensjaspers.kijkkast.ui.shell

import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.ui.browse.BrowsePresenter
import nl.rensjaspers.kijkkast.ui.search.SearchPresenter
import nl.rensjaspers.kijkkast.ui.start.StartPresenter

class LastPlayedSelector(private val start: StartPresenter, private val browse: BrowsePresenter, private val search: SearchPresenter) {
    fun select(tab: Tab, video: MediaItem) {
        when (tab) {
            Tab.FOLDERS -> browse.showVideo(video)
            Tab.SEARCH -> search.selectItem(video)
            else -> start.selectItem(video)
        }
    }
}
