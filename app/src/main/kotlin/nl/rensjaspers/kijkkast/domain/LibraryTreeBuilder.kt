package nl.rensjaspers.kijkkast.domain

class LibraryTreeBuilder(items: List<MediaItem>) {
    private val sourceItems = items.associateBy { it.id }
    private val sourceChildren = sourceItems.values.groupBy { it.parentId }
    private val visibleItems = mutableMapOf<String, MediaItem>()
    private val visibleChildren = mutableMapOf<String?, List<MediaItem>>()
    private val videosByFolder = mutableMapOf<String, List<MediaItem>>()
    private val videosInsideFolder = mutableMapOf<String, MediaItem>()

    fun build(): LibraryTree {
        registerChildren(ROOT, findTopLevel())
        return LibraryTree(sourceItems, visibleItems, visibleChildren, videosByFolder, videosInsideFolder)
    }

    private fun findTopLevel(): List<MediaItem> {
        var level = sourceItems.values.filter { it.parentId == null || it.parentId !in sourceItems }
        while (level.size == 1 && level.single().isFolder) {
            level = sourceChildren[level.single().id].orEmpty()
        }
        return level
    }

    private fun registerChildren(folderId: String?, children: List<MediaItem>): List<MediaItem> {
        val visible = children.sortedWith(IN_ORDER).mapNotNull { registerItem(it, folderId) }
        visibleChildren[folderId] = visible
        return visible
    }

    private fun registerItem(item: MediaItem, parentId: String?): MediaItem? {
        val placed = item.copy(parentId = parentId)
        if (placed.isFolder) {
            return registerFolder(placed)
        }
        visibleItems[placed.id] = placed
        return placed
    }

    private fun registerFolder(folder: MediaItem): MediaItem? {
        val children = registerChildren(folder.id, sourceChildren[folder.id].orEmpty())
        if (children.isEmpty()) {
            return null
        }
        if (folder.parentId != ROOT && children.size == 1 && !children.single().isFolder) {
            return registerSingleVideo(folder, children.single())
        }
        videosByFolder[folder.id] = children.flatMap(::listVideos)
        visibleItems[folder.id] = folder
        return folder
    }

    private fun listVideos(item: MediaItem): List<MediaItem> {
        if (!item.isFolder) {
            return listOf(item)
        }
        return videosByFolder[item.id].orEmpty()
    }

    private fun registerSingleVideo(folder: MediaItem, video: MediaItem): MediaItem {
        val named = video.copy(name = folder.name, sortName = folder.sortName, parentId = folder.parentId)
        visibleItems[named.id] = named
        videosInsideFolder[named.id] = video
        return named
    }

    private companion object {
        val ROOT: String? = null
        val IN_ORDER = compareBy<MediaItem>({ !it.isFolder }, { it.sortName }, { it.name })
    }
}
