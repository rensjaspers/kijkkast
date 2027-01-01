package nl.rensjaspers.kijkkast.data

import nl.rensjaspers.kijkkast.domain.MediaItem

class ItemPager(private val pageSize: Int, private val loadPage: suspend (startIndex: Int) -> List<MediaItem>) {
    suspend fun loadAll(): List<MediaItem> {
        val items = linkedMapOf<String, MediaItem>()
        var startIndex = 0
        do {
            val knownCount = items.size
            val page = loadPage(startIndex)
            page.associateByTo(items) { it.id }
            startIndex += page.size
        } while (page.size == pageSize && items.size > knownCount)
        return items.values.toList()
    }
}
