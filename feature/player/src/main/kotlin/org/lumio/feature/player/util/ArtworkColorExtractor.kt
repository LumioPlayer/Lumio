package org.lumio.feature.player.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ArtworkPalette(
    val dominantColor: Color,
    val secondaryColor: Color,
    val darkBaseColor: Color,
    val isLight: Boolean,
)

object ArtworkColorExtractor {

    private val paletteCache = LruCache<String, ArtworkPalette>(64)

    val DefaultPalette = ArtworkPalette(
        dominantColor = Color(0xFF334155),
        secondaryColor = Color(0xFF1E293B),
        darkBaseColor = Color(0xFF0F172A),
        isLight = false,
    )

    fun getCached(uri: String?): ArtworkPalette? {
        if (uri.isNullOrBlank()) return DefaultPalette
        return paletteCache.get(uri)
    }

    suspend fun extract(context: Context, uri: String?): ArtworkPalette = withContext(Dispatchers.IO) {
        if (uri.isNullOrBlank()) return@withContext DefaultPalette

        paletteCache.get(uri)?.let { return@withContext it }

        var bitmap: Bitmap? = null

        val parsedUri = try {
            if (uri.startsWith("/")) Uri.fromFile(File(uri)) else Uri.parse(uri)
        } catch (_: Exception) {
            null
        }

        // 1. Android Q+ MediaStore thumbnail loader (works seamlessly for audio & video URIs)
        if (parsedUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                bitmap = context.contentResolver.loadThumbnail(parsedUri, Size(128, 128), null)
            } catch (_: Exception) {
                // Fallback to retriever below
            }
        }

