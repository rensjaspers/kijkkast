package nl.rensjaspers.kijkkast.domain

class FolderArtworkFinder(private val tree: LibraryTree) {
    private val foldersWithDownloads = findFoldersWithDownloads()

    fun findAll(): Map<String, MediaItem?> {
        return tree.visibleItems.values.filter { it.isFolder }.associate { it.id to choose(it) }
    }

    private fun choose(folder: MediaItem): MediaItem? {
        if (folder.imageTag != null && folder.id !in foldersWithDownloads) {
            return folder
        }
        val candidates = tree.videosByFolder[folder.id].orEmpty()
        return candidates.firstOrNull { it.imageTag != null } ?: candidates.firstOrNull()
    }

    private fun findFoldersWithDownloads(): Set<String> {
        val found = mutableSetOf<String>()
        tree.sourceItems.values.filter { it.hasDownloadedImage }.forEach { item ->
            var folderId = item.parentId
            while (folderId != null && found.add(folderId)) {
                folderId = tree.sourceItems[folderId]?.parentId
            }
        }
        return found
    }
}
