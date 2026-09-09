package org.lumio.feature.player.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import org.lumio.feature.player.model.LyricLine
import org.lumio.feature.player.model.Lyrics
import org.lumio.feature.player.model.LyricsResult
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LrclibLyricsProvider @Inject constructor() {

    private val cache = ConcurrentHashMap<String, Lyrics>()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun getLyrics(
        title: String,
        artist: String?,
        album: String? = null,
        durationMs: Long = 0L,
    ): LyricsResult = withContext(Dispatchers.IO) {
        if (title.isBlank()) return@withContext LyricsResult.NotFound
        val cacheKey = "${cleanTitle(title)}|${artist.orEmpty()}"
        val cached = cache[cacheKey]
        if (cached != null) {
            return@withContext LyricsResult.Success(cached)
        }

        val result = fetchFromApi(title, artist, album, durationMs)
        if (result is LyricsResult.Success) {
            cache[cacheKey] = result.lyrics
        }
        result
    }

    private fun cleanTitle(raw: String): String {
        return raw.replace(Regex("""\.(mp3|m4a|flac|wav|aac|ogg|opus)$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[.*?\]"""), "")
            .replace(Regex("""\(feat\..*?\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(official.*?\)""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun fetchFromApi(
        rawTitle: String,
        rawArtist: String?,
        rawAlbum: String?,
        durationMs: Long,
    ): LyricsResult {
        val title = cleanTitle(rawTitle)
        val artist = rawArtist?.trim().orEmpty()
        val durationSec = if (durationMs > 0) (durationMs / 1000).toInt() else null
        var encounteredOffline = false

        // 1. Try /api/get if artist is present
        if (artist.isNotBlank()) {
            val queryParams = mutableListOf(
                "track_name=${URLEncoder.encode(title, "UTF-8")}",
                "artist_name=${URLEncoder.encode(artist, "UTF-8")}",
            )
            if (!rawAlbum.isNullOrBlank()) {
                queryParams.add("album_name=${URLEncoder.encode(rawAlbum.trim(), "UTF-8")}")
            }
            if (durationSec != null && durationSec > 0) {
                queryParams.add("duration=$durationSec")
            }

            val url = "https://lrclib.net/api/get?${queryParams.joinToString("&")}"
            when (val result = executeGet(url)) {
                is HttpResult.Success -> {
                    val parsed = parseLyricsResponse(result.body, title, artist)
                    if (parsed != null) return LyricsResult.Success(parsed)
                }
                is HttpResult.Error -> {
                    if (result.isOffline) encounteredOffline = true
                }
            }
        }

        // 2. Fallback to /api/search?q=...
        val searchQ = if (artist.isNotBlank()) "$artist $title" else title
        val searchUrl = "https://lrclib.net/api/search?q=${URLEncoder.encode(searchQ, "UTF-8")}"
        when (val searchResult = executeGet(searchUrl)) {
            is HttpResult.Success -> {
                try {
                    val jsonArray = json.parseToJsonElement(searchResult.body).jsonArray
                    for (element in jsonArray) {
                        val obj = element.jsonObject
                        val parsed = parseLyricsObject(obj, title, artist)
                        if (parsed != null && (parsed.lines.isNotEmpty() || !parsed.plainLyrics.isNullOrBlank())) {
                            return LyricsResult.Success(parsed)
                        }
                    }
                } catch (e: Exception) {
                    // Ignore parse failures
                }
            }
            is HttpResult.Error -> {
                if (searchResult.isOffline) encounteredOffline = true
            }
        }

        return if (encounteredOffline) LyricsResult.Offline else LyricsResult.NotFound
    }

    private sealed interface HttpResult {
        data class Success(val body: String) : HttpResult
        data class Error(val isOffline: Boolean) : HttpResult
    }

    private fun executeGet(urlString: String): HttpResult {
        return try {
            val url = URL(urlString)
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", "LumioMediaPlayer/1.0 (https://github.com/lumio)")
            conn.setRequestProperty("Accept", "application/json")
            conn.connectTimeout = 8000
            conn.readTimeout = 8000

            val code = conn.responseCode
            if (code in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                HttpResult.Success(body)
            } else {
                HttpResult.Error(isOffline = false)
            }
        } catch (e: java.net.UnknownHostException) {
            HttpResult.Error(isOffline = true)
        } catch (e: java.net.ConnectException) {
            HttpResult.Error(isOffline = true)
        } catch (e: java.net.SocketTimeoutException) {
            HttpResult.Error(isOffline = true)
        } catch (e: java.io.IOException) {
            HttpResult.Error(isOffline = true)
        } catch (e: Exception) {
            HttpResult.Error(isOffline = false)
        }
    }

    private fun parseLyricsResponse(jsonString: String, defaultTitle: String, defaultArtist: String?): Lyrics? {
        return try {
            val obj = json.parseToJsonElement(jsonString).jsonObject
            parseLyricsObject(obj, defaultTitle, defaultArtist)
        } catch (e: Exception) {
            null
        }
    }

    private fun parseLyricsObject(obj: JsonObject, defaultTitle: String, defaultArtist: String?): Lyrics? {
        val id = obj["id"]?.jsonPrimitive?.longOrNull
        val trackName = obj["trackName"]?.jsonPrimitive?.contentOrNull ?: obj["name"]?.jsonPrimitive?.contentOrNull ?: defaultTitle
        val artistName = obj["artistName"]?.jsonPrimitive?.contentOrNull ?: defaultArtist
        val albumName = obj["albumName"]?.jsonPrimitive?.contentOrNull
        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
        val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull

        val lines = if (!synced.isNullOrBlank()) parseLrc(synced) else emptyList()
        val hasLyrics = lines.isNotEmpty() || !plain.isNullOrBlank()
        if (!hasLyrics) return null

        return Lyrics(
            id = id,
            trackTitle = trackName,
            artistName = artistName,
            albumName = albumName,
            lines = lines,
            plainLyrics = plain,
            isSynced = lines.isNotEmpty(),
        )
    }

    private fun parseLrc(lrcContent: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\](.*)""")

        for (line in lrcContent.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val match = regex.find(trimmed)
            if (match != null) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fractionStr = match.groupValues[3]
                val fractionMs = when (fractionStr.length) {
                    1 -> (fractionStr.toLongOrNull() ?: 0L) * 100
                    2 -> (fractionStr.toLongOrNull() ?: 0L) * 10
                    3 -> fractionStr.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val totalMs = min * 60_000L + sec * 1000L + fractionMs
                val text = match.groupValues[4].trim()
                lines.add(LyricLine(timestampMs = totalMs, text = text))
            }
        }
        return lines.sortedBy { it.timestampMs }
    }
}
