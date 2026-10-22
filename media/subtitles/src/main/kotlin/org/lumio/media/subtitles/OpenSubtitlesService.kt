package org.lumio.media.subtitles

import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class RemoteSubtitle(
    val id: String,
    val language: String,
    val release: String,
    val format: String = "srt",
    val downloadUrl: String,
    val downloads: Int = 0,
    val hearingImpaired: Boolean = false,
)

@Singleton
class OpenSubtitlesService @Inject constructor() {
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    private val json = Json { ignoreUnknownKeys = true }

    var userApiKey: String? = null

    suspend fun search(
        query: String? = null,
        movieHash: String? = null,
        language: String = "en",
        apiKey: String? = userApiKey,
    ): Result<List<RemoteSubtitle>> = withContext(ioDispatcher) {
        try {
            val queryParams = mutableListOf<String>()
            if (!movieHash.isNullOrBlank()) {
                queryParams.add("moviehash=${URLEncoder.encode(movieHash, "UTF-8")}")
            }
            if (!query.isNullOrBlank()) {
                queryParams.add("query=${URLEncoder.encode(query, "UTF-8")}")
            }
            if (!language.isNullOrBlank()) {
                queryParams.add("languages=${URLEncoder.encode(language, "UTF-8")}")
            }

            if (queryParams.isEmpty()) {
                return@withContext Result.success(emptyList())
            }

            val urlString = "https://api.opensubtitles.com/api/v1/subtitles?${queryParams.joinToString("&")}"
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "LumioPlayer v1.0.0")
                setRequestProperty("Accept", "application/json")
                val key = apiKey ?: System.getProperty("OPENSUBTITLES_API_KEY")
                if (!key.isNullOrBlank()) {
                    setRequestProperty("Api-Key", key)
                }
                connectTimeout = 8000
                readTimeout = 8000
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val errorMsg = when (statusCode) {
                    401, 403 -> "OpenSubtitles API key required or invalid (HTTP $statusCode). Configure an OpenSubtitles API key."
                    406 -> "OpenSubtitles format not acceptable (HTTP $statusCode)."
                    429 -> "OpenSubtitles rate limit exceeded. Please try again later."
                    else -> "OpenSubtitles API error (HTTP $statusCode: ${connection.responseMessage})"
                }
                return@withContext Result.failure(Exception(errorMsg))
            }

            val responseBody = connection.inputStream.bufferedReader().use { it.readText() }
            val root = json.parseToJsonElement(responseBody).jsonObject
            val dataArray = root["data"]?.jsonArray ?: return@withContext Result.success(emptyList())

            val results = dataArray.mapNotNull { element ->
                try {
                    val obj = element.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val attrs = obj["attributes"]?.jsonObject ?: return@mapNotNull null
                    val lang = attrs["language"]?.jsonPrimitive?.content ?: "en"
                    val release = attrs["release"]?.jsonPrimitive?.content
                        ?: attrs["feature_details"]?.jsonObject?.get("title")?.jsonPrimitive?.content
                        ?: "Unknown Release"
                    val format = attrs["format"]?.jsonPrimitive?.content ?: "srt"
                    val downloads = attrs["download_count"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
                    val hearingImpaired = attrs["hearing_impaired"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: false

                    val files = attrs["files"]?.jsonArray
                    val fileObj = files?.firstOrNull()?.jsonObject
                    val fileId = fileObj?.get("file_id")?.jsonPrimitive?.content

                    val directUrl = if (fileId != null) {
                        "https://api.opensubtitles.com/api/v1/download?file_id=$fileId"
                    } else {
                        attrs["url"]?.jsonPrimitive?.content ?: ""
                    }

                    RemoteSubtitle(
                        id = id,
                        language = lang,
                        release = release,
                        format = format,
                        downloadUrl = directUrl,
                        downloads = downloads,
                        hearingImpaired = hearingImpaired,
                    )
                } catch (_: Throwable) {
                    null
                }
            }

            Result.success(results)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun downloadSubtitle(
        downloadUrl: String,
        destinationFile: File,
        apiKey: String? = userApiKey,
    ): Result<File> = withContext(ioDispatcher) {
        try {
            destinationFile.parentFile?.mkdirs()
            val url = URL(downloadUrl)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "LumioPlayer v1.0.0")
                val key = apiKey ?: System.getProperty("OPENSUBTITLES_API_KEY")
                if (!key.isNullOrBlank()) {
                    setRequestProperty("Api-Key", key)
                }
                connectTimeout = 10000
                readTimeout = 10000
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                return@withContext Result.failure(
                    Exception("Failed to download subtitle (HTTP $statusCode)"),
                )
            }

            connection.inputStream.use { input ->
                FileOutputStream(destinationFile).use { output ->
                    input.copyTo(output)
                }
            }

            Result.success(destinationFile)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }
}
