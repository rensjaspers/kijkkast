package nl.rensjaspers.kijkkast.data

import java.io.File
import java.io.IOException
import java.io.OutputStream

class FrameFiles(private val directory: File, private val maxBytes: Long = MAX_BYTES) {
    fun find(videoId: String): File? {
        val file = locate(videoId).takeIf { it.length() > 0 } ?: return null
        file.setLastModified(System.currentTimeMillis())
        return file
    }

    fun store(videoId: String, write: (OutputStream) -> Boolean): File {
        directory.mkdirs()
        val partial = File(directory, PARTIAL_NAME)
        val file = locate(videoId)
        if (!writeCompletely(partial, write) || !partial.renameTo(file)) {
            partial.delete()
            throw IOException("Frame could not be stored")
        }
        removeOldest(file)
        return file
    }

    fun clear() {
        directory.deleteRecursively()
    }

    private fun locate(videoId: String) = File(directory, "$videoId.jpg")

    private fun writeCompletely(partial: File, write: (OutputStream) -> Boolean): Boolean = partial.outputStream().use { output ->
        val isWritten = write(output)
        output.fd.sync()
        isWritten
    }

    private fun removeOldest(newest: File) {
        val files = directory.listFiles().orEmpty().filter { it != newest }
        var excess = files.sumOf { it.length() } + newest.length() - maxBytes
        val oldestFirst = ArrayDeque(files.sortedBy { it.lastModified() })
        while (excess > 0 && oldestFirst.isNotEmpty()) {
            val oldest = oldestFirst.removeFirst()
            excess -= oldest.length()
            oldest.delete()
        }
    }

    private companion object {
        const val PARTIAL_NAME = "partial"
        const val MAX_BYTES = 200L * 1024 * 1024
    }
}
