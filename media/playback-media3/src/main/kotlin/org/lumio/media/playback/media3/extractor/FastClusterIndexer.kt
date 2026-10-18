package org.lumio.media.playback.media3.extractor

import android.content.Context
import android.net.Uri
import org.lumio.core.logging.LumioLog
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

private const val TAG = "FastClusterIndexer"

data class ClusterIndex(
    val timesUs: LongArray,
    val positions: LongArray,
    val durationUs: Long,
    val firstClusterPosition: Long,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ClusterIndex) return false
        return durationUs == other.durationUs &&
            firstClusterPosition == other.firstClusterPosition &&
            timesUs.contentEquals(other.timesUs) &&
            positions.contentEquals(other.positions)
    }

    override fun hashCode(): Int {
        var result = timesUs.contentHashCode()
        result = 31 * result + positions.contentHashCode()
        result = 31 * result + durationUs.hashCode()
        result = 31 * result + firstClusterPosition.hashCode()
        return result
    }
}

object ClusterIndexCache {
    private const val MAX_ENTRIES = 32
    private val cache = object : LinkedHashMap<String, ClusterIndex>(MAX_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ClusterIndex>?): Boolean {
            return size > MAX_ENTRIES
        }
    }

    @Synchronized
    fun get(key: String): ClusterIndex? = cache[key]

    @Synchronized
    fun put(key: String, index: ClusterIndex) {
        cache[key] = index
    }

    @Synchronized
    fun clear() {
        cache.clear()
    }
}

object FastClusterIndexer {

    fun index(file: File): ClusterIndex? {
        if (!file.exists() || !file.canRead()) return null
        val cacheKey = file.absolutePath
        ClusterIndexCache.get(cacheKey)?.let { return it }

        var raf: RandomAccessFile? = null
        try {
            raf = RandomAccessFile(file, "r")
            val ch = raf.channel
            val result = scanClusters(ch, ch.size())
            if (result != null) {
                ClusterIndexCache.put(cacheKey, result)
            }
            return result
        } catch (e: Exception) {
            LumioLog.w(TAG, "FastClusterIndexer failed for file=${file.absolutePath}: ${e.message}")
            return null
        } finally {
            try { raf?.close() } catch (ignored: Exception) {}
        }
    }

    fun index(context: Context, uri: Uri): ClusterIndex? {
        val cacheKey = uri.toString()
        ClusterIndexCache.get(cacheKey)?.let { return it }

        if (uri.scheme == "file" || (uri.scheme == null && uri.path != null)) {
            val path = uri.path ?: uri.toString()
            val file = File(path.removePrefix("file://"))
            val result = index(file)
            if (result != null) {
                ClusterIndexCache.put(cacheKey, result)
                return result
            }
        }

        val startTime = System.currentTimeMillis()
        var fis: FileInputStream? = null
        var pfd: android.os.ParcelFileDescriptor? = null

        try {
            if (uri.scheme == "content") {
                pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
                fis = FileInputStream(pfd.fileDescriptor)
                val ch = fis.channel
                val fileLength = ch.size()
                if (fileLength <= 0L) return null

                val result = scanClusters(ch, fileLength)
                if (result != null) {
                    ClusterIndexCache.put(cacheKey, result)
                    val elapsed = System.currentTimeMillis() - startTime
                    LumioLog.i(
                        TAG,
                        "FastClusterIndexer: Indexed ${result.timesUs.size} clusters in ${elapsed}ms for uri=$uri " +
                            "(duration=${result.durationUs / 1000}ms, firstClusterPos=${result.firstClusterPosition})"
                    )
                }
                return result
            }
            return null
        } catch (e: Exception) {
            LumioLog.w(TAG, "FastClusterIndexer failed for uri=$uri: ${e.message}")
            return null
        } finally {
            try { fis?.close() } catch (ignored: Exception) {}
            try { pfd?.close() } catch (ignored: Exception) {}
        }
    }

