package org.lumio.core.platform.cast

import android.content.Context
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

class LocalMediaStreamingServerTest {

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
        server = LocalMediaStreamingServer(mockContext)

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

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "OPTIONS /media?uri=$encodedUri HTTP/1.1\r\n" +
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

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "GET /media?uri=$encodedUri HTTP/1.1\r\n" +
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

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "GET /media?uri=$encodedUri HTTP/1.1\r\n" +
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

        Socket("127.0.0.1", port).use { socket ->
            socket.soTimeout = 3000
            val out = socket.getOutputStream()
            val request = "GET /media?uri=$encodedUri HTTP/1.1\r\n" +
                "Host: 127.0.0.1:$port\r\n" +
                "Connection: close\r\n\r\n"
            out.write(request.toByteArray(Charsets.US_ASCII))
            out.flush()

            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val statusLine = reader.readLine()
            assertThat(statusLine).startsWith("HTTP/1.1 404")
        }
    }
}
