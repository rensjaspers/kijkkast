package nl.rensjaspers.kijkkast.domain

class ProgrammeGuide(private val library: Library, private val groups: List<String>, private val episodeList: EpisodeList = EpisodeList()) {
    val programmes: List<Programme> = listProgrammes()

    fun listFor(channel: Channel): List<Programme> {
        return programmes.filter { isSelected(channel, it) }.map { limitLength(channel, it) }.filter { it.episodes.isNotEmpty() }
    }

    fun listOnAir(lineup: Lineup): List<OnAirChannel> {
        return lineup.channels.filter { it.isEnabled }
            .map { it to listFor(it) }
            .filter { (_, available) -> available.isNotEmpty() }
            .mapIndexed { index, (channel, available) -> OnAirChannel(index + 1, channel, available) }
    }

    fun includes(channel: Channel, programme: Programme): Boolean {
        return isSelected(channel, programme) && programme.episodes.any { isShortEnough(channel, programme, it) }
    }

    private fun isSelected(channel: Channel, programme: Programme): Boolean {
        return programme.path !in channel.excluded && channel.sources.any { isWithin(programme.path, it) }
    }

    private fun listProgrammes(): List<Programme> {
        return library.topLevel.flatMap { library.listChildren(it.id) }
            .flatMap(::expandGroup)
            .groupBy({ it.path }, { it.item })
            .map { (path, items) -> createProgramme(path, items) }
    }

    private fun expandGroup(item: MediaItem): List<PlacedItem> {
        val path = library.buildPath(item)
        return when {
            path !in groups -> listOf(PlacedItem(path, item))
            item.isFolder -> library.listChildren(item.id).map { PlacedItem(library.buildPath(it), it) }
            else -> listOf(unfoldOnlyVideo(path, item))
        }
    }

    private fun unfoldOnlyVideo(groupPath: String, video: MediaItem): PlacedItem {
        val inside = library.findVideoInsideFolder(video) ?: return PlacedItem(groupPath, video)
        return PlacedItem(groupPath + Library.PATH_SEPARATOR + inside.name, inside)
    }

    private fun createProgramme(path: String, items: List<MediaItem>): Programme {
        val item = items.first()
        val episodes = episodeList.removeDuplicates(item.name, listEpisodes(items))
        return Programme(path, item.name, library.findArtwork(item), episodes)
    }

    private fun listEpisodes(items: List<MediaItem>): List<MediaItem> {
        val only = items.singleOrNull() ?: return items.flatMap(::listWithPosition).sortedBy { it.first }.map { it.second }
        return library.listVideosUnder(only)
    }

    private fun listWithPosition(item: MediaItem): List<Pair<String, MediaItem>> {
        return library.listVideosUnder(item).map { library.describePositionInside(item, it) to it }
    }

    private fun limitLength(channel: Channel, programme: Programme): Programme {
        if (programme.episodes.all { isShortEnough(channel, programme, it) }) {
            return programme
        }
        return programme.copy(episodes = programme.episodes.filter { isShortEnough(channel, programme, it) })
    }

    private fun isShortEnough(channel: Channel, programme: Programme, episode: MediaItem): Boolean {
        val maxMinutes = channel.maxEpisodeMinutes ?: return true
        return episode.runtimeMs <= maxMinutes * MINUTE_MS || programme.path in channel.chosen
    }

    private fun isWithin(path: String, source: String): Boolean {
        return path == source || path.startsWith(source + Library.PATH_SEPARATOR)
    }

    private data class PlacedItem(val path: String, val item: MediaItem)

    private companion object {
        const val MINUTE_MS = 60_000L
    }
}