    internal fun scanClusters(channel: FileChannel, fileLength: Long): ClusterIndex? {
        val timesList = LongArrayList(512)
        val posList = LongArrayList(512)
        var maxTimeUs = 0L
        val scanBuf = ByteBuffer.allocate(64 * 1024)

        // Phase 1: Locate first cluster by scanning the initial segment (up to 4MB)
        val searchWindow = minOf(fileLength, 4 * 1024 * 1024L)
        val clusterOffset = findClusterHeader(channel, 0L, searchWindow, scanBuf)

        if (clusterOffset < 0L) return null
        val firstClusterPosition = clusterOffset

        // Phase 2: Hop from cluster to cluster using cluster sizes
        var currentOffset = clusterOffset
        val headerBuf = ByteBuffer.allocate(128)

        while (currentOffset < fileLength) {
            channel.position(currentOffset)
            headerBuf.clear()
            val r = channel.read(headerBuf)
            if (r < 4) break
            headerBuf.flip()

            val b0 = headerBuf.get().toInt() and 0xFF
            val b1 = headerBuf.get().toInt() and 0xFF
            val b2 = headerBuf.get().toInt() and 0xFF
            val b3 = headerBuf.get().toInt() and 0xFF

            if (b0 != 0x1F || b1 != 0x43 || b2 != 0xB6 || b3 != 0x75) {
                // Sync lost: search forward for next 0x1F43B675 signature (up to 4MB)
                val scanLen = minOf(fileLength - currentOffset, 4 * 1024 * 1024L)
                if (scanLen < 4) break
                val foundOffset = findClusterHeader(channel, currentOffset, scanLen, scanBuf)
                if (foundOffset >= 0L) {
                    currentOffset = foundOffset
                    continue
                } else {
                    break
                }
            }

            // Read Cluster size (EBML VINT)
            val (clusterSize, vintLen) = readVInt(headerBuf)
            if (vintLen <= 0) break

            // Parse EBML sub-elements inside the cluster header to locate Timecode (EBML ID 0xE7)
            var timecodeUs: Long? = null
            while (headerBuf.hasRemaining()) {
                val (elemId, idLen) = readEbmlId(headerBuf)
                if (idLen <= 0) break
                val (elemSize, sizeLen) = readVInt(headerBuf)
                if (sizeLen <= 0 || elemSize < 0L || elemSize == Long.MAX_VALUE) break

                if (elemId == 0xE7L) {
                    if (elemSize in 1..8 && headerBuf.remaining() >= elemSize.toInt()) {
                        var tcVal = 0L
                        for (b in 0 until elemSize.toInt()) {
                            tcVal = (tcVal shl 8) or (headerBuf.get().toLong() and 0xFFL)
                        }
                        timecodeUs = tcVal * 1000L // Default TimecodeScale is 1ms = 1000us
                    }
                    break
                } else {
                    // Skip over non-timecode elements (e.g. PrevSize 0xAB, Position 0xA7) if they fit in headerBuf
                    val sizeInt = elemSize.toInt()
                    if (elemSize in 0..headerBuf.remaining().toLong()) {
                        headerBuf.position(headerBuf.position() + sizeInt)
                    } else {
                        // Element (e.g. SimpleBlock/BlockGroup) extends beyond headerBuf
                        break
                    }
                }
            }

            if (timecodeUs != null) {
                timesList.add(timecodeUs)
                posList.add(currentOffset)
                if (timecodeUs > maxTimeUs) {
                    maxTimeUs = timecodeUs
                }
            }

            if (clusterSize > 0L && clusterSize != Long.MAX_VALUE) {
                val nextOffset = currentOffset + 4 + vintLen + clusterSize
                if (nextOffset <= currentOffset) {
                    currentOffset += 4 + vintLen
                } else {
                    currentOffset = nextOffset
                }
            } else {
                currentOffset += 4 + vintLen
            }
        }

        if (timesList.isEmpty) return null

        return ClusterIndex(
            timesUs = timesList.toLongArray(),
            positions = posList.toLongArray(),
            durationUs = maxTimeUs,
            firstClusterPosition = firstClusterPosition,
        )
    }

    private fun readEbmlId(buffer: ByteBuffer): Pair<Long, Int> {
        if (!buffer.hasRemaining()) return Pair(-1L, 0)
        val first = buffer.get().toInt() and 0xFF
        var mask = 0x80
        var len = 0
        for (i in 1..4) {
            if ((first and mask) != 0) {
                len = i
                break
            }
            mask = mask shr 1
        }
        if (len == 0) return Pair(-1L, 0)

        var value = first.toLong()
        for (i in 1 until len) {
            if (!buffer.hasRemaining()) return Pair(-1L, 0)
            val b = buffer.get().toInt() and 0xFF
            value = (value shl 8) or b.toLong()
        }
        return Pair(value, len)
    }

    private fun readVInt(buffer: ByteBuffer): Pair<Long, Int> {
        if (!buffer.hasRemaining()) return Pair(-1L, 0)
        val first = buffer.get().toInt() and 0xFF
        var mask = 0x80
        var len = 0
        for (i in 1..8) {
            if ((first and mask) != 0) {
                len = i
                break
            }
            mask = mask shr 1
        }
        if (len == 0) return Pair(-1L, 0)

        var value = (first and (mask - 1)).toLong()
        var isAllOnes = (first and (mask - 1)) == (mask - 1)

        for (i in 1 until len) {
            if (!buffer.hasRemaining()) return Pair(-1L, 0)
            val b = buffer.get().toInt() and 0xFF
            value = (value shl 8) or b.toLong()
            if (b != 0xFF) isAllOnes = false
        }

        val finalValue = if (isAllOnes) -1L else value
        return Pair(finalValue, len)
    }

    private fun findClusterHeader(
        channel: FileChannel,
        startOffset: Long,
        maxScan: Long,
        buffer: ByteBuffer,
    ): Long {
        var scanned = 0L
        var current = startOffset
        val targetLimit = maxScan
        if (targetLimit < 4) return -1L

        while (scanned < targetLimit) {
            val toRead = minOf(buffer.capacity().toLong(), targetLimit - scanned).toInt()
            buffer.clear()
            buffer.limit(toRead)
            channel.position(current)
            var bytesRead = 0
            while (buffer.hasRemaining()) {
                val r = channel.read(buffer)
                if (r < 0) break
                bytesRead += r
            }
            buffer.flip()
            if (bytesRead < 4) return -1L

            val array = buffer.array()
            for (i in 0 until bytesRead - 3) {
                if (array[i] == 0x1F.toByte() &&
                    array[i + 1] == 0x43.toByte() &&
                    array[i + 2] == 0xB6.toByte() &&
                    array[i + 3] == 0x75.toByte()
                ) {
                    return current + i
                }
            }

            val step = if (bytesRead > 3) bytesRead - 3 else bytesRead
            current += step
            scanned += step
            if (bytesRead < toRead) break
        }
        return -1L
    }

    private class LongArrayList(initialCapacity: Int = 256) {
        var data = LongArray(initialCapacity)
        var size = 0

        val isEmpty: Boolean get() = size == 0

        fun add(element: Long) {
            if (size == data.size) {
                data = data.copyOf(data.size * 2)
            }
            data[size++] = element
        }

        fun toLongArray(): LongArray = data.copyOf(size)
    }
}
