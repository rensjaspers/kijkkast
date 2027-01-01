package nl.rensjaspers.kijkkast.ui.browse

import nl.rensjaspers.kijkkast.domain.ItemSorter
import nl.rensjaspers.kijkkast.domain.Library
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.SortOrder

data class FolderTrail(val folderIds: List<String?> = listOf(null), val selectedIds: Map<String?, String> = emptyMap()) {
    val depth: Int get() = folderIds.size

    fun enter(folder: MediaItem): FolderTrail = select(folder.id).copy(folderIds = folderIds + folder.id)

    fun leave(): FolderTrail = copy(folderIds = folderIds.dropLast(1).ifEmpty { listOf(null) })

    fun select(itemId: String): FolderTrail = copy(selectedIds = selectedIds + (folderIds.last() to itemId))

    fun openPath(library: Library, folder: MediaItem): FolderTrail {
        val path = library.listAncestors(folder.id) + folder
        return path.fold(copy(folderIds = listOf(null))) { trail, step -> trail.enter(step) }
    }

    fun showVideo(library: Library, video: MediaItem): FolderTrail {
        if (library.listChildren(folderIds.last()).any { it.id == video.id }) {
            return select(video.id)
        }
        val folder = video.parentId?.let(library::find) ?: return copy(folderIds = listOf(null)).select(video.id)
        return openPath(library, folder).select(video.id)
    }

    fun keepExisting(library: Library): FolderTrail {
        return copy(folderIds = listOf<String?>(null) + folderIds.drop(1).takeWhile { it != null && library.find(it)?.isFolder == true })
    }

    fun buildColumns(library: Library, order: SortOrder): List<BrowseColumn> = folderIds.map { buildColumn(library, it, order) }

    fun buildColumn(library: Library, folderId: String?, order: SortOrder): BrowseColumn {
        val items = ItemSorter(library).sort(library.listChildren(folderId), order)
        val selected = items.indexOfFirst { it.id == selectedIds[folderId] }.coerceAtLeast(0)
        return BrowseColumn(folderId?.let(library::find), items, selected)
    }
}
