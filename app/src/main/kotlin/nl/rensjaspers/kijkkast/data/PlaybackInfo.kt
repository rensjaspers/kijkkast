package nl.rensjaspers.kijkkast.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlaybackInfo(
    @SerialName("PlaySessionId") val playSessionId: String? = null,
    @SerialName("MediaSources") val mediaSources: List<PlaybackSource> = emptyList(),
)

@Serializable
data class PlaybackSource(
    @SerialName("Id") val id: String = "",
    @SerialName("SupportsDirectPlay") val supportsDirectPlay: Boolean = false,
    @SerialName("TranscodingUrl") val transcodingUrl: String? = null,
)
