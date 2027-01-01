package nl.rensjaspers.kijkkast.data

import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.Options
import okio.FileSystem
import okio.Path.Companion.toOkioPath

class VideoFrameFetcher(private val frame: VideoFrame, private val reader: VideoFrameReader) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val source = ImageSource(reader.read(frame).toOkioPath(), FileSystem.SYSTEM)
        return SourceFetchResult(source, mimeType = "image/jpeg", DataSource.DISK)
    }

    class Factory(private val reader: VideoFrameReader) : Fetcher.Factory<VideoFrame> {
        override fun create(data: VideoFrame, options: Options, imageLoader: ImageLoader): Fetcher = VideoFrameFetcher(data, reader)
    }
}

class VideoFrameKeyer(private val caches: ImageCaches) : Keyer<VideoFrame> {
    override fun key(data: VideoFrame, options: Options): String = "frame-${caches.sessionNumber}-${data.videoId}"
}
