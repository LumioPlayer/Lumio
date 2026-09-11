package org.lumio.media.subtitles

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.lumio.core.coroutine.AppDispatchers
import org.lumio.core.coroutine.Dispatcher
import org.lumio.core.model.media.Lyrics
import org.lumio.core.model.media.MediaItem
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Persistent offline storage for lyrics.
 * Caches loaded or downloaded lyrics to internal app storage so they are
 * instantly available offline when songs are replayed.
 */
@Singleton
class OfflineLyricsStore @Inject constructor(
    @ApplicationContext private val context: Context,
    @Dispatcher(AppDispatchers.IO) private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    var customDir: File? = null

    private val lyricsDir: File
        get() = customDir ?: File(context.filesDir, "lyrics").apply {
            if (!exists()) {
                mkdirs()
            }
        }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    suspend fun getLyrics(item: MediaItem): Lyrics? = withContext(ioDispatcher) {
        val candidateFiles = getCandidateFiles(item)
        for (file in candidateFiles) {
            if (file.exists() && file.canRead() && file.length() > 0L) {
                try {
                    val content = file.readText()
                    val lyrics = json.decodeFromString(Lyrics.serializer(), content)
                    if (!lyrics.isEmpty) {
                        return@withContext lyrics
                    }
                } catch (_: Exception) {
                    // Ignore malformed cache file
                }
            }
        }
        null
    }

    suspend fun saveLyrics(item: MediaItem, lyrics: Lyrics): Unit = withContext(ioDispatcher) {
        if (lyrics.isEmpty) return@withContext
        try {
            val jsonContent = json.encodeToString(Lyrics.serializer(), lyrics)

            // 1. Save with primary track key (ID / path / URI)
            val primaryFile = getPrimaryFile(item)
            primaryFile.writeText(jsonContent)

            // 2. Also save by normalized metadata key (artist + title) for cross-location matching
            getMetadataKey(item)?.let { metaKey ->
                val metaFile = File(lyricsDir, "$metaKey.json")
                if (metaFile.absolutePath != primaryFile.absolutePath) {
                    metaFile.writeText(jsonContent)
                }
            }
        } catch (_: Exception) {
            // Gracefully handle any I/O exceptions
        }
    }

    suspend fun removeLyrics(item: MediaItem): Unit = withContext(ioDispatcher) {
        for (file in getCandidateFiles(item)) {
            if (file.exists()) {
                file.delete()
            }
        }
    }

    suspend fun clearCache(): Unit = withContext(ioDispatcher) {
        lyricsDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun getCacheSizeBytes(): Long = withContext(ioDispatcher) {
        lyricsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    private fun getCandidateFiles(item: MediaItem): List<File> {
        val files = mutableListOf<File>()
        files.add(getPrimaryFile(item))
        getMetadataKey(item)?.let {
            files.add(File(lyricsDir, "$it.json"))
        }
        return files.distinctBy { it.absolutePath }
    }

    private fun getPrimaryFile(item: MediaItem): File {
        val rawKey = item.id.ifBlank { item.path.ifBlank { item.uri } }
        val idKey = hashString("id_$rawKey")
        return File(lyricsDir, "$idKey.json")
    }

    private fun getMetadataKey(item: MediaItem): String? {
        val artist = item.artist?.trim()?.lowercase() ?: ""
        val title = item.title.trim().lowercase()
        if (title.isNotBlank()) {
            return if (artist.isNotBlank()) {
                hashString("meta_${artist}_$title")
            } else {
                hashString("meta_$title")
            }
        }
        return null
    }

    private fun hashString(input: String): String {
        return try {
            val md = MessageDigest.getInstance("MD5")
            val digest = md.digest(input.toByteArray(Charsets.UTF_8))
            digest.joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            input.replace(Regex("[^a-zA-Z0-9_]"), "_").take(40)
        }
    }
}