        // 2. MediaMetadataRetriever embedded picture fallback for ID3 tags, FLAC, M4A
        if (bitmap == null && parsedUri != null) {
            val retriever = MediaMetadataRetriever()
            try {
                if (parsedUri.scheme == "file" || parsedUri.scheme == null) {
                    retriever.setDataSource(parsedUri.path)
                } else {
                    retriever.setDataSource(context, parsedUri)
                }
                val embedded = retriever.embeddedPicture
                if (embedded != null) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(embedded, 0, embedded.size, opts)
                    val sample = calculateInSampleSize(opts, 128, 128)
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    bitmap = BitmapFactory.decodeByteArray(embedded, 0, embedded.size, decodeOpts)
                }
            } catch (_: Exception) {
                // Continue to Coil
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                    // Ignored
                }
            }
        }

        // 3. Fallback to application Coil imageLoader (handles local images, covers, web URLs)
        if (bitmap == null) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(uri)
                    .size(128, 128)
                    .allowHardware(false)
                    .build()

                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val drawable = result.drawable
                    bitmap = if (drawable is BitmapDrawable) {
                        drawable.bitmap
                    } else {
                        val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        drawable.setBounds(0, 0, 128, 128)
                        drawable.draw(canvas)
                        bmp
                    }
                }
            } catch (_: Exception) {
                // Fallback gracefully
            }
        }

        if (bitmap != null) {
            try {
                val palette = extractFromBitmap(bitmap)
                paletteCache.put(uri, palette)
                return@withContext palette
            } catch (_: Throwable) {
                // Fallback to default
            }
        }

        DefaultPalette
    }

    private fun extractFromBitmap(rawBitmap: Bitmap): ArtworkPalette {
        val safeBitmap = try {
            val softwareBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && rawBitmap.config == Bitmap.Config.HARDWARE) {
                rawBitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return DefaultPalette
            } else {
                rawBitmap
            }
            if (softwareBitmap.width > 128 || softwareBitmap.height > 128) {
                Bitmap.createScaledBitmap(softwareBitmap, 128, 128, true)
            } else {
                softwareBitmap
            }
        } catch (_: Throwable) {
            return DefaultPalette
        }

        val width = safeBitmap.width
        val height = safeBitmap.height
        val pixels = try {
            val p = IntArray(width * height)
            safeBitmap.getPixels(p, 0, width, 0, 0, width, height)
            p
        } catch (_: Throwable) {
            return DefaultPalette
        }

        val histogram = IntArray(32768)
        var validPixelCount = 0
        var monochromePixelCount = 0

        val hsv = FloatArray(3)

        for (pixel in pixels) {
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < 128) continue

            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF

            // Check if monochromatic
            val maxDiff = maxOf(Math.abs(r - g), Math.abs(r - b), Math.abs(g - b))
            if (maxDiff < 14) {
                monochromePixelCount++
            }

            // 5-bit quantization
            val r5 = r ushr 3
            val g5 = g ushr 3
            val b5 = b ushr 3
            val binKey = (r5 shl 10) or (g5 shl 5) or b5

            histogram[binKey]++
            validPixelCount++
        }

        if (validPixelCount == 0) return DefaultPalette

        // Monochromatic / Grayscale detection: >85% of pixels have near-zero saturation
        val isMonochrome = (monochromePixelCount.toFloat() / validPixelCount.toFloat()) > 0.85f

        if (isMonochrome) {
            val slateAccent = Color(0xFF8FA8BF)
            val slateSecondary = Color(0xFF677B8C)
            val darkBase = Color(0xFF101317)
            return ArtworkPalette(
                dominantColor = slateAccent,
                secondaryColor = slateSecondary,
                darkBaseColor = darkBase,
                isLight = false,
            )
        }

        var highestScore = -1f
        var bestBinKey = -1
        var dominantBinKey = -1
        var maxAreaWeight = -1f
        // Pass 1: find overall dominant non-extreme color by pixel mass
        for (binKey in 0 until 32768) {
            val count = histogram[binKey]
            if (count == 0) continue

            val r5 = (binKey ushr 10) and 0x1F
            val g5 = (binKey ushr 5) and 0x1F
            val b5 = binKey and 0x1F

            val r = (r5 shl 3) or (r5 ushr 2)
            val g = (g5 shl 3) or (g5 ushr 2)
            val b = (b5 shl 3) or (b5 ushr 2)

            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            val sat = hsv[1]
            val value = hsv[2]

            // Dominant color: exclude near-black and blown-out white, favor true dominant area
            if (value in 0.15f..0.92f && sat >= 0.08f) {
                // Weight slightly towards colorfulness without letting a 2-pixel anomaly win
                val areaWeight = count.toFloat() * (0.75f + sat * 0.25f)
                if (areaWeight > maxAreaWeight) {
                    maxAreaWeight = areaWeight
                    dominantBinKey = binKey
                }
            }

            // Vibrant accent: vivid colors that have at least moderate presence (>1% of valid pixels or >20 count)
            if (value in 0.25f..0.88f && sat in 0.25f..0.95f && count >= 8) {
                val satWeight = sat * 1.2f
                val valueSweetSpot = 1f - Math.abs(value - 0.55f) * 0.8f
                // Area presence is crucial: require logarithmic or proportional mass
                val score = kotlin.math.ln(count.toFloat() + 1f) * satWeight * valueSweetSpot
                if (score > highestScore) {
                    highestScore = score
                    bestBinKey = binKey
                }
            }
        }

        val chosenDominantBin = if (dominantBinKey != -1) dominantBinKey else (bestBinKey.takeIf { it != -1 } ?: 0)
        val chosenVibrantBin = if (bestBinKey != -1) bestBinKey else chosenDominantBin

        val domR5 = (chosenDominantBin ushr 10) and 0x1F
        val domG5 = (chosenDominantBin ushr 5) and 0x1F
        val domB5 = chosenDominantBin and 0x1F
        val domR = (domR5 shl 3) or (domR5 ushr 2)
        val domG = (domG5 shl 3) or (domG5 ushr 2)
        val domB = (domB5 shl 3) or (domB5 ushr 2)

        val vibR5 = (chosenVibrantBin ushr 10) and 0x1F
        val vibG5 = (chosenVibrantBin ushr 5) and 0x1F
        val vibB5 = chosenVibrantBin and 0x1F
        val vibR = (vibR5 shl 3) or (vibR5 ushr 2)
        val vibG = (vibG5 shl 3) or (vibG5 ushr 2)
        val vibB = (vibB5 shl 3) or (vibB5 ushr 2)

        val dominant = Color(domR, domG, domB)
        val vibrant = Color(vibR, vibG, vibB)

        // Contrast-safe ambient base: deeply tinted near-black keeping the dominant hue
        val baseR = (dominant.red * 255f * 0.12f).toInt().coerceIn(10, 26)
        val baseG = (dominant.green * 255f * 0.12f).toInt().coerceIn(12, 28)
        val baseB = (dominant.blue * 255f * 0.12f).toInt().coerceIn(14, 32)
        val darkBase = Color(baseR, baseG, baseB)

        val luminance = 0.299f * dominant.red + 0.587f * dominant.green + 0.114f * dominant.blue

        return ArtworkPalette(
            dominantColor = dominant,
            secondaryColor = vibrant,
            darkBaseColor = darkBase,
            isLight = luminance > 0.65f,
        )
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}

@Composable
fun rememberArtworkPalette(artUri: String?): ArtworkPalette {
    val context = LocalContext.current
    var palette by remember(artUri) {
        mutableStateOf(ArtworkColorExtractor.getCached(artUri) ?: ArtworkColorExtractor.DefaultPalette)
    }

    LaunchedEffect(artUri) {
        palette = ArtworkColorExtractor.extract(context, artUri)
    }

    return palette
}
