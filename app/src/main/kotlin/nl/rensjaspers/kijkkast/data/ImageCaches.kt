package nl.rensjaspers.kijkkast.data

import android.content.Context
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImageCaches(private val context: Context, private val videoFrames: VideoFrameReader) {
    @Volatile
    var sessionNumber = 0
        private set

    suspend fun clear() {
        sessionNumber++
        videoFrames.clear()
        val images = SingletonImageLoader.get(context)
        images.memoryCache?.clear()
        withContext(Dispatchers.IO) { images.diskCache?.clear() }
    }
}
