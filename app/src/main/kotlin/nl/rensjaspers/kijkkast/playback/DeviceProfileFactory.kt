package nl.rensjaspers.kijkkast.playback

import android.media.MediaCodecList
import org.jellyfin.sdk.model.api.DeviceProfile
import org.jellyfin.sdk.model.api.DirectPlayProfile
import org.jellyfin.sdk.model.api.DlnaProfileType
import org.jellyfin.sdk.model.api.EncodingContext
import org.jellyfin.sdk.model.api.MediaStreamProtocol
import org.jellyfin.sdk.model.api.TranscodingProfile

class DeviceProfileFactory {
    fun create(): DeviceProfile = DeviceProfile(
        name = "Kijkkast",
        maxStreamingBitrate = MAX_BITRATE,
        maxStaticBitrate = MAX_BITRATE,
        directPlayProfiles = listOf(createDirectPlayProfile(listDecodableTypes())),
        transcodingProfiles = listOf(createTranscodingProfile()),
        containerProfiles = emptyList(),
        codecProfiles = emptyList(),
        subtitleProfiles = emptyList(),
    )

    private fun listDecodableTypes(): Set<String> {
        return MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
            .filterNot { it.isEncoder }
            .flatMap { it.supportedTypes.toList() }
            .map { it.lowercase() }
            .toSet()
    }

    private fun createDirectPlayProfile(supported: Set<String>): DirectPlayProfile = DirectPlayProfile(
        container = "mkv,webm,mp4,m4v,mov,avi,ts",
        videoCodec = joinSupported(VIDEO_TYPES, supported),
        audioCodec = joinSupported(AUDIO_TYPES, supported),
        type = DlnaProfileType.VIDEO,
    )

    private fun joinSupported(types: Map<String, String>, supported: Set<String>): String {
        return types.filterValues { it in supported }.keys.joinToString(",")
    }

    private fun createTranscodingProfile(): TranscodingProfile = TranscodingProfile(
        container = "ts",
        type = DlnaProfileType.VIDEO,
        videoCodec = "h264",
        audioCodec = "aac",
        protocol = MediaStreamProtocol.HLS,
        context = EncodingContext.STREAMING,
        maxAudioChannels = "2",
        minSegments = 1,
        breakOnNonKeyFrames = false,
        conditions = emptyList(),
    )

    private companion object {
        const val MAX_BITRATE = 120_000_000
        val VIDEO_TYPES = mapOf(
            "h264" to "video/avc",
            "hevc" to "video/hevc",
            "vp8" to "video/x-vnd.on2.vp8",
            "vp9" to "video/x-vnd.on2.vp9",
            "av1" to "video/av01",
            "mpeg4" to "video/mp4v-es",
            "mpeg2video" to "video/mpeg2",
        )
        val AUDIO_TYPES = mapOf(
            "aac" to "audio/mp4a-latm",
            "mp3" to "audio/mpeg",
            "opus" to "audio/opus",
            "vorbis" to "audio/vorbis",
            "flac" to "audio/flac",
            "ac3" to "audio/ac3",
            "eac3" to "audio/eac3",
        )
    }
}
