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
import java.util.UUID

data class VideoFrame(val videoId: String, val durationMs: Long, val isCachedOnly: Boolean = false)

class VideoFrameReader(private val files: FrameFiles, private val connection: JellyfinConnection) {
    private val decoding = Mutex()
    private val failures = mutableMapOf<String, Long>()

    suspend fun read(frame: VideoFrame): File = withContext(Dispatchers.IO) {
        val session = connection.session.value ?: throw IOException("No active session")
        val name = buildName(session, frame)
        files.find(name) ?: readFromVideo(session, frame, name)
    }

    private suspend fun readFromVideo(session: Session, frame: VideoFrame, name: String): File {
        if (frame.isCachedOnly) {
            throw IOException("No frame stored yet")
        }
        return decoding.withLock {
            currentCoroutineContext().ensureActive()
            checkStillLoggedIn(session)
            files.find(name) ?: store(name, extract(session, frame, name))
        }
    }

    private fun checkStillLoggedIn(session: Session) {
        if (connection.session.value != session) {
            throw IOException("Session has ended")
        }
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        decoding.withLock {
            failures.clear()
            files.clear()
        }
    }

    private fun buildName(session: Session, frame: VideoFrame): String {
        return UUID.nameUUIDFromBytes("${session.serverUrl}|${session.userId}|${frame.videoId}".toByteArray()).toString()
    }

    private fun extract(session: Session, frame: VideoFrame, name: String): Bitmap {
        if (hasFailedRecently(name)) {
            throw IOException("No frame available")
        }
        return tryExtract(session, frame) ?: run {
            failures[name] = SystemClock.elapsedRealtime()
            throw IOException("No frame available")
        }
    }

    private fun hasFailedRecently(name: String): Boolean {
        val failedAt = failures[name] ?: return false
        return SystemClock.elapsedRealtime() - failedAt < RETRY_AFTER_MS
    }

    private fun tryExtract(session: Session, frame: VideoFrame): Bitmap? {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(buildUrl(session, frame), mapOf("Authorization" to "MediaBrowser Token=\"${session.accessToken}\""))
            return retriever.getScaledFrameAtTime(findTimeUs(frame), MediaMetadataRetriever.OPTION_CLOSEST_SYNC, WIDTH_PX, HEIGHT_PX)
        } catch (_: RuntimeException) {
            return null
        } finally {
            retriever.release()
        }
    }

    private fun store(name: String, bitmap: Bitmap): File {
        try {
            return files.store(name) { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        } finally {
            bitmap.recycle()
        }
    }

    private fun buildUrl(session: Session, frame: VideoFrame): String = "${session.serverUrl}/Videos/${frame.videoId}/stream?static=true"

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
