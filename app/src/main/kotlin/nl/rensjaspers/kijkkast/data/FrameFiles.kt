package nl.rensjaspers.kijkkast.data

import java.io.File
import java.io.IOException
import java.io.OutputStream

class FrameFiles(private val directory: File, private val maxBytes: Long = MAX_BYTES) {
    private var usedBytes: Long? = null

    fun find(videoId: String): File? {
        val file = locate(videoId).takeIf { it.length() > 0 } ?: return null
        file.setLastModified(System.currentTimeMillis())
        return file
    }

    fun store(videoId: String, write: (OutputStream) -> Boolean): File {
        directory.mkdirs()
        val file = locate(videoId)
        val usedBefore = usedBytes ?: measureFiles()
        writeThroughPartial(file, write)
        val used = usedBefore + file.length()
        usedBytes = used
        if (used > maxBytes) {
            removeOldest()
        }
        return file
    }

    fun clear() {
        directory.deleteRecursively()
        usedBytes = null
    }

    private fun locate(videoId: String) = File(directory, "$videoId.jpg")

    private fun writeThroughPartial(file: File, write: (OutputStream) -> Boolean) {
        val partial = File(directory, PARTIAL_NAME)
        try {
            if (!writeCompletely(partial, write) || !partial.renameTo(file)) {
                throw IOException("Frame could not be stored")
            }
        } finally {
            partial.delete()
        }
    }

    private fun writeCompletely(partial: File, write: (OutputStream) -> Boolean): Boolean = partial.outputStream().use { output ->
        val isWritten = write(output)
        output.fd.sync()
        isWritten
    }

    private fun measureFiles(): Long = directory.listFiles().orEmpty().sumOf { it.length() }

    private fun removeOldest() {
        val newestFirst = directory.listFiles().orEmpty().map { Stored(it, it.length(), it.lastModified()) }.sortedByDescending { it.usedAt }
        var kept = 0L
        newestFirst.forEach {
            if (kept + it.bytes <= maxBytes * KEPT_PERCENTAGE / 100) {
                kept += it.bytes
            } else {
                it.file.delete()
            }
        }
        usedBytes = kept
    }

    private data class Stored(val file: File, val bytes: Long, val usedAt: Long)

    private companion object {
        const val PARTIAL_NAME = "partial"
        const val MAX_BYTES = 200L * 1024 * 1024
        const val KEPT_PERCENTAGE = 90
    }
}
