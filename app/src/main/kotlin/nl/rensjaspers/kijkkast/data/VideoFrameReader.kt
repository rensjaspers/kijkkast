package nl.rensjaspers.kijkkast.data

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class VideoFrame(val videoId: String, val durationMs: Long, val isCachedOnly: Boolean = false)

class VideoFrameReader(private val files: FrameFiles, private val connection: JellyfinConnection) {
    private val decoding = Mutex()

    @Volatile
    private var startedClearings = 0

    @Volatile
    private var finishedClearings = 0
    private val failures = mutableMapOf<String, Long>()

    suspend fun read(frame: VideoFrame): File = withContext(Dispatchers.IO) {
        findStored(frame) ?: readFromVideo(frame)
    }

    private suspend fun readFromVideo(frame: VideoFrame): File {
        if (frame.isCachedOnly) {
            throw IOException("No frame stored yet")
        }
        val session = startedClearings
        return decoding.withLock {
            currentCoroutineContext().ensureActive()
            refuseEndedSession(session)
            files.find(frame.videoId) ?: store(frame.videoId, extract(frame))
        }
    }

    private fun refuseEndedSession(session: Int) {
        if (session != startedClearings) {
            throw IOException("The session of this frame has ended")
        }
    }

    suspend fun clear() {
        startedClearings++
        withContext(Dispatchers.IO) { decoding.withLock { removeAll() } }
    }

    private fun removeAll() {
        failures.clear()
        files.clear()
        finishedClearings = startedClearings
    }

    private fun findStored(frame: VideoFrame): File? {
        if (startedClearings != finishedClearings) {
            return null
        }
        return files.find(frame.videoId)
    }

    private fun extract(frame: VideoFrame): Bitmap {
        if (hasFailedRecently(frame)) {
            throw IOException("No frame available")
        }
        return tryExtract(frame) ?: run {
            failures[frame.videoId] = SystemClock.elapsedRealtime()
            throw IOException("No frame available")
        }
    }

    private fun hasFailedRecently(frame: VideoFrame): Boolean {
        val failedAt = failures[frame.videoId] ?: return false
        return SystemClock.elapsedRealtime() - failedAt < RETRY_AFTER_MS
    }

    private fun tryExtract(frame: VideoFrame): Bitmap? {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(buildUrl(frame), mapOf("Authorization" to "MediaBrowser Token=\"${connection.api.accessToken}\""))
            return retriever.getScaledFrameAtTime(findTimeUs(frame), MediaMetadataRetriever.OPTION_CLOSEST_SYNC, WIDTH_PX, HEIGHT_PX)
        } catch (_: RuntimeException) {
            return null
        } finally {
            retriever.release()
        }
    }

    private fun store(videoId: String, bitmap: Bitmap): File {
        try {
            return files.store(videoId) { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        } finally {
            bitmap.recycle()
        }
    }

    private fun buildUrl(frame: VideoFrame): String = "${connection.api.baseUrl}/Videos/${frame.videoId}/stream?static=true"

    private fun findTimeUs(frame: VideoFrame): Long = frame.durationMs / FRAME_POSITION * US_PER_MS

    private companion object {
        const val WIDTH_PX = 960
        const val HEIGHT_PX = 540
        const val QUALITY = 85
        const val FRAME_POSITION = 10
        const val RETRY_AFTER_MS = 60_000L
        const val US_PER_MS = 1_000L
    }
}
