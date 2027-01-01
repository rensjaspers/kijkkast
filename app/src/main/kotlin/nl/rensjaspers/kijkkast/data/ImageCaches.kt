package nl.rensjaspers.kijkkast.data

import android.content.Context
import android.util.Log
import coil3.ImageLoader
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class ImageCaches(private val context: Context, private val videoFrames: VideoFrameReader) {
    @Volatile
    var sessionNumber = 0
        private set

    suspend fun clear() {
        sessionNumber++
        videoFrames.clear()
        val images = SingletonImageLoader.get(context)
        images.memoryCache?.clear()
        withContext(Dispatchers.IO) { clearDisk(images) }
    }

    private fun clearDisk(images: ImageLoader) {
        try {
            images.diskCache?.clear()
        } catch (error: IOException) {
            Log.w("Kijkkast", "Images could not be removed: ${error.javaClass.simpleName}")
        }
    }
}
