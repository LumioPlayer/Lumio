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
        dominantColor = Color(0xFF3D8BFF),
        secondaryColor = Color(0xFF1D5BBF),
        darkBaseColor = Color(0xFF0D1117),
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
            } catch (_: Exception) {
                // Fallback to default
            }
        }

        DefaultPalette
    }

    private fun extractFromBitmap(bitmap: Bitmap): ArtworkPalette {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var totalR = 0L
        var totalG = 0L
        var totalB = 0L
        var validPixelCount = 0

        var maxSat = -1f
        var vibrantColor = 0

        val hsv = FloatArray(3)

        for (pixel in pixels) {
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha < 128) continue

            val r = (pixel ushr 16) and 0xFF
            val g = (pixel ushr 8) and 0xFF
            val b = pixel and 0xFF

            android.graphics.Color.colorToHSV(pixel, hsv)
            val sat = hsv[1]
            val value = hsv[2]

            // Ignore extreme near-black and blown-out highlights for dominant colorful tone
            if (value > 0.15f && value < 0.92f && sat > 0.10f) {
                totalR += r
                totalG += g
                totalB += b
                validPixelCount++

                if (sat > maxSat) {
                    maxSat = sat
                    vibrantColor = pixel
                }
            }
        }

        val dominant = if (validPixelCount > 0) {
            val avgR = (totalR / validPixelCount).toInt().coerceIn(0, 255)
            val avgG = (totalG / validPixelCount).toInt().coerceIn(0, 255)
            val avgB = (totalB / validPixelCount).toInt().coerceIn(0, 255)
            Color(avgR, avgG, avgB)
        } else {
            DefaultPalette.dominantColor
        }

        val vibrant = if (maxSat > 0.15f) {
            Color(vibrantColor)
        } else {
            dominant
        }

        // Generate deep ambient base color by heavily darkening the dominant tone
        val baseR = (dominant.red * 255 * 0.18f).toInt().coerceIn(10, 30)
        val baseG = (dominant.green * 255 * 0.18f).toInt().coerceIn(12, 35)
        val baseB = (dominant.blue * 255 * 0.18f).toInt().coerceIn(16, 45)
        val darkBase = Color(baseR, baseG, baseB)

        val luminance = (0.299 * dominant.red + 0.587 * dominant.green + 0.114 * dominant.blue)

        return ArtworkPalette(
            dominantColor = dominant,
            secondaryColor = vibrant,
            darkBaseColor = darkBase,
            isLight = luminance > 0.6,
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
