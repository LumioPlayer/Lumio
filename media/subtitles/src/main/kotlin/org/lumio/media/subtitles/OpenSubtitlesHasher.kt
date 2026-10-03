package org.lumio.media.subtitles

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Computes the 64-bit OpenSubtitles file hash (little-endian sum of first 64KB + last 64KB + file size).
 * Reference: https://trac.opensubtitles.org/projects/opensubtitles/wiki/HashSourceCodes
 */
object OpenSubtitlesHasher {
    private const val CHUNK_SIZE = 65536L // 64 KB

    fun computeHash(file: File): String? {
        if (!file.exists() || !file.isFile || file.length() < CHUNK_SIZE) return null
        return try {
            val length = file.length()
            var headSum = 0L
            var tailSum = 0L

            RandomAccessFile(file, "r").use { raf ->
                headSum = readLittleEndianLongs(raf, 0L, CHUNK_SIZE)
                tailSum = readLittleEndianLongs(raf, maxOf(0L, length - CHUNK_SIZE), CHUNK_SIZE)
            }

            val checksum = length + headSum + tailSum
            String.format(java.util.Locale.US, "%016x", checksum)
        } catch (_: Throwable) {
            null
        }
    }

    private fun readLittleEndianLongs(raf: RandomAccessFile, offset: Long, size: Long): Long {
        raf.seek(offset)
        val buffer = ByteArray(size.toInt())
        raf.readFully(buffer)
        val byteBuf = ByteBuffer.wrap(buffer).order(ByteOrder.LITTLE_ENDIAN)
        var sum = 0L
        while (byteBuf.hasRemaining()) {
            sum += byteBuf.long
        }
        return sum
    }
}
