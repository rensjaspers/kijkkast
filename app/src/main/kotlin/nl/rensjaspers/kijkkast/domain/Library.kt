package nl.rensjaspers.kijkkast.domain

class Library(items: List<MediaItem>) {
    private val sourceItems = items.associateBy { it.id }
    private val sourceChildren = items.groupBy { it.parentId }
    private val visibleItems = mutableMapOf<String, MediaItem>()
    private val visibleChildren = mutableMapOf<String?, List<MediaItem>>()
    private val videosByFolder = mutableMapOf<String, List<MediaItem>>()
    private val videosInsideFolder = mutableMapOf<String, MediaItem>()

    private val foldersWithDownloads by lazy { sourceItems.values.filter { it.hasDownloadedImage }.flatMap(::listSourceFolders).toSet() }

    val topLevel: List<MediaItem>
    val videos: List<MediaItem>
    val folders: List<MediaItem>

    init {
        topLevel = registerChildren(ROOT, findTopLevel(items))
        videos = topLevel.flatMap(::listVideosUnder).distinctBy { it.id }
        folders = visibleItems.values.filter { it.isFolder }
    }

    fun find(id: String): MediaItem? = visibleItems[id]

    fun listChildren(folderId: String?): List<MediaItem> = visibleChildren[folderId].orEmpty()

    fun listVideosUnder(item: MediaItem): List<MediaItem> {
        if (!item.isFolder) {
            return listOf(item)
        }
        return videosByFolder[item.id].orEmpty()
    }

    fun listAncestors(id: String): List<MediaItem> {
        return generateSequence(find(id)?.parentId?.let(::find)) { it.parentId?.let(::find) }.toList().asReversed()
    }

    fun findVideoInsideFolder(shown: MediaItem): MediaItem? = videosInsideFolder[shown.id]

    fun describePositionInside(item: MediaItem, video: MediaItem): String {
        val source = sourceItems.getValue(video.id)
        val inside = generateSequence(source) { it.parentId?.let(sourceItems::get) }.takeWhile { it.parentId != item.parentId }.toList()
        return inside.asReversed().ifEmpty { listOf(source) }.joinToString("\u0000", transform = ::describeOrder)
    }

    private fun describeOrder(item: MediaItem): String {
        if (item.isFolder) {
            return "0${item.sortName}\u0001${item.name}"
        }
        return "1${item.sortName}\u0001${item.name}"
    }

    fun buildPath(item: MediaItem): String = (listAncestors(item.id) + item).joinToString(PATH_SEPARATOR) { it.name }

    fun findArtwork(item: MediaItem): MediaItem? {
        if (!item.isFolder || (item.imageTag != null && item.id !in foldersWithDownloads)) {
            return item
        }
        val candidates = listVideosUnder(item)
        return candidates.firstOrNull { it.imageTag != null } ?: candidates.firstOrNull()
    }

    fun copyWithWatchState(id: String, watch: WatchState): Library {
        return Library(sourceItems.values.map { replaceWatchState(it, id, watch) })
    }

    private fun replaceWatchState(item: MediaItem, id: String, watch: WatchState): MediaItem {
        if (item.id != id) {
            return item
        }
        return item.copy(watch = watch)
    }

    private fun listSourceFolders(item: MediaItem): List<String> {
        return generateSequence(item.parentId) { sourceItems[it]?.parentId }.toList()
    }

    private fun findTopLevel(items: List<MediaItem>): List<MediaItem> {
        var level = items.filter { it.parentId == null || it.parentId !in sourceItems }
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
        videosByFolder[folder.id] = children.flatMap(::listVideosUnder)
        visibleItems[folder.id] = folder
        return folder
    }

    private fun registerSingleVideo(folder: MediaItem, video: MediaItem): MediaItem {
        val named = video.copy(name = folder.name, sortName = folder.sortName, parentId = folder.parentId)
        visibleItems[named.id] = named
        videosInsideFolder[named.id] = video
        return named
    }

    companion object {
        const val PATH_SEPARATOR = "/"
        private val ROOT: String? = null
        private val IN_ORDER = compareBy<MediaItem>({ !it.isFolder }, { it.sortName }, { it.name })
    }
}
