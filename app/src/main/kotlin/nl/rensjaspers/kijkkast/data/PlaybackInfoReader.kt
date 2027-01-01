package nl.rensjaspers.kijkkast.data

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.jellyfin.sdk.api.client.HttpMethod
import org.jellyfin.sdk.api.client.exception.InvalidContentException
import org.jellyfin.sdk.model.api.PlaybackInfoDto

class PlaybackInfoReader(private val connection: JellyfinConnection) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun readPlaybackInfo(itemId: String, request: PlaybackInfoDto): PlaybackInfo {
        val response = connection.api.request(
            method = HttpMethod.POST,
            pathTemplate = "/Items/{itemId}/PlaybackInfo",
            pathParameters = mapOf("itemId" to itemId),
            requestBody = request,
        )
        return decode(response.body.decodeToString())
    }

    private fun decode(body: String): PlaybackInfo {
        try {
            return json.decodeFromString(body)
        } catch (error: SerializationException) {
            throw InvalidContentException("Unreadable playback info", error)
        }
    }
}
