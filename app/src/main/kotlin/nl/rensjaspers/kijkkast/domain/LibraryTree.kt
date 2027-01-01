package nl.rensjaspers.kijkkast.domain

data class LibraryTree(
    val sourceItems: Map<String, MediaItem>,
    val visibleItems: Map<String, MediaItem>,
    val visibleChildren: Map<String?, List<MediaItem>>,
    val videosByFolder: Map<String, List<MediaItem>>,
    val videosInsideFolder: Map<String, MediaItem>,
) {
    fun replaceWatchState(id: String, watch: WatchState): LibraryTree {
        val parents = listParents(id)
        return copy(
            sourceItems = replaceItem(sourceItems, id, watch),
            visibleItems = replaceItem(visibleItems, id, watch),
            visibleChildren = replaceInLists(visibleChildren, parents.take(1), id, watch),
            videosByFolder = replaceInLists(videosByFolder, parents.filterNotNull(), id, watch),
            videosInsideFolder = replaceItem(videosInsideFolder, id, watch),
        )
    }

    private fun listParents(id: String): List<String?> {
        val item = visibleItems[id] ?: return emptyList()
        return generateSequence(item) { it.parentId?.let(visibleItems::get) }.map { it.parentId }.toList()
    }

    private fun replaceItem(items: Map<String, MediaItem>, id: String, watch: WatchState): Map<String, MediaItem> {
        val item = items[id] ?: return items
        return items + (id to item.copy(watch = watch))
    }

    private fun <K> replaceInLists(lists: Map<K, List<MediaItem>>, keys: List<K>, id: String, watch: WatchState): Map<K, List<MediaItem>> {
        return lists + keys.associateWith { key -> lists[key].orEmpty().map { replaceWatch(it, id, watch) } }
    }

    private fun replaceWatch(item: MediaItem, id: String, watch: WatchState): MediaItem {
        if (item.id != id) {
            return item
        }
        return item.copy(watch = watch)
    }
}
