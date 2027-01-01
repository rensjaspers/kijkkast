package nl.rensjaspers.kijkkast.data

import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.api.client.exception.InvalidContentException
import org.jellyfin.sdk.api.client.exception.TimeoutException
import org.jellyfin.sdk.api.client.extensions.sessionApi
import org.jellyfin.sdk.api.client.extensions.userApi
import org.jellyfin.sdk.model.api.DeviceProfile
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.PlaybackInfoDto
import org.jellyfin.sdk.model.api.PlaybackOrder
import org.jellyfin.sdk.model.api.PlaybackProgressInfo
import org.jellyfin.sdk.model.api.PlaybackStartInfo
import org.jellyfin.sdk.model.api.PlaybackStopInfo
import org.jellyfin.sdk.model.api.RepeatMode

data class PlayableStream(
    val itemId: String,
    val url: String,
    val isTranscoded: Boolean,
    val isHls: Boolean,
    val mediaSourceId: String,
    val playSessionId: String?,
)

class PlaybackGateway(
    private val connection: JellyfinConnection,
    private val infoReader: PlaybackInfoReader,
    private val createDeviceProfile: () -> DeviceProfile,
) {
    private val answers = AnswerGuard()
    private val deviceProfile by lazy(createDeviceProfile)

    suspend fun openStream(itemId: String, allowDirectPlay: Boolean): PlayableStream {
        val request = withContext(Dispatchers.Default) { createRequest(allowDirectPlay) }
        val info = withTimeoutOrNull(OPENING_LIMIT_MS) { infoReader.readPlaybackInfo(itemId, request) }
            ?: throw TimeoutException("No answer for $itemId")
        val source = info.mediaSources.firstOrNull() ?: throw InvalidContentException("No media source for $itemId")
        return createStream(itemId, source, info.playSessionId, allowDirectPlay)
    }

    suspend fun checkSession() {
        answers.read { connection.api.userApi.getCurrentUser() }
    }

    suspend fun reportStart(stream: PlayableStream, positionMs: Long, isPaused: Boolean) {
        connection.api.sessionApi.reportPlaybackStart(createStartInfo(stream, positionMs, isPaused))
    }

    suspend fun reportProgress(stream: PlayableStream, positionMs: Long, isPaused: Boolean) {
        connection.api.sessionApi.reportPlaybackProgress(createProgressInfo(stream, positionMs, isPaused))
    }

    suspend fun reportStop(stream: PlayableStream, positionMs: Long) {
        connection.api.sessionApi.reportPlaybackStopped(
            PlaybackStopInfo(
                itemId = UUID.fromString(stream.itemId),
                mediaSourceId = stream.mediaSourceId,
                playSessionId = stream.playSessionId,
                positionTicks = positionMs * TICKS_PER_MS,
                failed = false,
            ),
        )
    }

    private fun createRequest(allowDirectPlay: Boolean) = PlaybackInfoDto(
        userId = connection.userId,
        deviceProfile = deviceProfile,
        maxStreamingBitrate = deviceProfile.maxStreamingBitrate,
        enableDirectPlay = allowDirectPlay,
        enableDirectStream = allowDirectPlay,
        enableTranscoding = true,
    )

    private fun createStream(itemId: String, source: PlaybackSource, playSessionId: String?, allowDirectPlay: Boolean): PlayableStream {
        if (source.supportsDirectPlay && allowDirectPlay) {
            return PlayableStream(itemId, buildDirectUrl(itemId, source.id), isTranscoded = false, isHls = false, source.id, playSessionId)
        }
        val transcodingUrl = source.transcodingUrl?.takeUnless(UNSUPPORTED_MANIFEST::containsMatchIn) ?: throw InvalidContentException("No playable stream for $itemId")
        val url = connection.api.baseUrl.orEmpty() + transcodingUrl
        return PlayableStream(itemId, url, isTranscoded = true, transcodingUrl.contains(".m3u8"), source.id, playSessionId)
    }

    private fun buildDirectUrl(itemId: String, sourceId: String): String {
        return "${connection.api.baseUrl}/Videos/$itemId/stream?static=true&mediaSourceId=$sourceId&ApiKey=${connection.api.accessToken}"
    }

    private fun createStartInfo(stream: PlayableStream, positionMs: Long, isPaused: Boolean) = PlaybackStartInfo(
        canSeek = true,
        itemId = UUID.fromString(stream.itemId),
        mediaSourceId = stream.mediaSourceId,
        playSessionId = stream.playSessionId,
        isPaused = isPaused,
        isMuted = false,
        positionTicks = positionMs * TICKS_PER_MS,
        playMethod = findPlayMethod(stream),
        repeatMode = RepeatMode.REPEAT_NONE,
        playbackOrder = PlaybackOrder.DEFAULT,
    )

    private fun createProgressInfo(stream: PlayableStream, positionMs: Long, isPaused: Boolean) = PlaybackProgressInfo(
        canSeek = true,
        itemId = UUID.fromString(stream.itemId),
        mediaSourceId = stream.mediaSourceId,
        playSessionId = stream.playSessionId,
        isPaused = isPaused,
        isMuted = false,
        positionTicks = positionMs * TICKS_PER_MS,
        playMethod = findPlayMethod(stream),
        repeatMode = RepeatMode.REPEAT_NONE,
        playbackOrder = PlaybackOrder.DEFAULT,
    )

    private fun findPlayMethod(stream: PlayableStream): PlayMethod {
        if (stream.isTranscoded) {
            return PlayMethod.TRANSCODE
        }
        return PlayMethod.DIRECT_PLAY
    }

    private companion object {
        val UNSUPPORTED_MANIFEST = Regex("\\.(mpd|isml?)\\b", RegexOption.IGNORE_CASE)
        const val OPENING_LIMIT_MS = 10_000L
        const val TICKS_PER_MS = 10_000L
    }
}
