package org.lumio.feature.player.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
        val cacheKey = "${cleanTitle(title)}|${cleanArtist(artist)}"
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

    fun cleanTitle(raw: String): String {
        return raw.replace(Regex("""\.(mp3|m4a|flac|wav|aac|ogg|opus)$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^\d+[\s.-]+"""), "")
            .replace(Regex("""(?i)(128|192|256|320)\s*kbps"""), "")
            .replace(Regex("""(?i)(pagalworld|dj\s*johal|webmusic|songs\s*pk|mirchi\s*fun|mp3\s*mad)"""), "")
            .replace(Regex("""(?i)\[(remaster(ed)?|feat\.?[^\]]*|official[^\]]*)\]"""), "")
            .replace(Regex("""(?i)\((official\s*(music\s*)?(video|audio)|official\s*video|lyrics?(\s*video)?|audio|remix|slowed\s*\+\s*reverb|remaster(ed)?)\)"""), "")
            .replace(Regex("""(?i)\((feat|ft)\.?\s*[^)]*\)"""), "")
            .replace(Regex("""\[.*?\]"""), "")
            .replace(Regex("""(?i)\b(feat|ft)\b\.?\s+.*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun cleanArtist(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(Regex("""(?i)\((feat|ft)\.?\s*[^)]*\)"""), "")
            .replace(Regex("""(?i)\[(feat|ft)\.?\s*[^\]]*\]"""), "")
            .replace(Regex("""(?i)\b(feat|ft)\b\.?\s+.*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun extractPrimaryArtist(raw: String?): String {
        val cleaned = cleanArtist(raw)
        if (cleaned.isBlank()) return ""
        return cleaned
            .split(",", "&", "/", ";", " x ", " vs ", ignoreCase = true)
            .firstOrNull()
            ?.trim()
            ?: ""
    }

    private suspend fun fetchFromApi(
        rawTitle: String,
        rawArtist: String?,
        rawAlbum: String?,
        durationMs: Long,
    ): LyricsResult {
        val title = cleanTitle(rawTitle)
        val artist = cleanArtist(rawArtist)
        val primaryArtist = extractPrimaryArtist(rawArtist)
        val durationSec = if (durationMs > 0) (durationMs / 1000).toInt() else null
        var encounteredOffline = false

        suspend fun tryExactGet(targetArtist: String): Lyrics? {
            val queryParams = mutableListOf(
                "track_name=${URLEncoder.encode(title, "UTF-8")}",
                "artist_name=${URLEncoder.encode(targetArtist, "UTF-8")}",
            )
            if (!rawAlbum.isNullOrBlank()) {
                val cleanAlbum = rawAlbum.replace(Regex("""(?i)\b(deluxe|remastered)\b.*"""), "").trim()
                if (cleanAlbum.isNotBlank()) {
                    queryParams.add("album_name=${URLEncoder.encode(cleanAlbum, "UTF-8")}")
                }
            }
            if (durationSec != null && durationSec > 0) {
                queryParams.add("duration=$durationSec")
            }

            val url = "https://lrclib.net/api/get?${queryParams.joinToString("&")}"
            return when (val result = executeGetWithRetry(url)) {
                is HttpResult.Success -> parseLyricsResponse(result.body, title, targetArtist)
                is HttpResult.Error -> {
                    if (result.isOffline) encounteredOffline = true
                    null
                }
            }
        }

        // 1. Tier 1: Exact query /api/get if artist is present
        if (title.isNotBlank() && artist.isNotBlank()) {
            val exact = tryExactGet(artist)
            if (exact != null) return LyricsResult.Success(exact)

            if (primaryArtist != artist && primaryArtist.isNotBlank()) {
                val primaryExact = tryExactGet(primaryArtist)
                if (primaryExact != null) return LyricsResult.Success(primaryExact)
            }
        }

        fun pickBestCandidate(body: String): Lyrics? {
            return try {
                val jsonArray = json.parseToJsonElement(body).jsonArray
                data class ScoredCandidate(val lyrics: Lyrics, val score: Int)
                val candidates = mutableListOf<ScoredCandidate>()

                for (element in jsonArray) {
                    val obj = element.jsonObject
                    val parsed = parseLyricsObject(obj, title, artist.ifBlank { null })
                    if (parsed != null && (parsed.lines.isNotEmpty() || !parsed.plainLyrics.isNullOrBlank())) {
                        var score = 0
                        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
                        if (!synced.isNullOrBlank()) {
                            score += 100
                        }
                        val candDuration = obj["duration"]?.jsonPrimitive?.longOrNull
                            ?: obj["duration"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()?.toLong()
                        if (candDuration != null && durationMs > 0L) {
                            val candDurationMs = candDuration * 1000L
                            if (kotlin.math.abs(candDurationMs - durationMs) <= 4000L) {
                                score += 50
                            }
                        }
                        val trackName = obj["trackName"]?.jsonPrimitive?.contentOrNull
                            ?: obj["name"]?.jsonPrimitive?.contentOrNull
                        if (trackName != null && cleanTitle(trackName).equals(title, ignoreCase = true)) {
                            score += 25
                        }
                        candidates.add(ScoredCandidate(parsed, score))
                    }
                }
                candidates.sortedByDescending { it.score }.firstOrNull()?.lyrics
            } catch (_: Exception) {
                null
            }
        }

        suspend fun trySearch(q: String): Lyrics? {
            val searchUrl = "https://lrclib.net/api/search?q=${URLEncoder.encode(q, "UTF-8")}"
            return when (val searchResult = executeGetWithRetry(searchUrl)) {
                is HttpResult.Success -> pickBestCandidate(searchResult.body)
                is HttpResult.Error -> {
                    if (searchResult.isOffline) encounteredOffline = true
                    null
                }
            }
        }

        // 2. Tier 2: Fallback search /api/search?q=${cleanArtist} ${cleanTitle}
        val searchQ = if (artist.isNotBlank()) "$artist $title" else title
        if (searchQ.isNotBlank()) {
            val best = trySearch(searchQ)
            if (best != null) return LyricsResult.Success(best)
        }

        if (primaryArtist != artist && primaryArtist.isNotBlank()) {
            val primarySearchQ = "$primaryArtist $title"
            if (primarySearchQ.isNotBlank()) {
                val best = trySearch(primarySearchQ)
                if (best != null) return LyricsResult.Success(best)
            }
        }

        // 3. Tier 3: Last-resort title search /api/search?track_name=${cleanTitle}
        if (title.isNotBlank()) {
            val titleSearchUrl = "https://lrclib.net/api/search?track_name=${URLEncoder.encode(title, "UTF-8")}"
            when (val titleResult = executeGetWithRetry(titleSearchUrl)) {
                is HttpResult.Success -> {
                    val best = pickBestCandidate(titleResult.body)
                    if (best != null) return LyricsResult.Success(best)
                }
                is HttpResult.Error -> {
                    if (titleResult.isOffline) encounteredOffline = true
                }
            }
        }

        return if (encounteredOffline) LyricsResult.Offline else LyricsResult.NotFound
    }

    private sealed interface HttpResult {
        data class Success(val body: String) : HttpResult
        data class Error(val isOffline: Boolean, val statusCode: Int = -1) : HttpResult
    }

    private suspend fun executeGetWithRetry(urlString: String): HttpResult {
        var result = executeGet(urlString)
        if (result is HttpResult.Error && result.statusCode == 429) {
            delay(1000L)
            result = executeGet(urlString)
        }
        return result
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
                HttpResult.Error(isOffline = false, statusCode = code)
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
