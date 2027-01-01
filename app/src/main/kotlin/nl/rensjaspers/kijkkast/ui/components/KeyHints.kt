package nl.rensjaspers.kijkkast.ui.components

import nl.rensjaspers.kijkkast.domain.MediaItem

object KeyHints {
    fun describeHolding(item: MediaItem?): String {
        if (item?.isFolder == true) {
            return "OK vasthouden: alles afspelen of shuffle"
        }
        return "OK vasthouden voor meer"
    }
}
