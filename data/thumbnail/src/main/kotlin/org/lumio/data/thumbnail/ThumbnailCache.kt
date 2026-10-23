package org.lumio.data.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.logging.LumioLog
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ThumbnailCache"

@Singleton
class ThumbnailCache @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    // Memory Cache: Lightweight secondary buffer (1/32nd of max heap), deferring bulk cache to Coil
    private val maxMemory = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSize = (maxMemory / 32).coerceAtLeast(1024)

    private val memoryCache = object : LruCache<String, Bitmap>(cacheSize) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int {
            return bitmap.byteCount / 1024
        }
    }

    private val diskCacheDir by lazy {
        File(context.cacheDir, "lumio_thumbnails").apply {
            if (!exists()) mkdirs()
        }
    }

    fun getFromMemory(key: String): Bitmap? = memoryCache.get(key)

    fun putInMemory(key: String, bitmap: Bitmap) {
        memoryCache.put(key, bitmap)
    }

    suspend fun getFromDisk(key: String): Bitmap? = withContext(ioDispatcher) {
        val file = File(diskCacheDir, "$key.webp")
        if (file.exists() && file.length() > 0) {
            try {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            } catch (e: Exception) {
                LumioLog.w(TAG, "Failed to decode disk thumbnail: ${file.path}")
                null
            }
        } else {
            null
        }
    }

    suspend fun saveToDisk(key: String, bitmap: Bitmap) = withContext(ioDispatcher) {
        val file = File(diskCacheDir, "$key.webp")
        try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.WEBP, 80, out)
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to save disk thumbnail for $key: ${e.message}")
        }
    }

    suspend fun remove(key: String) = withContext(ioDispatcher) {
        memoryCache.remove(key)
        memoryCache.remove("media_$key")
        File(diskCacheDir, "$key.webp").takeIf { it.exists() }?.delete()
        File(diskCacheDir, "media_$key.webp").takeIf { it.exists() }?.delete()
    }

    suspend fun removeForMedia(id: String, uri: String? = null, path: String? = null) = withContext(ioDispatcher) {
        remove(id)
        if (!uri.isNullOrBlank()) {
            remove(buildCacheKey(uri))
        }
        if (!path.isNullOrBlank()) {
            remove(buildCacheKey(path))
        }
    }

    suspend fun clearDiskCache() = withContext(ioDispatcher) {
        diskCacheDir.listFiles()?.forEach { it.delete() }
        memoryCache.evictAll()
    }

    companion object {
        fun buildCacheKey(uri: Uri): String {
            val lastSegment = uri.lastPathSegment
            return if (!lastSegment.isNullOrBlank() && lastSegment.all { it.isDigit() }) {
                "media_$lastSegment"
            } else {
                val bytes = MessageDigest.getInstance("MD5").digest(uri.toString().toByteArray())
                "file_" + bytes.joinToString("") { "%02x".format(it) }
            }
        }

        fun buildCacheKey(pathOrUri: String): String {
            val uri = if (pathOrUri.startsWith("/")) {
                Uri.fromFile(File(pathOrUri))
            } else {
                Uri.parse(pathOrUri)
            }
            return buildCacheKey(uri)
        }
    }
}
