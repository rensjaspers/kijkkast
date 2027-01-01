package nl.rensjaspers.kijkkast.playback

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.LoadControl

@OptIn(UnstableApi::class)
class PlayerPool(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val releaseLeaving = Runnable { releaseLeavingPlayer() }
    private var leaving: ExoPlayer? = null

    fun create(): ExoPlayer {
        releaseLeavingPlayer()
        return ExoPlayer.Builder(context)
            .setAudioAttributes(AUDIO_ATTRIBUTES, true)
            .setHandleAudioBecomingNoisy(true)
            .setLoadControl(createLoadControl())
            .build()
    }

    fun releaseAfterScreen(player: ExoPlayer) {
        releaseLeavingPlayer()
        player.stop()
        leaving = player
        handler.postDelayed(releaseLeaving, SCREEN_CHANGE_MS)
    }

    private fun releaseLeavingPlayer() {
        handler.removeCallbacks(releaseLeaving)
        leaving?.release()
        leaving = null
    }

    private fun createLoadControl(): LoadControl = DefaultLoadControl.Builder()
        .setTargetBufferBytes(BUFFER_BYTES)
        .setPrioritizeTimeOverSizeThresholds(false)
        .build()

    private companion object {
        const val SCREEN_CHANGE_MS = 100L
        const val BUFFER_BYTES = 40 * 1024 * 1024
        val AUDIO_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }
}
