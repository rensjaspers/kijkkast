package nl.rensjaspers.kijkkast.domain

data class MediaItem(
    val id: String,
    val parentId: String?,
    val name: String,
    val sortName: String,
    val isFolder: Boolean,
    val imageTag: String? = null,
    val hasDownloadedImage: Boolean = false,
    val runtimeMs: Long = 0,
    val addedAt: Long = 0,
    val overview: String? = null,
    val watch: WatchState = WatchState(),
)

data class WatchState(
    val positionMs: Long = 0,
    val isPlayed: Boolean = false,
    val lastPlayedAt: Long = 0,
)
