package org.lumio.feature.player.util

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import kotlin.math.min

/**
 * Lightweight, high-performance GIF89a animated encoder.
 * Encodes sequences of Android Bitmaps into standard looping GIF files with zero external dependencies.
 */
class AnimatedGifEncoder {

    private var width: Int = 0
    private var height: Int = 0
    private var delayMs: Int = 200 // 5 fps default
    private var repeatCount: Int = 0 // 0 = loop forever
    private val out = ByteArrayOutputStream()

    private var isStarted = false
    private var colorDepth = 8
    private var palSize = 256

    fun start(): Boolean {
        out.reset()
        writeString("GIF89a")
        isStarted = true
        return true
    }

    fun setDelay(ms: Int) {
        delayMs = ms
    }

    fun addFrame(bitmap: Bitmap): Boolean {
        if (!isStarted) return false

        width = bitmap.width
        height = bitmap.height

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // Build simple 256-color palette (quantization)
        val (indexedPixels, colorTable) = quantizeToIndexed(pixels)

        // Write Logical Screen Descriptor on first frame
        if (out.size() == 6) {
            writeLSD(colorTable)
            writeNetscapeExt()
        }

        writeGraphicCtrlExt()
        writeImageDesc()
        writeColorTable(colorTable)
        writeLzwData(indexedPixels, width, height)

        return true
    }

    fun finish(): ByteArray {
        if (isStarted) {
            out.write(0x3B) // GIF trailer
            isStarted = false
        }
        return out.toByteArray()
    }

    private fun quantizeToIndexed(pixels: IntArray): Pair<ByteArray, ByteArray> {
        val indexed = ByteArray(pixels.size)
        val paletteMap = mutableMapOf<Int, Int>()
        val colorTable = ByteArray(256 * 3)
        var nextColorIndex = 0

        for (i in pixels.indices) {
            val c = pixels[i]
            // Sample down to 5-bit RGB for fast palette bucket matching
            val r = (c shr 16) and 0xF8
            val g = (c shr 8) and 0xF8
            val b = c and 0xF8
            val key = (r shl 16) or (g shl 8) or b

            val idx = paletteMap.getOrPut(key) {
                if (nextColorIndex < 256) {
                    val assigned = nextColorIndex++
                    colorTable[assigned * 3] = r.toByte()
                    colorTable[assigned * 3 + 1] = g.toByte()
                    colorTable[assigned * 3 + 2] = b.toByte()
                    assigned
                } else {
                    // Fallback to closest existing color bucket
                    (key and 0xFF) % 256
                }
            }
            indexed[i] = idx.toByte()
        }
        return Pair(indexed, colorTable)
    }

    private fun writeLSD(colorTable: ByteArray) {
        writeShort(width)
        writeShort(height)
        out.write(0x80 or 0x70 or (colorDepth - 1)) // Global color table flag + resolution
        out.write(0) // Background color index
        out.write(0) // Pixel aspect ratio
        out.write(colorTable)
    }

    private fun writeNetscapeExt() {
        out.write(0x21) // Extension
        out.write(0xFF) // App extension
        out.write(11) // Block size
        writeString("NETSCAPE2.0")
        out.write(3) // Sub-block size
        out.write(1) // Loop sub-block
        writeShort(repeatCount)
        out.write(0) // Terminator
    }

    private fun writeGraphicCtrlExt() {
        out.write(0x21) // Extension
        out.write(0xF9) // Graphic control
        out.write(4) // Block size
        out.write(0) // Disposal: no action
        val delayHundredths = (delayMs / 10).coerceAtLeast(2)
        writeShort(delayHundredths)
        out.write(0) // Transparent color index
        out.write(0) // Terminator
    }

    private fun writeImageDesc() {
        out.write(0x2C) // Image separator
        writeShort(0) // Left
        writeShort(0) // Top
        writeShort(width)
        writeShort(height)
        out.write(0x80 or (colorDepth - 1)) // Local color table flag + size
    }

    private fun writeColorTable(colorTable: ByteArray) {
        out.write(colorTable)
    }

    private fun writeLzwData(pixels: ByteArray, width: Int, height: Int) {
        val minCodeSize = 8
        out.write(minCodeSize)

        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1

        val buffer = ByteArrayOutputStream()
        var curBits = 0
        var curVal = 0

        fun writeBits(code: Int, bits: Int) {
            curVal = curVal or (code shl curBits)
            curBits += bits
            while (curBits >= 8) {
                buffer.write(curVal and 0xFF)
                curVal = curVal shr 8
                curBits -= 8
            }
        }

        fun flushBits() {
            if (curBits > 0) {
                buffer.write(curVal and 0xFF)
                curBits = 0
                curVal = 0
            }
        }

        var codeSize = minCodeSize + 1
        var maxCode = (1 shl codeSize) - 1
        var nextCode = eoiCode + 1

        writeBits(clearCode, codeSize)

        var prefix = pixels[0].toInt() and 0xFF
        val dict = HashMap<Long, Int>()

        for (i in 1 until pixels.size) {
            val suffix = pixels[i].toInt() and 0xFF
            val key = (prefix.toLong() shl 16) or suffix.toLong()

            val entry = dict[key]
            if (entry != null) {
                prefix = entry
            } else {
                writeBits(prefix, codeSize)
                if (nextCode < 4096) {
                    dict[key] = nextCode++
                    if (nextCode > maxCode && codeSize < 12) {
                        codeSize++
                        maxCode = (1 shl codeSize) - 1
                    }
                } else {
                    writeBits(clearCode, codeSize)
                    dict.clear()
                    codeSize = minCodeSize + 1
                    maxCode = (1 shl codeSize) - 1
                    nextCode = eoiCode + 1
                }
                prefix = suffix
            }
        }
        writeBits(prefix, codeSize)
        writeBits(eoiCode, codeSize)
        flushBits()

        // Write sub-blocks of max 255 bytes
        val lzwBytes = buffer.toByteArray()
        var offset = 0
        while (offset < lzwBytes.size) {
            val chunkSize = min(255, lzwBytes.size - offset)
            out.write(chunkSize)
            out.write(lzwBytes, offset, chunkSize)
            offset += chunkSize
        }
        out.write(0) // Block terminator
    }

    private fun writeShort(value: Int) {
        out.write(value and 0xFF)
        out.write((value shr 8) and 0xFF)
    }

    private fun writeString(s: String) {
        for (i in s.indices) {
            out.write(s[i].code)
        }
    }
}
