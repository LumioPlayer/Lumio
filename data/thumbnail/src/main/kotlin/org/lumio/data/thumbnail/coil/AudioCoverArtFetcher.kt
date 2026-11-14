package org.lumio.data.thumbnail.coil

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import org.lumio.data.thumbnail.ThumbnailCache
import javax.inject.Inject

class AudioCoverArtFetcher(
    private val data: Uri,
    private val options: Options,
    private val cache: ThumbnailCache,
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val baseKey = ThumbnailCache.buildCacheKey(data)
        val cacheKey = "audio_$baseKey"

        cache.getFromMemory(cacheKey)?.let { return drawable(it, DataSource.MEMORY) }
        cache.getFromDisk(cacheKey)?.let {
            cache.putInMemory(cacheKey, it)
            return drawable(it, DataSource.DISK)
        }

        if (cache.isKnownFailure(cacheKey)) return null

        val bitmap = cache.extractSingleFlight(cacheKey) {
            cache.getFromMemory(cacheKey)
                ?: cache.getFromDisk(cacheKey)?.also { cache.putInMemory(cacheKey, it) }
                ?: extractCoverArt(cacheKey)
        }.await() ?: return null

        return drawable(bitmap, DataSource.DISK)
    }

    private suspend fun extractCoverArt(cacheKey: String): Bitmap? {
        val bitmap = loadAudioCoverArt(data, options.context)
        if (bitmap == null) {
            cache.markFailure(cacheKey)
            return null
        }
        val rgb565Bitmap = toRgb565(bitmap)
        cache.putInMemory(cacheKey, rgb565Bitmap)
        cache.saveToDisk(cacheKey, rgb565Bitmap)
        return rgb565Bitmap
    }

    private fun loadAudioCoverArt(uri: Uri, context: Context): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val bitmap = context.contentResolver.loadThumbnail(uri, Size(180, 180), null)
                if (bitmap != null) return bitmap
            } catch (_: Throwable) {}
        }

        try {
            val albumId = getAlbumId(uri, context)
            if (albumId != null && albumId > 0) {
                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId,
                )
                context.contentResolver.openInputStream(albumArtUri)?.use { inputStream ->
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    val bitmap = BitmapFactory.decodeStream(inputStream, null, opts)
                    if (bitmap != null) return bitmap
                }
            }
        } catch (_: Throwable) {}

        try {
            val mmr = MediaMetadataRetriever()
            try {
                if (uri.scheme == "content" || uri.scheme == "file") {
                    mmr.setDataSource(context, uri)
                } else {
                    mmr.setDataSource(uri.toString(), emptyMap())
                }
                val artBytes = mmr.embeddedPicture
                if (artBytes != null) {
                    val opts = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    val bitmap = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size, opts)
                    if (bitmap != null) return bitmap
                }
            } finally {
                mmr.release()
            }
        } catch (_: Throwable) {}

        return null
    }

    private fun getAlbumId(uri: Uri, context: Context): Long? {
        if (uri.scheme != "content") return null
        return try {
            val projection = arrayOf(android.provider.MediaStore.Audio.Media.ALBUM_ID)
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val colIdx = cursor.getColumnIndex(android.provider.MediaStore.Audio.Media.ALBUM_ID)
                    if (colIdx != -1) cursor.getLong(colIdx) else null
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun toRgb565(bitmap: Bitmap): Bitmap {
        if (bitmap.config == Bitmap.Config.RGB_565) return bitmap
        val converted = runCatching {
            bitmap.copy(Bitmap.Config.RGB_565, false)
        }.getOrNull()
        return converted ?: bitmap
    }

    private fun drawable(bitmap: Bitmap, source: DataSource): DrawableResult =
        DrawableResult(
            drawable = BitmapDrawable(options.context.resources, bitmap),
            isSampled = false,
            dataSource = source,
        )

    class Factory @Inject constructor(
        private val cache: ThumbnailCache,
    ) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (!isAudioUri(data, options)) return null
            return AudioCoverArtFetcher(data, options, cache)
        }
    }

    class StringFactory @Inject constructor(
        private val cache: ThumbnailCache,
    ) : Fetcher.Factory<String> {
        override fun create(data: String, options: Options, imageLoader: ImageLoader): Fetcher? {
            val uri = if (data.startsWith("/")) {
                Uri.fromFile(java.io.File(data))
            } else if (data.startsWith("content://") || data.startsWith("file://")) {
                Uri.parse(data)
            } else {
                null
            } ?: return null

            if (!isAudioUri(uri, options)) return null
            return AudioCoverArtFetcher(uri, options, cache)
        }
    }

    companion object {
        private val AUDIO_EXTENSIONS = setOf(
            "mp3", "flac", "m4a", "aac", "ogg", "opus", "wav",
        )

        fun isAudioUri(uri: Uri, options: Options): Boolean {
            val uriStr = uri.toString()
            if (uriStr.contains("/audio/")) return true
            val ext = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase()
            if (ext in AUDIO_EXTENSIONS) return true
            val mime = runCatching { options.context.contentResolver.getType(uri) }.getOrNull()
            if (mime != null && mime.startsWith("audio/")) return true
            return false
        }
    }
}
