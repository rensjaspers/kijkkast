package nl.rensjaspers.kijkkast.data

import org.jellyfin.sdk.model.api.BaseItemKind
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadedImageDetectorTest {
    private val detector = DownloadedImageDetector()

    @Test
    fun `posters and series images of an online match are downloaded`() {
        assertTrue(detector.isDownloaded(BaseItemKind.MOVIE, setOf("Tmdb"), 0.67))
        assertTrue(detector.isDownloaded(BaseItemKind.EPISODE, setOf("Tvdb"), 1.78))
    }

    @Test
    fun `own images and frames of the video itself are kept`() {
        assertFalse(detector.isDownloaded(BaseItemKind.MOVIE, setOf("Youtube"), 0.56))
        assertFalse(detector.isDownloaded(BaseItemKind.MOVIE, emptySet(), 0.67))
        assertFalse(detector.isDownloaded(BaseItemKind.VIDEO, setOf("Imdb"), 1.78))
    }
}
