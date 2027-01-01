package nl.rensjaspers.kijkkast.data

import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.WatchState
import org.jellyfin.sdk.api.client.extensions.libraryApi
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.ImageType
import org.jellyfin.sdk.model.api.ItemFields
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.request.GetItemsRequest
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID

class LibraryGateway(private val connection: JellyfinConnection) {
    private val downloads = DownloadedImageDetector()
    private val answers = AnswerGuard()

    suspend fun loadItems(): List<MediaItem> = answers.read { ItemPager(PAGE_SIZE, ::loadPage).loadAll() }

    suspend fun loadWatchState(itemId: String): WatchState = answers.read {
        val page by connection.api.libraryApi.getItems(GetItemsRequest(userId = connection.userId, ids = listOf(UUID.fromString(itemId))))
        mapWatchState(page.items.firstOrNull()?.userData)
    }

    fun findImage(item: MediaItem, widthPx: Int): Any? = when {
        item.imageTag != null -> buildImageUrl(item, item.imageTag, widthPx)
        item.isFolder -> null
        else -> VideoFrame(item.id, item.runtimeMs)
    }

    fun findStoredImage(item: MediaItem, widthPx: Int): Any? = when (val image = findImage(item, widthPx)) {
        is VideoFrame -> image.copy(isCachedOnly = true)
        else -> image
    }

    private fun buildImageUrl(item: MediaItem, tag: String, widthPx: Int): String? {
        val serverUrl = connection.session.value?.serverUrl ?: return null
        return "$serverUrl/Items/${item.id}/Images/Primary?fillWidth=$widthPx&quality=85&tag=$tag"
    }

    private suspend fun loadPage(startIndex: Int): List<MediaItem> {
        val page by connection.api.libraryApi.getItems(createRequest(startIndex))
        return page.items.map(::mapItem)
    }

    private fun createRequest(startIndex: Int): GetItemsRequest = GetItemsRequest(
        userId = connection.userId,
        recursive = true,
        startIndex = startIndex,
        limit = PAGE_SIZE,
        includeItemTypes = INCLUDED_TYPES,
        fields = LOADED_FIELDS,
        enableImageTypes = listOf(ImageType.PRIMARY),
        enableTotalRecordCount = false,
    )

    private fun mapItem(dto: BaseItemDto): MediaItem {
        val item = createItem(dto)
        if (item.imageTag != null && downloads.isDownloaded(dto.type, dto.providerIds.orEmpty().keys, dto.primaryImageAspectRatio)) {
            return item.copy(imageTag = null, hasDownloadedImage = true)
        }
        return item
    }

    private fun createItem(dto: BaseItemDto): MediaItem = MediaItem(
        id = dto.id.toString(),
        parentId = dto.parentId?.toString(),
        name = dto.name.orEmpty(),
        sortName = dto.sortName ?: dto.name.orEmpty().lowercase(),
        isFolder = dto.isFolder == true,
        imageTag = dto.imageTags?.get(ImageType.PRIMARY),
        runtimeMs = (dto.runTimeTicks ?: 0) / TICKS_PER_MS,
        addedAt = convertToMillis(dto.dateCreated),
        overview = dto.overview,
        watch = mapWatchState(dto.userData),
    )

    private fun mapWatchState(data: UserItemDataDto?): WatchState {
        if (data == null) {
            return WatchState()
        }
        return WatchState(data.playbackPositionTicks / TICKS_PER_MS, data.played, convertToMillis(data.lastPlayedDate))
    }

    private fun convertToMillis(date: LocalDateTime?): Long = date?.toInstant(ZoneOffset.UTC)?.toEpochMilli() ?: 0

    private companion object {
        const val PAGE_SIZE = 1000
        const val TICKS_PER_MS = 10_000L
        val LOADED_FIELDS = listOf(
            ItemFields.PARENT_ID,
            ItemFields.SORT_NAME,
            ItemFields.DATE_CREATED,
            ItemFields.OVERVIEW,
            ItemFields.PROVIDER_IDS,
            ItemFields.PRIMARY_IMAGE_ASPECT_RATIO,
        )
        val INCLUDED_TYPES = listOf(
            BaseItemKind.FOLDER,
            BaseItemKind.SERIES,
            BaseItemKind.SEASON,
            BaseItemKind.EPISODE,
            BaseItemKind.MOVIE,
            BaseItemKind.VIDEO,
            BaseItemKind.MUSIC_VIDEO,
        )
    }
}
