package org.lumio.data.thumbnail.coil

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import org.lumio.core.common.PlaybackActivityGate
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
        // One extraction per media item, cached under its base key and shared by every surface.
        // The displayed size is handled by the image pipeline (downscale/crop), not by extracting
        // a different bitmap per grid size — that was the source of duplicate decodes and a
        // cache-invalidating key change.
        val cacheKey = ThumbnailCache.buildCacheKey(data)

        // Fast paths: an already-resolved bitmap returns without touching the extraction pipeline.
        cache.getFromMemory(cacheKey)?.let { return drawable(it, DataSource.MEMORY) }
        cache.getFromDisk(cacheKey)?.let {
            cache.putInMemory(cacheKey, it)
            return drawable(it, DataSource.DISK)
        }

        // Stop early for items that recently failed to extract, so a scrolling grid does not keep
        // re-attempting a decode it cannot produce.
        if (cache.isKnownFailure(cacheKey)) return null

        val bitmap = cache.extractSingleFlight(cacheKey) {
            cache.getFromMemory(cacheKey)
                ?: cache.getFromDisk(cacheKey)?.also { cache.putInMemory(cacheKey, it) }
                ?: extractAndCache(cacheKey)
        }.await() ?: return null

        return drawable(bitmap, DataSource.DISK)
    }

    private suspend fun extractAndCache(cacheKey: String): Bitmap? {
        if (PlaybackActivityGate.isVideoPlaybackActive) {
            return null
        }
        // Ask for roughly twice the largest slot this bitmap will ever be drawn into, so the grid
        // stays sharp on tall phones without paying for a 4K decode. Coil's options carry the
        // measured target size once the first card is laid out; before that we use the default.
        val requestedPx = (options.size.width as? coil.size.Dimension.Pixels)?.px
        val targetWidth = requestedPx?.takeIf { it > 0 }?.let { (it * 2).coerceAtMost(480) } ?: 320
        val targetHeight = (targetWidth * 9 / 16).coerceAtLeast(1)

        val bitmap = frameExtractor.extractFrame(data, targetWidth, targetHeight) { frame ->
            cache.putInMemory(cacheKey, frame)
            cache.saveToDisk(cacheKey, frame)
        }
        if (bitmap == null) {
            if (!PlaybackActivityGate.isVideoPlaybackActive) {
                cache.markFailure(cacheKey)
            }
            return null
        }
        cache.putInMemory(cacheKey, bitmap)
        cache.saveToDisk(cacheKey, bitmap)
        return bitmap
    }

    private fun drawable(bitmap: Bitmap, source: DataSource): DrawableResult =
        DrawableResult(
            drawable = BitmapDrawable(options.context.resources, bitmap),
            isSampled = false,
            dataSource = source,
        )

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

            // Explicit images are handled by Coil's default pipeline. Claiming them here would
            // push every image through the video frame extractor's bounded semaphore, delaying
            // real video thumbnails behind images that never needed extraction. When the MIME
            // type is unknown we still claim the URI (it is most likely a video), preserving the
            // previous behaviour for content:// sources with no resolvable type.
            if (isExplicitImage(uri, options)) return null

            return VideoThumbnailFetcher(uri, options, cache, frameExtractor)
        }

        private fun isExplicitImage(uri: Uri, options: Options): Boolean {
            val mime = runCatching { options.context.contentResolver.getType(uri) }.getOrNull()
            if (mime != null) return mime.startsWith("image/")
            return uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase() in IMAGE_EXTENSIONS
        }

        private companion object {
            val IMAGE_EXTENSIONS = setOf(
                "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif", "svg",
            )
        }
    }
}
