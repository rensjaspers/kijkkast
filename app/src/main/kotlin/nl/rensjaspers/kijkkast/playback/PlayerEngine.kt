package nl.rensjaspers.kijkkast.playback

import android.content.Context
import android.os.Handler
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.LoadControl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rensjaspers.kijkkast.data.PlayableStream

data class PlayerState(
    val durationMs: Long = 0,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isBuffering: Boolean = true,
    val isPictureShown: Boolean = false,
    val aspectRatio: Float = DEFAULT_ASPECT_RATIO,
) {
    private companion object {
        const val DEFAULT_ASPECT_RATIO = 16f / 9f
    }
}

enum class PlaybackProblem { SERVER_UNREACHABLE, UNPLAYABLE }

interface PlayerEvents {
    fun handlePictureShown()
    fun handleEnded()
    fun handleSessionRejected()
    fun handleFailure(problem: PlaybackProblem)
}

@OptIn(UnstableApi::class)
class PlayerEngine(context: Context, scope: CoroutineScope, private val events: PlayerEvents) : Player.Listener {
    val player: ExoPlayer = ExoPlayer.Builder(context)
        .setAudioAttributes(AUDIO_ATTRIBUTES, true)
        .setHandleAudioBecomingNoisy(true)
        .setLoadControl(createLoadControl())
        .build()
    private val problems = ProblemClassifier()
    private val mutableState = MutableStateFlow(PlayerState())
    private val mutablePosition = MutableStateFlow(0L)
    private val positionUpdates: Job = scope.launch { trackPosition() }
    val state: StateFlow<PlayerState> = mutableState.asStateFlow()
    val position: StateFlow<Long> = mutablePosition.asStateFlow()

    init {
        player.addListener(this)
    }

    fun play(stream: PlayableStream, title: String, startMs: Long) {
        player.setMediaItem(createMediaItem(stream, title), startMs)
        player.prepare()
        publishState()
    }

    fun showLoading() {
        player.stop()
        player.clearMediaItems()
        mutablePosition.value = 0
        mutableState.value = PlayerState(isPaused = !player.playWhenReady)
    }

    fun unpause() {
        player.playWhenReady = true
    }

    fun togglePause() {
        player.playWhenReady = !player.playWhenReady
    }

    fun pause() = player.pause()

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceIn(0, (player.duration - END_MARGIN_MS).coerceAtLeast(0)))
        publishState()
    }

    fun release() {
        positionUpdates.cancel()
        player.removeListener(this)
        player.stop()
        Handler(player.applicationLooper).postDelayed(player::release, RELEASE_DELAY_MS)
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        publishState()
        if (playbackState == Player.STATE_ENDED) {
            events.handleEnded()
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        publishState()
        if (isPlaying && !player.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO)) {
            announcePicture()
        }
    }

    override fun onRenderedFirstFrame() = announcePicture()

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = publishState()

    override fun onPlayerError(error: PlaybackException) {
        if (problems.isSessionRejected(error)) {
            events.handleSessionRejected()
        } else {
            events.handleFailure(problems.classify(error))
        }
    }

    override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (videoSize.height > 0) {
            val ratio = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
            mutableState.update { it.copy(aspectRatio = ratio) }
        }
    }

    private fun announcePicture() {
        if (player.mediaItemCount == 0) {
            return
        }
        mutableState.update { it.copy(isPictureShown = true) }
        events.handlePictureShown()
    }

    private suspend fun trackPosition() {
        while (true) {
            delay(POSITION_INTERVAL_MS)
            if (player.isPlaying) {
                publishState()
            }
        }
    }

    private fun publishState() {
        mutablePosition.value = player.currentPosition
        mutableState.update {
            it.copy(
                durationMs = player.duration.coerceAtLeast(0),
                isPlaying = player.isPlaying,
                isPaused = !player.playWhenReady,
                isBuffering = player.playbackState in LOADING_STATES,
            )
        }
    }

    private fun createMediaItem(stream: PlayableStream, title: String): MediaItem {
        val builder = MediaItem.Builder()
            .setUri(stream.url)
            .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
        if (stream.isHls) {
            builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        return builder.build()
    }

    private fun createLoadControl(): LoadControl = DefaultLoadControl.Builder()
        .setTargetBufferBytes(BUFFER_BYTES)
        .setPrioritizeTimeOverSizeThresholds(false)
        .build()

    private companion object {
        const val BUFFER_BYTES = 40 * 1024 * 1024
        const val RELEASE_DELAY_MS = 100L
        const val POSITION_INTERVAL_MS = 250L
        const val END_MARGIN_MS = 500L
        val LOADING_STATES = setOf(Player.STATE_IDLE, Player.STATE_BUFFERING)
        val AUDIO_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }
}
