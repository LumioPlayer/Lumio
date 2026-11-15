package org.lumio.data.thumbnail

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.logging.LumioLog
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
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

    // Bounded negative cache: remembers items whose extraction recently failed so a scrolling
    // grid does not re-attempt the decoder for a frame it cannot produce. Entries expire so a
    // transient failure is retried later.
    private val failureCache = object : LruCache<String, Long>(FAILURE_CACHE_SIZE) {}

    /**
     * Durable, bounded thumbnail store in `filesDir` (survives OS cache sweeps).
     */
    private val diskCacheDir by lazy {
        File(context.filesDir, THUMBNAIL_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    private val singleFlightScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val inFlightExtractions = ConcurrentHashMap<String, SingleFlightEntry>()

    private class SingleFlightEntry(
        val job: Deferred<Bitmap?>,
        val callers: java.util.concurrent.atomic.AtomicInteger = java.util.concurrent.atomic.AtomicInteger(0),
    )

    /**
     * Coalesces concurrent extraction requests for [key]. If an extraction is already in flight,
     * callers await the active [Deferred] instead of decoding duplicate frames.
     * When all callers cancel their await calls, the underlying extraction job is cooperatively
     * cancelled to prevent off-screen decodes from starving CPU and decoder resources.
     */
    fun extractSingleFlight(key: String, block: suspend () -> Bitmap?): Deferred<Bitmap?> {
        val entry = inFlightExtractions.compute(key) { _, existing ->
            if (existing != null && existing.job.isActive) {
                existing
            } else {
                val job = singleFlightScope.async {
                    try {
                        block()
                    } finally {
                        inFlightExtractions.remove(key)
                    }
                }
                SingleFlightEntry(job)
            }
        }!!

        return SingleFlightDeferred(key, entry.job, entry.callers) { cancelledKey ->
            entry.job.cancel(kotlinx.coroutines.CancellationException("All callers cancelled for key: $cancelledKey"))
            inFlightExtractions.remove(cancelledKey)
        }
    }

    private class SingleFlightDeferred(
        private val cacheKey: String,
        private val delegate: Deferred<Bitmap?>,
        private val callers: java.util.concurrent.atomic.AtomicInteger,
        private val onCancelFlight: (String) -> Unit,
    ) : Deferred<Bitmap?> by delegate {

        override suspend fun await(): Bitmap? {
            callers.incrementAndGet()
            val disposed = java.util.concurrent.atomic.AtomicBoolean(false)
            fun releaseCaller(isCancellation: Boolean) {
                if (disposed.compareAndSet(false, true)) {
                    val remaining = callers.decrementAndGet()
                    if (isCancellation && remaining <= 0) {
                        onCancelFlight(cacheKey)
                    }
                }
            }

            val callerJob = kotlin.coroutines.coroutineContext[kotlinx.coroutines.Job]
            val handle = callerJob?.invokeOnCompletion { cause ->
                if (cause != null) {
                    releaseCaller(isCancellation = true)
                }
            }

            return try {
                val result = delegate.await()
                releaseCaller(isCancellation = false)
                result
            } catch (e: kotlinx.coroutines.CancellationException) {
                releaseCaller(isCancellation = true)
                throw e
            } finally {
                handle?.dispose()
                releaseCaller(isCancellation = false)
            }
        }
    }

    fun getFromMemory(key: String): Bitmap? = memoryCache.get(key)

    fun putInMemory(key: String, bitmap: Bitmap) {
        failureCache.remove(key)
        memoryCache.put(key, bitmap)
    }

    /** True while [markFailure] has been recorded for [key] and its TTL has not elapsed. */
    fun isKnownFailure(key: String): Boolean {
        val at = failureCache.get(key) ?: return false
        if (System.currentTimeMillis() - at > FAILURE_TTL_MS) {
            failureCache.remove(key)
            return false
        }
        return true
    }

    /** Records that extraction for [key] failed, suppressing retries for [FAILURE_TTL_MS]. */
    fun markFailure(key: String) {
        failureCache.put(key, System.currentTimeMillis())
    }

    suspend fun getFromDisk(key: String): Bitmap? = withContext(ioDispatcher) {
        maybePrune()
        val file = File(diskCacheDir, "$key.jpg")
        if (!file.exists() || file.length() <= 0L) return@withContext null

        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = try {
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (e: Exception) {
            null
        }
        if (bitmap == null) {
            LumioLog.w(TAG, "Dropping undecodable disk thumbnail: ${file.name}")
            file.delete()
            return@withContext null
        }
        // LRU is by last use, so a freshly served thumbnail becomes the most-recently-used entry.
        file.setLastModified(System.currentTimeMillis())
        bitmap
    }

    /**
     * Persists [bitmap] under [key] using fast SIMD-accelerated JPEG compression.
     * The write is atomic (temp file + rename) and protected by [NonCancellable].
     */
    suspend fun saveToDisk(key: String, bitmap: Bitmap) = withContext(ioDispatcher + NonCancellable) {
        maybePrune()
        val target = File(diskCacheDir, "$key.jpg")
        val tmp = File(diskCacheDir, "$key.jpg.tmp")
        try {
            FileOutputStream(tmp).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
                    throw IllegalStateException("JPEG compression returned false")
                }
                out.flush()
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to save disk thumbnail for $key: ${e.message}")
            tmp.delete()
        }
    }

    /**
     * Reads the raw bytes previously stored by [saveRawToDisk], or null if absent.
     * Used for source artwork that must be decoded at the size each call site asks for,
     * instead of caching one pre-rendered bitmap that forces every caller to share it.
     */
    suspend fun getRawFromDisk(key: String): ByteArray? = withContext(ioDispatcher) {
        maybePrune()
        val file = File(diskCacheDir, "$key.bin")
        if (!file.exists() || file.length() <= 0L) return@withContext null
        file.setLastModified(System.currentTimeMillis())
        runCatching { file.readBytes() }.getOrNull()
    }

    /** Persists encoded image bytes under [key], atomically and uncancellably. */
    suspend fun saveRawToDisk(key: String, bytes: ByteArray) = withContext(ioDispatcher + NonCancellable) {
        maybePrune()
        val target = File(diskCacheDir, "$key.bin")
        val tmp = File(diskCacheDir, "$key.bin.tmp")
        try {
            tmp.writeBytes(bytes)
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to save raw thumbnail bytes for $key: ${e.message}")
            tmp.delete()
        }
    }

    suspend fun remove(key: String) = withContext(ioDispatcher) {
        failureCache.remove(key)
        memoryCache.remove(key)
        memoryCache.remove("media_$key")
        File(diskCacheDir, "$key.jpg").takeIf { it.exists() }?.delete()
        File(diskCacheDir, "media_$key.jpg").takeIf { it.exists() }?.delete()
        File(diskCacheDir, "$key.bin").takeIf { it.exists() }?.delete()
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
        failureCache.evictAll()
    }

    /**
     * Trims the on-disk store to [maxBytes], evicting the least-recently-used entries first.
     */
    suspend fun pruneDiskCache(maxBytes: Long = MAX_DISK_BYTES) = withContext(ioDispatcher) {
        pruneDiskCacheLocked(maxBytes)
    }

    @Volatile
    private var lastPruneAt = 0L

    /**
     * Pruning stats every file in the cache directory. Doing that on every read/write turned a
     * smooth grid scroll into a stream of directory walks, so it is rate-limited instead.
     */
    private fun maybePrune() {
        val now = System.currentTimeMillis()
        if (now - lastPruneAt < PRUNE_INTERVAL_MS) return
        lastPruneAt = now
        runCatching { pruneDiskCacheLocked() }
    }

    private fun pruneDiskCacheLocked(maxBytes: Long = MAX_DISK_BYTES) {
        val files = diskCacheDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".jpg") || it.name.endsWith(".bin")) }
            ?: return
        var total = 0L
        for (file in files) total += file.length()
        if (total <= maxBytes) return

        // Hysteresis: trim to 90% of budget
        val budget = (maxBytes * 9) / 10
        var current = total
        for (file in files.sortedBy { it.lastModified() }) {
            if (current <= budget) break
            val length = file.length()
            if (file.delete()) current -= length
        }
        LumioLog.i(TAG, "Pruned thumbnail disk cache: $total -> $current bytes")
    }

    companion object {
        private const val FAILURE_TTL_MS = 60_000L
        private const val FAILURE_CACHE_SIZE = 512
        private const val THUMBNAIL_DIR_NAME = "thumbnails"
        private const val MAX_DISK_BYTES = 100L * 1024 * 1024
        private const val PRUNE_INTERVAL_MS = 5 * 60_000L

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
