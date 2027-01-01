package nl.rensjaspers.kijkkast.domain

class Library private constructor(private val tree: LibraryTree, private val artworkByFolder: Map<String, MediaItem?>, val structure: Any) {
    private constructor(tree: LibraryTree) : this(tree, FolderArtworkFinder(tree).findAll(), Any())

    constructor(items: List<MediaItem>) : this(LibraryTreeBuilder(items).build())

    val topLevel: List<MediaItem> = tree.visibleChildren[null].orEmpty()
    val videos: List<MediaItem> = topLevel.flatMap(::listVideosUnder).distinctBy { it.id }
    val folders: List<MediaItem> = tree.visibleItems.values.filter { it.isFolder }

    fun find(id: String): MediaItem? = tree.visibleItems[id]

    fun listChildren(folderId: String?): List<MediaItem> = tree.visibleChildren[folderId].orEmpty()

    fun listVideosUnder(item: MediaItem): List<MediaItem> {
        if (!item.isFolder) {
            return listOf(item)
        }
        return tree.videosByFolder[item.id].orEmpty()
    }

    fun listAncestors(id: String): List<MediaItem> {
        return generateSequence(find(id)?.parentId?.let(::find)) { it.parentId?.let(::find) }.toList().asReversed()
    }

    fun findVideoInsideFolder(shown: MediaItem): MediaItem? = tree.videosInsideFolder[shown.id]

    fun describePositionInside(item: MediaItem, video: MediaItem): String {
        val source = tree.sourceItems.getValue(video.id)
        val inside = generateSequence(source) { it.parentId?.let(tree.sourceItems::get) }.takeWhile { it.parentId != item.parentId }.toList()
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
        if (!item.isFolder) {
            return item
        }
        return artworkByFolder[item.id]
    }

    fun hasSameItems(items: List<MediaItem>): Boolean = tree.sourceItems.values.toList() == items

    fun copyWithWatchState(id: String, watch: WatchState): Library {
        return Library(tree.replaceWatchState(id, watch), artworkByFolder, structure)
    }

    companion object {
        const val PATH_SEPARATOR = "/"
    }
}
