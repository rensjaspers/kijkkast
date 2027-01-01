package nl.rensjaspers.kijkkast.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class FrameFilesTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val files by lazy { FrameFiles(folder.root, maxBytes = 250) }

    @Test
    fun `the frames used longest ago make room`() {
        store("old", usedAt = 1_000)
        store("used", usedAt = 2_000)
        files.find("old")
        store("new", usedAt = 3_000_000)
        assertNotNull(files.find("old"))
        assertNull(files.find("used"))
        assertNotNull(files.find("new"))
    }

    @Test
    fun `a frame that could not be written leaves nothing behind`() {
        assertThrows(IOException::class.java) { files.store("broken") { false } }
        assertThrows(IOException::class.java) { files.store("full") { throw IOException("No space left") } }
        assertNull(files.find("broken"))
        assertEquals(0, folder.root.listFiles()?.size)
    }

    @Test
    fun `an empty file is read again`() {
        File(folder.root, "empty.jpg").createNewFile()
        assertNull(files.find("empty"))
    }

    @Test
    fun `storing a frame again does not count it twice`() {
        store("first", usedAt = 1_000)
        repeat(3) { store("again", usedAt = 2_000) }
        assertNotNull(files.find("first"))
    }

    private fun store(id: String, usedAt: Long) {
        files.store(id) {
            it.write(ByteArray(100))
            true
        }.setLastModified(usedAt)
    }
}
