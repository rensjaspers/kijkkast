package nl.rensjaspers.kijkkast.domain

enum class SortOrder { IN_ORDER, NEWEST, SHORTEST, LONGEST }

class ItemSorter(private val library: Library) {
    fun sort(items: List<MediaItem>, order: SortOrder): List<MediaItem> {
        if (order == SortOrder.IN_ORDER) {
            return items
        }
        val keys = items.associate { it.id to measure(it, order) }
        return items.sortedWith(compareBy({ !it.isFolder }, { keys[it.id] }))
    }

    fun listVideosUnder(folder: MediaItem, order: SortOrder): List<MediaItem> {
        return sort(library.listVideosUnder(folder), order)
    }

    fun listVideosAround(video: MediaItem, order: SortOrder): List<MediaItem> {
        val isFolderWithOneVideo = library.findVideoInsideFolder(video) != null
        val folder = video.parentId?.let(library::find)
        if (isFolderWithOneVideo && folder != null) {
            return listVideosUnder(folder, order)
        }
        return sort(library.listChildren(video.parentId), order).filterNot { it.isFolder }
    }

    private fun measure(item: MediaItem, order: SortOrder): Long = when (order) {
        SortOrder.IN_ORDER -> 0
        SortOrder.NEWEST -> -findAddedAt(item)
        SortOrder.SHORTEST -> measureRuntime(item)
        SortOrder.LONGEST -> -measureRuntime(item)
    }

    private fun findAddedAt(item: MediaItem): Long = library.listVideosUnder(item).maxOfOrNull { it.addedAt } ?: 0

    private fun measureRuntime(item: MediaItem): Long = library.listVideosUnder(item).sumOf { it.runtimeMs }
}
