package org.lumio.core.platform.cast

import android.content.ContentResolver
import android.content.Context
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.google.common.truth.Truth.assertThat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch

class LocalMediaStreamingServerTest {

    companion object {
        private const val TEST_BIND_ADDRESS = "127.0.0.1"
    }

    private fun tokenFrom(url: String?): String = requireNotNull(url).substringAfter("&t=").substringBefore('&')

    private lateinit var mockContext: Context
    private lateinit var server: LocalMediaStreamingServer
    private lateinit var tempMediaFile: File

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.v(any(), any()) } returns 0
        every { Log.d(any(), any()) } returns 0
        every { Log.i(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.w(any(), any<Throwable>()) } returns 0
        every { Log.e(any(), any()) } returns 0

        mockContext = mockk<Context>(relaxed = true)
        server = LocalMediaStreamingServer(mockContext).apply {
            bindAddressOverride = TEST_BIND_ADDRESS
        }

        // Create temporary test file with 100 bytes of deterministic data
        tempMediaFile = File.createTempFile("streaming_test_", ".mp4")
        tempMediaFile.writeBytes(ByteArray(100) { (it % 10).toByte() })
    }

    @After
    fun tearDown() {
        server.stop()
        if (tempMediaFile.exists()) {
            tempMediaFile.delete()
        }
        unmockkStatic(Log::class)
    }

    @Test
    fun start_allocatesPortAndReportsRunning() {
        assertThat(server.isRunning()).isFalse()

        val port = server.start()

        assertThat(server.isRunning()).isTrue()
        assertThat(port).isGreaterThan(0)
        assertThat(server.getPort()).isEqualTo(port)

        server.stop()
        assertThat(server.isRunning()).isFalse()
    }

    @Test
    fun getStreamUrl_returnsValidUrlWithPortAndEncodedPath() {
        val port = server.start()
        val url = server.getStreamUrl(tempMediaFile.absolutePath)

        assertThat(url).isNotNull()
        assertThat(url).contains(":$port/media?uri=")
        assertThat(url).startsWith("http://")
    }

    @Test
    fun getArtworkUrl_returnsValidArtworkUrl() {
        val port = server.start()
        val url = server.getArtworkUrl(tempMediaFile.absolutePath)

        assertThat(url).isNotNull()
        assertThat(url).contains(":$port/artwork?uri=")
        assertThat(url).startsWith("http://")
    }

    @Test
    fun handleRequest_handlesOptionsPreflightWithCorsHeaders() {
        val port = server.start()
        val encodedUri = URLEncoder.encode(tempMediaFile.absolutePath, "UTF-8")
        val token = tokenFrom(server.getStreamUrl(tempMediaFile.absolutePath))

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "OPTIONS /media?uri=$encodedUri&t=$token HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n" +
                "Connection: close\r\n\r\n"
            out.write(request.toByteArray(Charsets.US_ASCII))
            out.flush()

            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val statusLine = reader.readLine()
            assertThat(statusLine).isEqualTo("HTTP/1.1 200 OK")

            val headers = mutableListOf<String>()
            var line = reader.readLine()
            while (!line.isNullOrBlank()) {
                headers.add(line)
                line = reader.readLine()
            }

            assertThat(headers).contains("Access-Control-Allow-Origin: *")
            assertThat(headers).contains("Access-Control-Allow-Methods: GET, HEAD, OPTIONS")
        }
    }

    @Test
    fun handleRequest_servesFullContentWhenNoRangeHeader() {
        val port = server.start()
        val encodedUri = URLEncoder.encode(tempMediaFile.absolutePath, "UTF-8")
        val token = tokenFrom(server.getStreamUrl(tempMediaFile.absolutePath))

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "GET /media?uri=$encodedUri&t=$token HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n" +
                "Connection: close\r\n\r\n"
            out.write(request.toByteArray(Charsets.US_ASCII))
            out.flush()

            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val statusLine = reader.readLine()
            assertThat(statusLine).isEqualTo("HTTP/1.1 200 OK")

            val headers = mutableListOf<String>()
            var line = reader.readLine()
            while (!line.isNullOrBlank()) {
                headers.add(line)
                line = reader.readLine()
            }

            assertThat(headers).contains("Access-Control-Allow-Origin: *")
            assertThat(headers).contains("Content-Length: 100")
            assertThat(headers).contains("Accept-Ranges: bytes")
            assertThat(headers.any { it.startsWith("Content-Type: video/mp4") }).isTrue()
        }
    }

    @Test
    fun handleRequest_servesPartialContentWhenRangeHeaderProvided() {
        val port = server.start()
        val encodedUri = URLEncoder.encode(tempMediaFile.absolutePath, "UTF-8")
        val token = tokenFrom(server.getStreamUrl(tempMediaFile.absolutePath))

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "GET /media?uri=$encodedUri&t=$token HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n" +
                "Range: bytes=10-29\r\n" +
                "Connection: close\r\n\r\n"
            out.write(request.toByteArray(Charsets.US_ASCII))
            out.flush()

            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val statusLine = reader.readLine()
            assertThat(statusLine).isEqualTo("HTTP/1.1 206 Partial Content")

            val headers = mutableListOf<String>()
            var line = reader.readLine()
            while (!line.isNullOrBlank()) {
                headers.add(line)
                line = reader.readLine()
            }

            assertThat(headers).contains("Access-Control-Allow-Origin: *")
            assertThat(headers).contains("Content-Length: 20")
            assertThat(headers).contains("Content-Range: bytes 10-29/100")
            assertThat(headers).contains("Accept-Ranges: bytes")
        }
    }

    @Test
    fun handleRequest_returns404ForNonexistentFile() {
        val port = server.start()
        val encodedUri = URLEncoder.encode("/tmp/nonexistent_file_12345.mp4", "UTF-8")
        val token = tokenFrom(server.getStreamUrl(tempMediaFile.absolutePath))

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "GET /media?uri=$encodedUri&t=$token HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n" +
                "Connection: close\r\n\r\n"
            out.write(request.toByteArray(Charsets.US_ASCII))
            out.flush()

            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val statusLine = reader.readLine()
            assertThat(statusLine).startsWith("HTTP/1.1 404")
        }
    }

    @Test
    fun handleRequest_returns403WhenTokenMissingOrWrong() {
        val port = server.start()
        val encodedUri = URLEncoder.encode(tempMediaFile.absolutePath, "UTF-8")
        val token = tokenFrom(server.getStreamUrl(tempMediaFile.absolutePath))

        val paths = listOf(
            "/media?uri=$encodedUri",
            "/media?uri=$encodedUri&t=wrong",
            "/media?uri=$encodedUri&t=",
            "/artwork?uri=$encodedUri",
            "/no/such/endpoint",
        )
        for (path in paths) {
            Socket("127.0.0.1", port).use { socket ->
                socket.soTimeout = 3000
                val out = socket.getOutputStream()
                val request = "GET $path HTTP/1.1\r\n" +
                    "Host: 127.0.0.1:$port\r\n" +
                    "Connection: close\r\n\r\n"
                out.write(request.toByteArray(Charsets.US_ASCII))
                out.flush()

                val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
                assertThat(reader.readLine()).startsWith("HTTP/1.1 403")
            }
        }

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "GET /media?uri=$encodedUri&t=$token HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n" +
                "Connection: close\r\n\r\n"
            out.write(request.toByteArray(Charsets.US_ASCII))
            out.flush()

            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            assertThat(reader.readLine()).startsWith("HTTP/1.1 200")
        }
    }

    @Test
    fun handleRequest_gatesOptionsPreflightBehindToken() {
        val port = server.start()
        val encodedUri = URLEncoder.encode(tempMediaFile.absolutePath, "UTF-8")
        val token = tokenFrom(server.getStreamUrl(tempMediaFile.absolutePath))

        fun optionsPath(path: String): String =
            Socket("127.0.0.1", port).use { socket ->
                socket.soTimeout = 3000
                val request = "OPTIONS $path HTTP/1.1\r\n" +
                    "Host: 127.0.0.1:$port\r\n" +
                    "Origin: http://example.test\r\n" +
                    "Access-Control-Request-Headers: range\r\n" +
                    "Connection: close\r\n\r\n"
                socket.getOutputStream().apply {
                    write(request.toByteArray(Charsets.US_ASCII))
                    flush()
                }
                BufferedReader(InputStreamReader(socket.getInputStream())).readLine() ?: "<null>"
            }

        assertThat(optionsPath("/media?uri=$encodedUri")).startsWith("HTTP/1.1 403")
        assertThat(optionsPath("/media?uri=$encodedUri&t=wrong")).startsWith("HTTP/1.1 403")
        assertThat(optionsPath("/media?uri=$encodedUri&t=$token")).isEqualTo("HTTP/1.1 200 OK")
    }

    @Test
    fun getStreamUrl_mintsSingleTokenUnderConcurrency() {
        val port = server.start()
        val threads = 32
        val iterations = 200
        val tokens = ConcurrentHashMap.newKeySet<String>()
        val start = CountDownLatch(1)
        val workers = (0 until threads).map {
            Thread {
                start.await()
                repeat(iterations) {
                    tokens.add(tokenFrom(server.getArtworkUrl(tempMediaFile.absolutePath)))
                }
            }.apply { isDaemon = true }
        }
        workers.forEach { it.start() }
        start.countDown()
        workers.forEach { it.join(10_000) }

        assertThat(tokens).hasSize(1)

        // The single minted token is the one the server actually accepts.
        val token = tokens.single()
        val encodedUri = URLEncoder.encode(tempMediaFile.absolutePath, "UTF-8")
        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val request = "HEAD /media?uri=$encodedUri&t=$token HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n" +
                "Connection: close\r\n\r\n"
            socket.getOutputStream().apply {
                write(request.toByteArray(Charsets.US_ASCII))
                flush()
            }
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            assertThat(reader.readLine()).startsWith("HTTP/1.1 200")
        }
    }

    @Test
    fun stop_rotatesSessionToken() {
        server.start()
        val first = tokenFrom(server.getStreamUrl(tempMediaFile.absolutePath))
        server.stop()
        server.start()
        val second = tokenFrom(server.getStreamUrl(tempMediaFile.absolutePath))

        assertThat(second).isNotEqualTo(first)
    }

    @Test
    fun start_failsWhenNoBindAddressIsAvailable() {
        server.bindAddressOverride = null
        // On a machine with a LAN address this resolves; the assertion only pins the
        // no-fallback contract: a null address must never produce a URL or a listener.
        if (server.getLocalIpAddress() == null) {
            assertThat(server.start()).isEqualTo(-1)
            assertThat(server.getStreamUrl(tempMediaFile.absolutePath)).isNull()
        }
    }

    @Test
    fun hasSubtitles_returnsFalseForContentUriWithoutBackingSubtitleFile() {
        mockkStatic(Uri::class)
        try {
            val mockUri = mockk<Uri>()
            val mockResolver = mockk<ContentResolver>(relaxed = true)
            every { Uri.parse("content://media/external/video/media/42") } returns mockUri
            every { mockContext.contentResolver } returns mockResolver
            // Even if openInputStream would return a stream (the video itself!), hasSubtitles must not treat it as subtitles
            every { mockResolver.openInputStream(mockUri) } returns tempMediaFile.inputStream()
            every {
                mockResolver.query(
                    mockUri,
                    arrayOf(MediaStore.MediaColumns.DATA),
                    null,
                    null,
                    null,
                )
            } returns null

            assertThat(server.hasSubtitles("content://media/external/video/media/42")).isFalse()
        } finally {
            unmockkStatic(Uri::class)
        }
    }

    @Test
    fun getMascotUrl_returnsValidMascotUrlAndKeepAliveServesMultipleRequests() {
        val port = server.start()
        val mascotUrl = server.getMascotUrl()
        assertThat(mascotUrl).isNotNull()
        assertThat(mascotUrl).contains(":$port/mascot?uri=lumio&t=")

        val encodedUri = URLEncoder.encode(tempMediaFile.absolutePath, "UTF-8")
        val token = tokenFrom(mascotUrl)

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))

            // First request without Connection: close (keep-alive)
            val req1 = "HEAD /media?uri=$encodedUri&t=$token HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n\r\n"
            out.write(req1.toByteArray(Charsets.US_ASCII))
            out.flush()

            assertThat(reader.readLine()).isEqualTo("HTTP/1.1 200 OK")
            val headers1 = mutableListOf<String>()
            var line = reader.readLine()
            while (!line.isNullOrBlank()) {
                headers1.add(line)
                line = reader.readLine()
            }
            assertThat(headers1).contains("Connection: keep-alive")

            // Second request on the same socket
            val req2 = "OPTIONS /mascot?uri=lumio&t=$token HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n" +
                "Connection: close\r\n\r\n"
            out.write(req2.toByteArray(Charsets.US_ASCII))
            out.flush()

            assertThat(reader.readLine()).isEqualTo("HTTP/1.1 200 OK")
        }
    }
}
