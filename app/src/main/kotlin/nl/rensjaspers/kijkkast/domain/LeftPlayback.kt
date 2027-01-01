package nl.rensjaspers.kijkkast.domain

import kotlinx.serialization.Serializable

@Serializable
sealed interface LeftPlayback {
    val leftAt: Long

    fun isRecent(now: Long): Boolean = now - leftAt in 0..MAX_AGE_MS

    @Serializable
    data class Video(override val leftAt: Long, val queue: QueueSnapshot, val positionMs: Long, val isFromFolders: Boolean) : LeftPlayback

    @Serializable
    data class Tv(override val leftAt: Long, val channelId: String?) : LeftPlayback

    companion object {
        const val MAX_AGE_MS = 4 * 60 * 60 * 1000L
    }
}
