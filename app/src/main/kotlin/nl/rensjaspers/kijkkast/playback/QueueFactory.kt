package nl.rensjaspers.kijkkast.playback

import nl.rensjaspers.kijkkast.data.LibraryRepository
import nl.rensjaspers.kijkkast.domain.ItemSorter
import nl.rensjaspers.kijkkast.domain.MediaItem
import nl.rensjaspers.kijkkast.domain.PlaybackQueue
import nl.rensjaspers.kijkkast.domain.SortOrder
import kotlin.random.Random

class QueueFactory(private val repository: LibraryRepository, private val random: Random) {
    fun createAround(video: MediaItem, order: SortOrder): PlaybackQueue? {
        val library = repository.library.value ?: return null
        return PlaybackQueue.create(ItemSorter(library).listVideosAround(video, order), video.id)
    }

    fun createFromFolder(folder: MediaItem, order: SortOrder): PlaybackQueue? {
        val videos = listVideos(folder, order)
        return videos.firstOrNull()?.let { PlaybackQueue.create(videos, it.id) }
    }

    fun createShuffled(folder: MediaItem, order: SortOrder): PlaybackQueue? = PlaybackQueue.createShuffled(listVideos(folder, order), random)

    private fun listVideos(folder: MediaItem, order: SortOrder): List<MediaItem> {
        val library = repository.library.value ?: return emptyList()
        return ItemSorter(library).listVideosUnder(folder, order)
    }
}
