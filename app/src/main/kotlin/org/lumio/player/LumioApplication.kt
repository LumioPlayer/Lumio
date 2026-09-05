package org.lumio.player

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp
import org.lumio.data.thumbnail.FrameExtractor
import org.lumio.data.thumbnail.ThumbnailCache
import org.lumio.data.thumbnail.coil.VideoThumbnailFetcher
import javax.inject.Inject

@HiltAndroidApp
class LumioApplication : Application(), ImageLoaderFactory {

    @Inject
    lateinit var thumbnailCache: ThumbnailCache

    @Inject
    lateinit var frameExtractor: FrameExtractor

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoThumbnailFetcher.Factory(thumbnailCache, frameExtractor))
                add(VideoThumbnailFetcher.StringFactory(thumbnailCache, frameExtractor))
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("lumio_image_cache"))
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
