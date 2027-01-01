package nl.rensjaspers.kijkkast

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import nl.rensjaspers.kijkkast.data.VideoFrameFetcher
import nl.rensjaspers.kijkkast.data.VideoFrameKeyer

class KijkkastApplication : Application(), SingletonImageLoader.Factory {
    val container by lazy { AppContainer(this) }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context).components {
            add(VideoFrameKeyer(container.imageCaches))
            add(VideoFrameFetcher.Factory(container.videoFrames))
        }.build()
    }
}
