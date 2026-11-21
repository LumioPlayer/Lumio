package org.lumio.core.platform.cast

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import org.lumio.core.logging.LumioLog
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "LocalMediaStreamingServer"
private const val BUFFER_SIZE = 64 * 1024

@Singleton
class LocalMediaStreamingServer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    internal var bindAddressOverride: String? = null

    private fun resolveBindAddress(): String? = bindAddressOverride ?: getLocalIpAddress()

    private var serverSocket: ServerSocket? = null
    private var serverThread: Thread? = null
    private var clientExecutor: ExecutorService? = null
    private val activeClientSockets = ConcurrentHashMap.newKeySet<Socket>()

    @Volatile
    private var running = false

    @Volatile
    private var sessionToken: String? = null

    @Synchronized
    fun start(): Int {
        if (running && serverSocket != null && !serverSocket!!.isClosed) {
            return serverSocket!!.localPort
        }
        stop()

        val bindAddress = bindAddressOverride ?: "0.0.0.0"
        val localIp = getLocalIpAddress()
        if (localIp == null && bindAddressOverride == null) {
            LumioLog.w(TAG, "No LAN address available; refusing to start streaming server")
            return -1
        }

        val ss = ServerSocket(0, 50, InetAddress.getByName(bindAddress))
        ss.reuseAddress = true
        serverSocket = ss
        running = true
        val port = ss.localPort
        Log.d("CAST_DEBUG", "[3] Local HTTP Server Started: bindAddress=$bindAddress, port=$port, localIp=$localIp")

        val executor = Executors.newCachedThreadPool { r ->
            Thread(r, "StreamingClientWorker").apply { isDaemon = true }
        }
        clientExecutor = executor

        val thread = Thread({
            LumioLog.i(TAG, "LocalMediaStreamingServer started on port $port")
            while (running && !ss.isClosed) {
                try {
                    val clientSocket = ss.accept()
                    clientSocket.tcpNoDelay = true
                    activeClientSockets.add(clientSocket)
                    executor.execute {
                        try {
                            handleClient(clientSocket)
                        } catch (_: SocketException) {
                        } catch (e: Exception) {
                            LumioLog.w(TAG, "Error serving stream client: ${e.message}")
                        } finally {
                            try {
                                clientSocket.close()
                            } catch (_: Throwable) {}
                            activeClientSockets.remove(clientSocket)
                        }
                    }
                } catch (_: SocketException) {
                    break
                } catch (e: Exception) {
                    if (running) {
                        LumioLog.w(TAG, "Exception in server accept loop: ${e.message}")
                    }
                }
            }
            LumioLog.i(TAG, "LocalMediaStreamingServer accept loop terminated")
        }, "LocalMediaStreamingServer")
        thread.isDaemon = true
        serverThread = thread
        thread.start()

        return port
    }

    @Synchronized
    fun stop() {
        running = false
        try {
            serverSocket?.close()
        } catch (_: Throwable) {}
        serverSocket = null
        sessionToken = null

        activeClientSockets.forEach { socket ->
            try {
                socket.close()
            } catch (_: Throwable) {}
        }
        activeClientSockets.clear()

        clientExecutor?.shutdownNow()
        clientExecutor = null

        serverThread?.interrupt()
        serverThread = null
    }

    fun isRunning(): Boolean = running && serverSocket != null && !serverSocket!!.isClosed

    fun getPort(): Int? = if (isRunning()) serverSocket?.localPort else null

    fun getLocalIpAddress(): String? {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                if (connectivityManager != null) {
                    val activeNetwork = connectivityManager.activeNetwork
                    if (activeNetwork != null) {
                        val caps = connectivityManager.getNetworkCapabilities(activeNetwork)
                        val linkProps = connectivityManager.getLinkProperties(activeNetwork)
                        if (caps != null && linkProps != null) {
                            val isVpn = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                            val isCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                            val ifaceName = linkProps.interfaceName?.lowercase().orEmpty()
                            val isCellularName = ifaceName.contains("rmnet") || ifaceName.contains("ccmni") || ifaceName.contains("cellular")
                            if (!isVpn && !isCellular && !isCellularName) {
                                for (linkAddress in linkProps.linkAddresses) {
                                    val address = linkAddress.address
                                    if (address is Inet4Address && !address.isLoopbackAddress && !address.isLinkLocalAddress) {
                                        return address.hostAddress
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "ConnectivityManager IP resolution failed: ${e.message}")
        }

        try {
            val interfaces = Collections.list(NetworkInterface.getNetworkInterfaces())
            val nonLoopbackIpv4 = mutableListOf<Pair<String, Inet4Address>>()
            val ignoredPrefixesOrKeywords = listOf("tun", "tap", "dummy", "p2p", "ppp", "vboxnet", "rmnet", "ccmni")

            for (iface in interfaces) {
                if (iface.isLoopback || !iface.isUp || iface.isVirtual) continue
                val nameLower = iface.name.lowercase()
                if (ignoredPrefixesOrKeywords.any { nameLower.contains(it) }) continue

                val addresses = Collections.list(iface.inetAddresses)
                for (addr in addresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        nonLoopbackIpv4.add(iface.name to addr)
                    }
                }
            }

            val wifiAddr = nonLoopbackIpv4.firstOrNull { (name, _) ->
                name.startsWith("wlan", ignoreCase = true) || name.startsWith("ap", ignoreCase = true)
            }?.second

            if (wifiAddr != null) {
                return wifiAddr.hostAddress
            }

            val ethAddr = nonLoopbackIpv4.firstOrNull { (name, _) ->
                name.startsWith("eth", ignoreCase = true)
            }?.second

            if (ethAddr != null) {
                return ethAddr.hostAddress
            }

            return nonLoopbackIpv4.firstOrNull()?.second?.hostAddress
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to resolve local IP: ${e.message}")
            return null
        }
    }

    fun getStreamUrl(mediaUri: String): String? = buildUrl("media", mediaUri)

    fun getArtworkUrl(mediaUri: String): String? = buildUrl("artwork", mediaUri)

    private fun findSubtitleFile(videoPathOrUri: String): File? {
        val filePath = if (videoPathOrUri.startsWith("file://")) videoPathOrUri.removePrefix("file://") else videoPathOrUri
        val file = File(filePath)
        if (file.exists() && file.isFile && (file.extension.equals("srt", true) || file.extension.equals("vtt", true))) {
            return if (file.canRead()) file else null
        }
        val parent = file.parentFile ?: return null
        if (!parent.exists() || !parent.isDirectory) return null
        val baseName = file.nameWithoutExtension
        val exts = listOf("srt", "vtt", "SRT", "VTT")
        for (ext in exts) {
            val candidate = File(parent, "$baseName.$ext")
            if (candidate.exists() && candidate.canRead()) return candidate
            val enCandidate = File(parent, "$baseName.en.$ext")
            if (enCandidate.exists() && enCandidate.canRead()) return enCandidate
        }
        return null
    }

    fun hasSubtitles(mediaUri: String): Boolean {
        if (mediaUri.isBlank()) return false
        if (mediaUri.startsWith("content://")) {
            return runCatching {
                val parsed = Uri.parse(mediaUri)
                context.contentResolver.openInputStream(parsed)?.use { true } ?: false
            }.getOrDefault(false)
        }
        val subFile = findSubtitleFile(mediaUri)
        return subFile != null && subFile.exists() && subFile.canRead() && subFile.length() > 0L
    }

    fun getSubtitleUrl(mediaUri: String, track: String? = null): String? {
        if (!hasSubtitles(mediaUri)) return null
        val base = buildUrl("subtitles", mediaUri) ?: return null
        return if (track != null) {
            "$base&track=${URLEncoder.encode(track, "UTF-8")}"
        } else {
            base
        }
    }

    private fun buildUrl(endpoint: String, mediaUri: String): String? {
        val port = getPort() ?: return null
        val ip = resolveBindAddress() ?: return null
        val token = ensureSessionToken()
        val encodedUri = URLEncoder.encode(mediaUri, "UTF-8")
        return "http://$ip:$port/$endpoint?uri=$encodedUri&t=$token"
    }

    @Synchronized
    private fun ensureSessionToken(): String =
        sessionToken ?: newSessionToken().also { sessionToken = it }

    private fun newSessionToken(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun handleClient(socket: Socket) {
        val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
        val requestLine = reader.readLine() ?: return
        if (requestLine.isBlank()) return

        val parts = requestLine.split(" ")
        if (parts.size < 2) return
        val method = parts[0].uppercase()
        val path = parts[1]

        var rangeHeader: String? = null
        var line: String? = reader.readLine()
        while (!line.isNullOrBlank()) {
            if (line.startsWith("Range:", ignoreCase = true)) {
                rangeHeader = line.substringAfter(":").trim()
            }
            line = reader.readLine()
        }

        val clientIp = socket.inetAddress?.hostAddress
        Log.d("CAST_DEBUG", "[4] Media Load Request Sent: Chromecast connected: method=$method, path=$path, range=$rangeHeader, clientIp=$clientIp")

        val expectedToken = sessionToken
        val providedToken = path.substringAfter("t=", "").substringBefore('&')
        if (expectedToken == null || !MessageDigest.isEqual(
                expectedToken.toByteArray(Charsets.US_ASCII),
                providedToken.toByteArray(Charsets.US_ASCII),
            )
        ) {
            sendError(socket.getOutputStream(), 403, "Forbidden")
            return
        }

        if (method == "OPTIONS") {
            val response = "HTTP/1.1 200 OK\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Range, Content-Type, Accept\r\n" +
                "Access-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n" +
                "Access-Control-Max-Age: 86400\r\n" +
                "Content-Length: 0\r\n" +
                "Connection: close\r\n\r\n"
            val out = socket.getOutputStream()
            out.write(response.toByteArray(Charsets.US_ASCII))
            out.flush()
            return
        }

        if (method != "GET" && method != "HEAD") {
            sendError(socket.getOutputStream(), 405, "Method Not Allowed")
            return
        }

        if (path.startsWith("/artwork")) {
            serveArtwork(socket, method, path)
        } else if (path.startsWith("/subtitles")) {
            serveSubtitles(socket, method, path)
        } else if (path.startsWith("/media")) {
            val rawUri = path.substringAfter("uri=", "").substringBefore('&').takeIf { it.isNotBlank() }
            if (rawUri == null) {
                sendError(socket.getOutputStream(), 400, "Missing media uri parameter")
                return
            }

            val mediaUriString = try {
                URLDecoder.decode(rawUri, "UTF-8")
            } catch (_: Exception) {
                rawUri
            }

            serveMedia(socket, method, mediaUriString, rangeHeader)
        } else {
            sendError(socket.getOutputStream(), 404, "Not Found")
        }
    }

    private fun serveArtwork(socket: Socket, method: String, path: String) {
        val rawUri = path.substringAfter("uri=", "").substringBefore('&').takeIf { it.isNotBlank() }
        if (rawUri == null) {
            sendError(socket.getOutputStream(), 400, "Missing media uri parameter")
            return
        }

        val mediaUriString = try {
            URLDecoder.decode(rawUri, "UTF-8")
        } catch (_: Exception) {
            rawUri
        }

        val retriever = MediaMetadataRetriever()
        var pictureBytes: ByteArray? = null
        try {
            if (mediaUriString.startsWith("content://")) {
                retriever.setDataSource(context, Uri.parse(mediaUriString))
            } else {
                val filePath = if (mediaUriString.startsWith("file://")) mediaUriString.removePrefix("file://") else mediaUriString
                retriever.setDataSource(filePath)
            }
            pictureBytes = retriever.embeddedPicture
        } catch (_: Throwable) {
        } finally {
            try { retriever.release() } catch (_: Throwable) {}
        }

        if (pictureBytes != null && pictureBytes.isNotEmpty()) {
            val header = "HTTP/1.1 200 OK\r\n" +
                "Access-Control-Allow-Origin: *\r\n" +
                "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
                "Access-Control-Allow-Headers: Range, Content-Type, Accept\r\n" +
                "Access-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n" +
                "Content-Type: image/jpeg\r\n" +
                "Content-Length: ${pictureBytes.size}\r\n" +
                "Connection: close\r\n\r\n"
            val out = socket.getOutputStream()
            out.write(header.toByteArray(Charsets.US_ASCII))
            if (method == "GET") {
                out.write(pictureBytes)
            }
            out.flush()
        } else {
            sendError(socket.getOutputStream(), 404, "Artwork not found")
        }
    }

    private fun readSubtitleText(uriString: String): String? {
        return try {
            if (uriString.startsWith("content://")) {
                val parsedUri = Uri.parse(uriString)
                context.contentResolver.openInputStream(parsedUri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            } else {
                val filePath = if (uriString.startsWith("file://")) uriString.removePrefix("file://") else uriString
                val file = findSubtitleFile(filePath) ?: File(filePath)
                if (file.exists() && file.canRead()) {
                    file.readText(Charsets.UTF_8)
                } else null
            }
        } catch (e: Exception) {
            LumioLog.w(TAG, "Failed to read subtitle text from $uriString: ${e.message}")
            null
        }
    }

    private fun convertSrtToVtt(srtContent: String): String {
        val normalized = srtContent.replace("\r\n", "\n").replace("\r", "\n")
        val timestampRegex = Regex("""(\d{2}:\d{2}:\d{2}),(\d{3})\s*-->\s*(\d{2}:\d{2}:\d{2}),(\d{3})""")
        val convertedTimestamps = timestampRegex.replace(normalized) { matchResult ->
            "${matchResult.groupValues[1]}.${matchResult.groupValues[2]} --> ${matchResult.groupValues[3]}.${matchResult.groupValues[4]}"
        }
        val cleanContent = convertedTimestamps.trimStart('\uFEFF')
        return if (cleanContent.startsWith("WEBVTT")) {
            cleanContent
        } else {
            "WEBVTT\n\n$cleanContent"
        }
    }

    private fun serveSubtitles(socket: Socket, method: String, path: String) {
        val rawUri = path.substringAfter("uri=", "").substringBefore('&').takeIf { it.isNotBlank() }
        if (rawUri == null) {
            sendError(socket.getOutputStream(), 400, "Missing subtitle uri parameter")
            return
        }

        val subtitleUriString = try {
            URLDecoder.decode(rawUri, "UTF-8")
        } catch (_: Exception) {
            rawUri
        }

        val rawContent = readSubtitleText(subtitleUriString)
        if (rawContent == null) {
            sendError(socket.getOutputStream(), 404, "Subtitle resource not found")
            return
        }

        val vttContent = convertSrtToVtt(rawContent)
        val vttBytes = vttContent.toByteArray(Charsets.UTF_8)

        val header = "HTTP/1.1 200 OK\r\n" +
            "Access-Control-Allow-Origin: *\r\n" +
            "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
            "Access-Control-Allow-Headers: Range, Content-Type, Accept\r\n" +
            "Access-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n" +
            "Content-Type: text/vtt; charset=utf-8\r\n" +
            "Content-Length: ${vttBytes.size}\r\n" +
            "Connection: close\r\n\r\n"

        val out = socket.getOutputStream()
        out.write(header.toByteArray(Charsets.US_ASCII))
        if (method == "GET") {
            out.write(vttBytes)
        }
        out.flush()
    }

    private fun resolveContentUriFromPath(path: String): Uri? {
        return runCatching {
            val projection = arrayOf(MediaStore.MediaColumns._ID)
            val selection = "${MediaStore.MediaColumns.DATA} = ?"
            val selectionArgs = arrayOf(path)

            val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            context.contentResolver.query(videoUri, projection, selection, selectionArgs, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                    if (idIdx != -1) {
                        val id = cursor.getLong(idIdx)
                        return@runCatching ContentUris.withAppendedId(videoUri, id)
                    }
                }
            }

            val audioUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            context.contentResolver.query(audioUri, projection, selection, selectionArgs, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                    if (idIdx != -1) {
                        val id = cursor.getLong(idIdx)
                        return@runCatching ContentUris.withAppendedId(audioUri, id)
                    }
                }
            }
            null
        }.getOrNull()
    }

    private fun resolveContentLength(pfd: ParcelFileDescriptor, uri: Uri?): Long {
        val statSize = pfd.statSize
        if (statSize > 0L) return statSize

        val channelSize = runCatching {
            FileInputStream(pfd.fileDescriptor).channel.size()
        }.getOrNull() ?: 0L
        if (channelSize > 0L) return channelSize

        if (uri != null) {
            val querySize = runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.SIZE),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx != -1 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                    } else null
                }
            }.getOrNull()
            if (querySize != null && querySize > 0L) return querySize
        }
        return 0L
    }

    private fun serveMedia(socket: Socket, method: String, uriString: String, rangeHeader: String?) {
        val isContentUri = uriString.startsWith("content://")
        val isFileUri = uriString.startsWith("file://")
        var pfd: ParcelFileDescriptor? = null
        var localFile: File? = null
        var resolvedUri: Uri? = null

        try {
            if (isContentUri) {
                val parsedUri = runCatching { Uri.parse(uriString) }.getOrNull()
                resolvedUri = parsedUri
                pfd = parsedUri?.let { runCatching { context.contentResolver.openFileDescriptor(it, "r") }.getOrNull() }
                if (pfd == null) {
                    sendError(socket.getOutputStream(), 404, "Content resolver returned null descriptor")
                    return
                }
            } else {
                val filePath = if (isFileUri) uriString.removePrefix("file://") else uriString
                val file = File(filePath)
                if (file.exists() && file.canRead()) {
                    localFile = file
                } else {
                    val contentUri = resolveContentUriFromPath(filePath)
                    if (contentUri != null) {
                        resolvedUri = contentUri
                        pfd = runCatching { context.contentResolver.openFileDescriptor(contentUri, "r") }.getOrNull()
                    }
                    if (localFile == null && pfd == null) {
                        sendError(socket.getOutputStream(), 404, "File not found or unreadable")
                        return
                    }
                }
            }

            val totalLength = localFile?.length()?.takeIf { it > 0L }
                ?: pfd?.let { resolveContentLength(it, resolvedUri) }
                ?: 0L
            if (totalLength <= 0L) {
                sendError(socket.getOutputStream(), 404, "Empty media resource")
                return
            }

            val mimeType = if (resolvedUri != null) {
                runCatching { context.contentResolver.getType(resolvedUri) }.getOrNull()
                    ?: guessMimeType(uriString)
            } else {
                guessMimeType(uriString)
            }

            val out = BufferedOutputStream(socket.getOutputStream(), BUFFER_SIZE)

            if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                val rangeValue = rangeHeader.removePrefix("bytes=").trim()
                val (start, end) = when {
                    rangeValue.startsWith("-") -> {
                        val n = rangeValue.removePrefix("-").trim().toLongOrNull() ?: 0L
                        val computedStart = (totalLength - n).coerceAtLeast(0L)
                        computedStart to (totalLength - 1L)
                    }
                    rangeValue.endsWith("-") -> {
                        val s = rangeValue.removeSuffix("-").trim().toLongOrNull() ?: 0L
                        s to (totalLength - 1L)
                    }
                    rangeValue.contains("-") -> {
                        val parts = rangeValue.split("-", limit = 2)
                        val s = parts[0].trim().toLongOrNull() ?: 0L
                        val rawEnd = parts[1].trim().toLongOrNull() ?: (totalLength - 1L)
                        s to rawEnd.coerceAtMost(totalLength - 1L)
                    }
                    else -> {
                        0L to (totalLength - 1L)
                    }
                }

                if (start > end || start >= totalLength || start < 0L) {
                    val response = "HTTP/1.1 416 Range Not Satisfiable\r\n" +
                        "Access-Control-Allow-Origin: *\r\n" +
                        "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
                        "Access-Control-Allow-Headers: Range, Content-Type, Accept\r\n" +
                        "Access-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n" +
                        "Content-Range: bytes */$totalLength\r\n" +
                        "Connection: close\r\n\r\n"
                    out.write(response.toByteArray(Charsets.US_ASCII))
                    out.flush()
                    return
                }

                val contentLength = end - start + 1L
                val header = "HTTP/1.1 206 Partial Content\r\n" +
                    "Access-Control-Allow-Origin: *\r\n" +
                    "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
                    "Access-Control-Allow-Headers: Range, Content-Type, Accept\r\n" +
                    "Access-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n" +
                    "Content-Type: $mimeType\r\n" +
                    "Accept-Ranges: bytes\r\n" +
                    "Content-Range: bytes $start-$end/$totalLength\r\n" +
                    "Content-Length: $contentLength\r\n" +
                    "Connection: close\r\n\r\n"
                out.write(header.toByteArray(Charsets.US_ASCII))

                if (method == "GET") {
                    streamBytes(localFile, pfd, start, contentLength, out)
                }
                out.flush()
            } else {
                val header = "HTTP/1.1 200 OK\r\n" +
                    "Access-Control-Allow-Origin: *\r\n" +
                    "Access-Control-Allow-Methods: GET, HEAD, OPTIONS\r\n" +
                    "Access-Control-Allow-Headers: Range, Content-Type, Accept\r\n" +
                    "Access-Control-Expose-Headers: Content-Length, Content-Range, Accept-Ranges\r\n" +
                    "Content-Type: $mimeType\r\n" +
                    "Content-Length: $totalLength\r\n" +
                    "Accept-Ranges: bytes\r\n" +
                    "Connection: close\r\n\r\n"
                out.write(header.toByteArray(Charsets.US_ASCII))

                if (method == "GET") {
                    streamBytes(localFile, pfd, 0L, totalLength, out)
                }
                out.flush()
            }
        } finally {
            try {
                pfd?.close()
            } catch (_: Throwable) {}
        }
    }

    private fun streamBytes(
        file: File?,
        pfd: ParcelFileDescriptor?,
        offset: Long,
        length: Long,
        out: OutputStream,
    ) {
        val fis = file?.let { FileInputStream(it) }
            ?: pfd?.let { FileInputStream(it.fileDescriptor) }
            ?: return
        fis.use { input ->
            val channel = input.channel
            channel.position(offset)
            val buffer = ByteArray(BUFFER_SIZE)
            var remaining = length
            while (remaining > 0L) {
                val toRead = remaining.coerceAtMost(buffer.size.toLong()).toInt()
                val read = input.read(buffer, 0, toRead)
                if (read == -1) break
                out.write(buffer, 0, read)
                remaining -= read
            }
        }
    }

    private fun sendError(out: OutputStream, code: Int, message: String) {
        val response = "HTTP/1.1 $code $message\r\n" +
            "Content-Type: text/plain\r\n" +
            "Content-Length: ${message.length}\r\n" +
            "Connection: close\r\n\r\n" +
            message
        out.write(response.toByteArray(Charsets.US_ASCII))
        out.flush()
    }

    private fun guessMimeType(pathOrUri: String): String {
        val lower = pathOrUri.lowercase()
        return when {
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".flac") -> "audio/flac"
            lower.endsWith(".aac") -> "audio/aac"
            lower.endsWith(".m4a") -> "audio/mp4"
            lower.endsWith(".ogg") || lower.endsWith(".oga") || lower.endsWith(".opus") -> "audio/ogg"
            lower.endsWith(".wav") -> "audio/wav"
            lower.endsWith(".mkv") -> "video/x-matroska"
            lower.endsWith(".mp4") || lower.endsWith(".m4v") -> "video/mp4"
            lower.endsWith(".webm") -> "video/webm"
            lower.endsWith(".avi") -> "video/x-msvideo"
            lower.endsWith(".ts") -> "video/mp2t"
            else -> "video/mp4"
        }
    }
}
