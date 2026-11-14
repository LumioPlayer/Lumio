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

    override fun onCreate() {
        super.onCreate()
        try {
            java.net.CookieHandler.setDefault(
                java.net.CookieManager(null, java.net.CookiePolicy.ACCEPT_ALL)
            )
        } catch (_: Throwable) {}
        createPlaybackNotificationChannel()
    }

    private fun createPlaybackNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "lumio_playback_channel",
                "Lumio Playback",
                android.app.NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Media playback controls and background playback notification"
                setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(android.app.NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(org.lumio.data.thumbnail.coil.AudioCoverArtFetcher.Factory(thumbnailCache))
                add(org.lumio.data.thumbnail.coil.AudioCoverArtFetcher.StringFactory(thumbnailCache))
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
            .crossfade(false)
            .build()
    }
}
