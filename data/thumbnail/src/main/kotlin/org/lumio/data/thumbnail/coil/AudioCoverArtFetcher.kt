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
import coil.size.Dimension
import org.lumio.data.thumbnail.ThumbnailCache
import javax.inject.Inject

/**
 * Embedded cover art for audio files.
 *
 * The artwork is cached as the *original encoded bytes* and decoded once per requested size,
 * so a 56dp queue row and a full-bleed player surface each get a bitmap matched to their slot
 * instead of both sharing one tiny pre-rendered image.
 */
class AudioCoverArtFetcher(
    private val data: Uri,
    private val options: Options,
    private val cache: ThumbnailCache,
) : Fetcher {

    private val targetPx: Int = (options.size.width as? Dimension.Pixels)?.px
        ?.takeIf { it > 0 }
        ?.coerceAtMost(MAX_DECODE_PX)
        ?: DEFAULT_DECODE_PX

    // Size-scoped so a list-sized decode never satisfies the player's full-size request.
    private val cacheKey = "audio_${ThumbnailCache.buildCacheKey(data)}_$targetPx"

    override suspend fun fetch(): FetchResult? {
        cache.getFromMemory(cacheKey)?.let { return drawable(it, DataSource.MEMORY) }
        if (cache.isKnownFailure(cacheKey)) return null

        cache.extractSingleFlight(cacheKey) {
            cache.getFromMemory(cacheKey) ?: decodeAndCache()
        }.await()?.let { return drawable(it, DataSource.DISK) }

        // The embedded cover art was scaled for a smaller slot than this one, so no amount of
        // re-decoding can sharpen it. Ask the media provider for a bigger rendering instead.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            loadThumbnail(targetPx)?.let { return drawable(it, DataSource.DISK) }
        }
        return null
    }

    private suspend fun decodeAndCache(): Bitmap? {
        val bytes = cache.getRawFromDisk(cacheKey) ?: loadCoverBytes()
        if (bytes == null) {
            cache.markFailure(cacheKey)
            return null
        }
        // Persist the source bytes once; every size decodes from them independently.
        cache.saveRawToDisk(rawKey(), bytes)

        val bitmap = decodeBounded(bytes, targetPx)
        if (bitmap == null) {
            cache.markFailure(cacheKey)
            return null
        }
        cache.putInMemory(cacheKey, bitmap)
        return bitmap
    }

    /**
     * Key of the size-independent source bytes. Every size-scoped [cacheKey] for this URI must
     * derive the same value, so the raw entry is shared and only one copy lands on disk.
     */
    private fun rawKey(): String = "audio_${ThumbnailCache.buildCacheKey(data)}_raw"

    private suspend fun loadCoverBytes(): ByteArray? {
        val context = options.context

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                context.contentResolver.loadThumbnail(data, Size(LIST_THUMBNAIL_PX, LIST_THUMBNAIL_PX), null)
                    ?.let { report ->
                        return java.io.ByteArrayOutputStream().also {
                            report.compress(Bitmap.CompressFormat.JPEG, 95, it)
                        }.toByteArray()
                    }
            } catch (_: Throwable) {}
        }

        try {
            val albumId = getAlbumId(data, context)
            if (albumId != null && albumId > 0) {
                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId,
                )
                context.contentResolver.openInputStream(albumArtUri)?.use { it.readBytes() }
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { return it }
            }
        } catch (_: Throwable) {}

        try {
            val mmr = MediaMetadataRetriever()
            try {
                if (data.scheme == "content" || data.scheme == "file") {
                    mmr.setDataSource(context, data)
                } else {
                    mmr.setDataSource(data.toString(), emptyMap())
                }
                mmr.embeddedPicture?.takeIf { it.isNotEmpty() }?.let { return it }
            } finally {
                mmr.release()
            }
        } catch (_: Throwable) {}

        return null
    }

    private fun loadThumbnail(sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            options.context.contentResolver.loadThumbnail(data, Size(sizePx, sizePx), null)
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodeBounded(bytes: ByteArray, maxPx: Int): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2

        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    } catch (_: Throwable) {
        null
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
        private const val MAX_DECODE_PX = 1024

        /** Size used before Coil knows the slot; large enough to look right in any list row. */
        private const val DEFAULT_DECODE_PX = 384

        private const val LIST_THUMBNAIL_PX = 512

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
