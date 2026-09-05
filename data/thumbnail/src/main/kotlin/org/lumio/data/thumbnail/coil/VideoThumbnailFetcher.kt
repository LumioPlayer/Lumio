package org.lumio.data.thumbnail.coil

import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import org.lumio.data.thumbnail.FrameExtractor
import org.lumio.data.thumbnail.ThumbnailCache
import javax.inject.Inject

class VideoThumbnailFetcher(
    private val data: Uri,
    private val options: Options,
    private val cache: ThumbnailCache,
    private val frameExtractor: FrameExtractor,
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val cacheKey = data.toString().hashCode().toString()

        // 1. Check memory cache
        cache.getFromMemory(cacheKey)?.let { bitmap ->
            return DrawableResult(
                drawable = BitmapDrawable(options.context.resources, bitmap),
                isSampled = false,
                dataSource = DataSource.MEMORY,
            )
        }

        // 2. Check disk cache
        cache.getFromDisk(cacheKey)?.let { bitmap ->
            cache.putInMemory(cacheKey, bitmap)
            return DrawableResult(
                drawable = BitmapDrawable(options.context.resources, bitmap),
                isSampled = false,
                dataSource = DataSource.DISK,
            )
        }

        // 3. Extract new frame
        val bitmap = frameExtractor.extractFrame(data) ?: return null
        cache.putInMemory(cacheKey, bitmap)
        cache.saveToDisk(cacheKey, bitmap)

        return DrawableResult(
            drawable = BitmapDrawable(options.context.resources, bitmap),
            isSampled = false,
            dataSource = DataSource.NETWORK,
        )
    }

    class Factory @Inject constructor(
        private val cache: ThumbnailCache,
        private val frameExtractor: FrameExtractor,
    ) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher {
            return VideoThumbnailFetcher(data, options, cache, frameExtractor)
        }
    }

    class StringFactory @Inject constructor(
        private val cache: ThumbnailCache,
        private val frameExtractor: FrameExtractor,
    ) : Fetcher.Factory<String> {
        override fun create(data: String, options: Options, imageLoader: ImageLoader): Fetcher? {
            val uri = if (data.startsWith("/")) {
                Uri.fromFile(java.io.File(data))
            } else if (data.startsWith("content://") || data.startsWith("file://")) {
                Uri.parse(data)
            } else {
                null
            } ?: return null
            return VideoThumbnailFetcher(uri, options, cache, frameExtractor)
        }
    }
}
