package nl.rensjaspers.kijkkast.domain

import kotlinx.serialization.Serializable

@Serializable
data class Lineup(
    val groups: List<String>,
    val channels: List<Channel>,
) {
    fun repair(): Lineup = copy(channels = channels.filter { it.id.isNotBlank() }.distinctBy { it.id })
}

@Serializable
data class Channel(
    val id: String,
    val name: String,
    val sources: List<String>,
    val excluded: List<String> = emptyList(),
    val chosen: List<String> = emptyList(),
    val maxEpisodeMinutes: Int? = null,
    val isEnabled: Boolean = true,
)

data class OnAirChannel(val number: Int, val channel: Channel, val programmes: List<Programme>) {
    val artwork: MediaItem? get() = programmes.firstNotNullOfOrNull { it.artwork }
}

data class Programme(
    val path: String,
    val name: String,
    val artwork: MediaItem?,
    val episodes: List<MediaItem>,
    val allEpisodes: List<MediaItem> = episodes,
)
