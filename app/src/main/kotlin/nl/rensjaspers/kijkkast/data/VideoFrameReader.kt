package nl.rensjaspers.kijkkast.data

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class VideoFrame(val videoId: String, val durationMs: Long)

class VideoFrameReader(private val directory: File, private val connection: JellyfinConnection) {
    private val decoding = Mutex()
    private val failures = mutableMapOf<String, Long>()

    suspend fun read(frame: VideoFrame): File = withContext(Dispatchers.IO) {
        val file = File(directory, "${frame.videoId}.jpg")
        decoding.withLock {
            if (!file.exists()) {
                store(extract(frame), file)
            }
        }
        file
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        decoding.withLock {
            failures.clear()
            directory.deleteRecursively()
        }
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

    private fun store(bitmap: Bitmap, file: File) {
        directory.mkdirs()
        val partial = File(directory, "partial")
        partial.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        partial.renameTo(file)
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
