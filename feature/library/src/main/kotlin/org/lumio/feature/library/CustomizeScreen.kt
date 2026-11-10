package org.lumio.feature.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.lumio.core.designsystem.component.topbar.LumioTopBar
import org.lumio.core.designsystem.component.wallpaper.LumioWallpaperPresets
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.appearance.ScrubberStyle
import org.lumio.core.model.appearance.TimeDisplayMode
import org.lumio.core.platform.storage.WallpaperStorageHelper
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences
import org.lumio.data.repository.UserDataRepository
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import javax.inject.Inject

enum class StudioTab(val title: String, val icon: ImageVector) {
    THEMES("Themes", Icons.Default.Palette),
    CREATE("Create", Icons.Default.AddCircleOutline),
}

enum class CanvasSource {
    GRADIENTS,
    PHOTO,
    SOLID_OLED,
}

@Serializable
data class LumioThemePackage(
    val version: Int = 4,
    val name: String,
    val author: String = "",
    val description: String = "",
    val themeV3: LumioThemeV3,
)

@Serializable
data class LumioThemeV3(
    val version: Int = 3,
    val name: String = "Custom Theme",
    val theme: String = "DARK",
    val pureBlackOled: Boolean = false,
    val accentHex: String? = null,
    val folderHex: String? = null,
    val gradientPreset: String? = null,
    val dimLevel: Float = 0.80f,
    val blurRadius: Float = 0f,
    val scrubberStyle: String = "CAPSULE",
    val timeDisplayMode: String = "ELAPSED_TOTAL",
    val wallpaperBase64: String? = null,
)

@Serializable
data class SavedCustomTheme(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "Custom Theme",
    val author: String = "",
    val title: String = name,
    val tag: String = if (author.isNotBlank()) "By $author" else "Custom",
    val createdAt: Long = System.currentTimeMillis(),
    val theme: String = "DARK",
    val pureBlackOled: Boolean = false,
    val accentHex: String = "#3B82F6",
    val folderHex: String? = "#71717A",
    val bgUri: String? = null,
    val gradientPreset: String? = null,
    val dimLevel: Float = 0.80f,
    val blurRadius: Float = 0f,
    val cardGlassmorphism: Boolean = false,
    val scrubberStyle: String = "CAPSULE",
    val timeDisplayMode: String = "ELAPSED_TOTAL",
    val previewColorsHex: List<String> = listOf("#3B82F6", "#71717A", "#18181B"),
) {
    constructor(
        id: String = java.util.UUID.randomUUID().toString(),
        name: String,
        author: String = "",
        appearance: org.lumio.data.datastore.model.AppearancePreferences,
        createdAt: Long = System.currentTimeMillis(),
    ) : this(
        id = id,
        name = name,
        author = author,
        title = name,
        tag = if (author.isNotBlank()) "By $author" else "Custom",
        createdAt = createdAt,
        theme = appearance.theme.name,
        pureBlackOled = appearance.pureBlackOled,
        accentHex = appearance.customAccentColorHex ?: "#3B82F6",
        folderHex = appearance.customFolderColorHex,
        bgUri = appearance.customBackgroundUri,
        gradientPreset = appearance.backgroundGradientPreset,
        dimLevel = appearance.backgroundDimLevel,
        blurRadius = appearance.backgroundBlurRadius,
        cardGlassmorphism = appearance.cardGlassmorphism,
        scrubberStyle = appearance.scrubberStyle.name,
        timeDisplayMode = appearance.timeDisplayMode.name,
        previewColorsHex = listOfNotNull(
            appearance.customAccentColorHex ?: "#3B82F6",
            appearance.customFolderColorHex ?: "#71717A",
            if (appearance.pureBlackOled) "#000000" else "#18181B",
        ),
    )
}

private val themeJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}

fun parseSavedThemes(json: String): List<SavedCustomTheme> {
    if (json.isBlank()) return emptyList()
    return runCatching {
        themeJson.decodeFromString<List<SavedCustomTheme>>(json)
    }.getOrDefault(emptyList())
}

fun parseThemePackage(content: String): LumioThemePackage? {
    val trimmed = content.trim()
    runCatching {
        return themeJson.decodeFromString<LumioThemePackage>(trimmed)
    }
    runCatching {
        val v3 = themeJson.decodeFromString<LumioThemeV3>(trimmed)
        return LumioThemePackage(version = 4, name = v3.name, author = "", description = "", themeV3 = v3)
    }
    val decoded = runCatching {
        String(android.util.Base64.decode(trimmed, android.util.Base64.DEFAULT), Charsets.UTF_8)
    }.getOrNull() ?: trimmed

    if (decoded.startsWith("lumio:v3:")) {
        val payload = decoded.removePrefix("lumio:v3:").trim()
        val jsonBytes = runCatching { android.util.Base64.decode(payload, android.util.Base64.DEFAULT) }.getOrNull()
        if (jsonBytes != null) {
            val jsonString = String(jsonBytes, Charsets.UTF_8)
            val v3 = runCatching { themeJson.decodeFromString<LumioThemeV3>(jsonString) }.getOrNull()
            if (v3 != null) {
                return LumioThemePackage(version = 4, name = v3.name, author = "", description = "", themeV3 = v3)
            }
        }
    }
    return null
}

fun serializeSavedThemes(themes: List<SavedCustomTheme>): String {
    return themeJson.encodeToString(themes)
}

data class DesignerTheme(
    val id: String,
    val title: String,
    val tag: String,
    val icon: ImageVector,
    val theme: ThemeConfig = ThemeConfig.DARK,
    val pureBlackOled: Boolean = false,
    val accentHex: String,
    val folderHex: String?,
    val gradientPreset: String?,
    val dimLevel: Float = 0.80f,
    val blurRadius: Float = 0f,
    val cardGlassmorphism: Boolean = false,
    val scrubberStyle: ScrubberStyle = ScrubberStyle.CAPSULE,
    val previewColors: List<Color>,
)

val CuratedThemes = listOf(
    DesignerTheme(
        id = "default",
        title = "Default",
        tag = "Lumio Classic",
        icon = Icons.Default.Palette,
        theme = ThemeConfig.DARK,
        pureBlackOled = false,
        accentHex = "#3B82F6",
        folderHex = "#71717A",
        gradientPreset = null,
        dimLevel = 0.80f,
        blurRadius = 0f,
        cardGlassmorphism = false,
        scrubberStyle = ScrubberStyle.CAPSULE,
        previewColors = listOf(Color(0xFF3B82F6), Color(0xFF71717A), Color(0xFF18181B)),
    ),
    DesignerTheme(
        id = "catppuccin",
        title = "Catppuccin",
        tag = "Cozy Pastel",
        icon = Icons.Default.Pets,
        theme = ThemeConfig.DARK,
        pureBlackOled = false,
        accentHex = "#CBA6F7",
        folderHex = "#89B4FA",
        gradientPreset = "CUSTOM:#1E1E2E,#313244,#181825",
        dimLevel = 0.70f,
        blurRadius = 12f,
        cardGlassmorphism = true,
        scrubberStyle = ScrubberStyle.CAPSULE,
        previewColors = listOf(Color(0xFFCBA6F7), Color(0xFF89B4FA), Color(0xFF1E1E2E)),
    ),
    DesignerTheme(
        id = "solarized_sunset",
        title = "Solarized Sunset",
        tag = "Warm Filmic",
        icon = Icons.Default.WbSunny,
        theme = ThemeConfig.DARK,
        pureBlackOled = false,
        accentHex = "#F59E0B",
        folderHex = "#EA580C",
        gradientPreset = "CUSTOM:#1C1917,#292524,#0C0A09",
        dimLevel = 0.75f,
        blurRadius = 10f,
        cardGlassmorphism = false,
        scrubberStyle = ScrubberStyle.CAPSULE,
        previewColors = listOf(Color(0xFFF59E0B), Color(0xFFEA580C), Color(0xFF1C1917)),
    ),
    DesignerTheme(
        id = "tokyo_night",
        title = "Tokyo Night",
        tag = "Neon City",
        icon = Icons.Default.NightsStay,
        theme = ThemeConfig.DARK,
        pureBlackOled = false,
        accentHex = "#7AA2F7",
        folderHex = "#BB9AF7",
        gradientPreset = "CUSTOM:#1A1B26,#24283B,#16161E",
        dimLevel = 0.75f,
        blurRadius = 12f,
        cardGlassmorphism = true,
        scrubberStyle = ScrubberStyle.CAPSULE,
        previewColors = listOf(Color(0xFF7AA2F7), Color(0xFFBB9AF7), Color(0xFF1A1B26)),
    ),
    DesignerTheme(
        id = "nord",
        title = "Nord",
        tag = "Arctic Minimal",
        icon = Icons.Default.AcUnit,
        theme = ThemeConfig.DARK,
        pureBlackOled = false,
        accentHex = "#88C0D0",
        folderHex = "#A3BE8C",
        gradientPreset = "CUSTOM:#2E3440,#3B4252,#434C5E",
        dimLevel = 0.70f,
        blurRadius = 12f,
        cardGlassmorphism = true,
        scrubberStyle = ScrubberStyle.CAPSULE,
        previewColors = listOf(Color(0xFF88C0D0), Color(0xFFA3BE8C), Color(0xFF2E3440)),
    ),
    DesignerTheme(
        id = "dracula",
        title = "Dracula",
        tag = "Vampire Gothic",
        icon = Icons.Default.AutoAwesome,
        theme = ThemeConfig.DARK,
        pureBlackOled = false,
        accentHex = "#BD93F9",
        folderHex = "#FF79C6",
        gradientPreset = "CUSTOM:#282A36,#44475A,#1E1F29",
        dimLevel = 0.80f,
        blurRadius = 8f,
        cardGlassmorphism = false,
        scrubberStyle = ScrubberStyle.CAPSULE,
        previewColors = listOf(Color(0xFFBD93F9), Color(0xFFFF79C6), Color(0xFF282A36)),
    ),
    DesignerTheme(
        id = "rose_pine",
        title = "Rosé Pine",
        tag = "Soho Romance",
        icon = Icons.Default.Spa,
        theme = ThemeConfig.DARK,
        pureBlackOled = false,
        accentHex = "#EBBCBA",
        folderHex = "#31748F",
        gradientPreset = "CUSTOM:#191724,#26233A,#1F1D2E",
        dimLevel = 0.75f,
        blurRadius = 10f,
        cardGlassmorphism = true,
        scrubberStyle = ScrubberStyle.CAPSULE,
        previewColors = listOf(Color(0xFFEBBCBA), Color(0xFF31748F), Color(0xFF191724)),
    ),
)

data class CanvasBackgroundPreset(
    val id: String,
    val title: String,
    val gradientPresetId: String?,
    val isOled: Boolean,
    val dim: Float,
    val blur: Float,
    val isGlass: Boolean,
    val previewColors: List<Color>,
)

val CanvasPresets = listOf(
    CanvasBackgroundPreset(
        id = "oled_black",
        title = "OLED Black",
        gradientPresetId = null,
        isOled = true,
        dim = 0.85f,
        blur = 0f,
        isGlass = false,
        previewColors = listOf(Color.Black, Color(0xFF111111)),
    ),
    CanvasBackgroundPreset(
        id = "mesh_dark",
        title = "Mesh Dark",
        gradientPresetId = "AMOLED_NEON",
        isOled = false,
        dim = 0.70f,
        blur = 10f,
        isGlass = false,
        previewColors = listOf(Color(0xFF030308), Color(0xFF0F0C29), Color(0xFF040B18)),
    ),
    CanvasBackgroundPreset(
        id = "midnight",
        title = "Midnight",
        gradientPresetId = "MIDNIGHT_PURPLE",
        isOled = false,
        dim = 0.75f,
        blur = 12f,
        isGlass = false,
        previewColors = listOf(Color(0xFF05010A), Color(0xFF19062B), Color(0xFF080112)),
    ),
    CanvasBackgroundPreset(
        id = "sunset_glow",
        title = "Sunset Glow",
        gradientPresetId = "SUNSET_EMBER",
        isOled = false,
        dim = 0.75f,
        blur = 14f,
        isGlass = false,
        previewColors = listOf(Color(0xFF0A0402), Color(0xFF280B04), Color(0xFF0E0302)),
    ),
    CanvasBackgroundPreset(
        id = "emerald_mist",
        title = "Emerald Mist",
        gradientPresetId = "EMERALD_NIGHT",
        isOled = false,
        dim = 0.75f,
        blur = 10f,
        isGlass = false,
        previewColors = listOf(Color(0xFF010A05), Color(0xFF062312), Color(0xFF021008)),
    ),
    CanvasBackgroundPreset(
        id = "glass",
        title = "Glass",
        gradientPresetId = "COSMIC_BLUE",
        isOled = false,
        dim = 0.60f,
        blur = 18f,
        isGlass = true,
        previewColors = listOf(Color(0xFF010610), Color(0xFF081A33), Color(0xFF030A18)),
    ),
)

private fun hsvToColor(hue: Float, saturation: Float = 0.9f, value: Float = 0.95f): Color {
    val hsv = floatArrayOf(hue, saturation.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun colorToHex(color: Color): String {
    val r = (color.red * 255).toInt().coerceIn(0, 255)
    val g = (color.green * 255).toInt().coerceIn(0, 255)
    val b = (color.blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

private fun compressWallpaperToBase64(context: Context, uriString: String): String? {
    return runCatching {
        val uri = android.net.Uri.parse(uriString)
        val inputStream = if (uri.scheme == "file") {
            val file = File(uri.path ?: return null)
            if (!file.exists()) return null
            FileInputStream(file)
        } else {
            context.contentResolver.openInputStream(uri)
        } ?: return null

        val bytes = inputStream.use { it.readBytes() }
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOptions)

        val maxDimension = 480
        var sampleSize = 1
        val maxSide = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
        while (maxSide / (sampleSize * 2) >= maxDimension) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions) ?: return null

        val scaled = if (maxOf(bitmap.width, bitmap.height) > maxDimension) {
            val scale = maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }

        val out = ByteArrayOutputStream()
        val format = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        scaled.compress(format, 60, out)
        android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
    }.getOrNull()
}

@HiltViewModel
class CustomizeViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = userDataRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = userDataRepository.getCachedPreferences(),
        )

    fun setTheme(theme: ThemeConfig) {
        viewModelScope.launch { userDataRepository.setTheme(theme) }
    }

    fun setCustomAccentColor(hex: String?) {
        viewModelScope.launch { userDataRepository.setCustomAccentColor(hex) }
    }

    fun setCustomFolderColor(hex: String?) {
        viewModelScope.launch { userDataRepository.setCustomFolderColor(hex) }
    }

    fun setCustomBackground(uri: String?, gradientPreset: String?, dimLevel: Float) {
        viewModelScope.launch { userDataRepository.setCustomBackground(uri, gradientPreset, dimLevel) }
    }

    fun setBackgroundDimLevel(dimLevel: Float) {
        viewModelScope.launch { userDataRepository.setBackgroundDimLevel(dimLevel) }
    }

    fun setBackgroundBlurRadius(radius: Float) {
        viewModelScope.launch { userDataRepository.setBackgroundBlurRadius(radius) }
    }

    fun setCardGlassmorphism(enabled: Boolean) {
        viewModelScope.launch { userDataRepository.setCardGlassmorphism(enabled) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { userDataRepository.setDynamicColor(enabled) }
    }

    fun setPureBlackOled(enabled: Boolean) {
        viewModelScope.launch { userDataRepository.setPureBlackOled(enabled) }
    }

    fun setScrubberStyle(style: ScrubberStyle) {
        viewModelScope.launch { userDataRepository.setScrubberStyle(style) }
    }

    fun setTimeDisplayMode(mode: TimeDisplayMode) {
        viewModelScope.launch { userDataRepository.setTimeDisplayMode(mode) }
    }

    fun setPlayerDockActions(actions: List<String>) {
        viewModelScope.launch { userDataRepository.setPlayerDockActions(actions) }
    }

    fun setShowTechnicalBadges(enabled: Boolean) {
        viewModelScope.launch { userDataRepository.setShowTechnicalBadges(enabled) }
    }

    fun applyThemePreset(theme: DesignerTheme) {
        viewModelScope.launch {
            userDataRepository.applyThemePreset(
                presetId = theme.id,
                theme = theme.theme,
                pureBlackOled = theme.pureBlackOled,
                accentHex = theme.accentHex,
                folderHex = theme.folderHex,
                bgUri = null,
                gradientPreset = theme.gradientPreset,
                dim = theme.dimLevel,
                blur = theme.blurRadius,
                glass = theme.cardGlassmorphism,
                scrubberStyle = theme.scrubberStyle,
            )
        }
    }

    fun applySavedTheme(theme: SavedCustomTheme) {
        viewModelScope.launch {
            val themeConfig = runCatching { ThemeConfig.valueOf(theme.theme) }.getOrDefault(ThemeConfig.DARK)
            val scrubber = runCatching { ScrubberStyle.valueOf(theme.scrubberStyle) }.getOrDefault(ScrubberStyle.CAPSULE)
            val timeMode = runCatching { TimeDisplayMode.valueOf(theme.timeDisplayMode) }.getOrDefault(TimeDisplayMode.ELAPSED_TOTAL)

            userDataRepository.applyThemePreset(
                presetId = theme.id,
                theme = themeConfig,
                pureBlackOled = theme.pureBlackOled,
                accentHex = theme.accentHex,
                folderHex = theme.folderHex,
                bgUri = theme.bgUri,
                gradientPreset = theme.gradientPreset,
                dim = theme.dimLevel,
                blur = theme.blurRadius,
                glass = false,
                scrubberStyle = scrubber,
            )
            userDataRepository.setTimeDisplayMode(timeMode)
        }
    }

    fun deleteSavedTheme(themeId: String) {
        viewModelScope.launch {
            val current = parseSavedThemes(preferences.value.appearance.savedThemesJson)
            val updated = current.filter { it.id != themeId }
            userDataRepository.setSavedThemes(serializeSavedThemes(updated))
        }
    }

    fun saveTheme(name: String, author: String = "") {
        viewModelScope.launch {
            val currentAppearance = preferences.value.appearance
            val currentSaved = parseSavedThemes(currentAppearance.savedThemesJson)
            val newSavedTheme = SavedCustomTheme(
                id = java.util.UUID.randomUUID().toString(),
                name = name,
                author = author,
                appearance = currentAppearance,
                createdAt = System.currentTimeMillis(),
            )
            val updated = currentSaved + newSavedTheme
            userDataRepository.setSavedThemes(serializeSavedThemes(updated))
        }
    }

    fun createThemePackage(
        context: Context,
        prefs: org.lumio.data.datastore.model.AppearancePreferences,
        name: String,
        author: String = "",
    ): LumioThemePackage {
        val wallpaperBase64 = prefs.customBackgroundUri?.let { uriStr ->
            compressWallpaperToBase64(context, uriStr)
        }
        val themeV3 = LumioThemeV3(
            version = 3,
            name = name,
            theme = prefs.theme.name,
            pureBlackOled = prefs.pureBlackOled,
            accentHex = prefs.customAccentColorHex,
            folderHex = prefs.customFolderColorHex,
            gradientPreset = prefs.backgroundGradientPreset,
            dimLevel = prefs.backgroundDimLevel,
            blurRadius = prefs.backgroundBlurRadius,
            scrubberStyle = prefs.scrubberStyle.name,
            timeDisplayMode = prefs.timeDisplayMode.name,
            wallpaperBase64 = wallpaperBase64,
        )
        return LumioThemePackage(version = 4, name = name, author = author, themeV3 = themeV3)
    }

    fun applyThemePackage(context: Context, pkg: LumioThemePackage) {
        applyThemeV3Internal(context, pkg.themeV3, pkg.author)
    }

    fun exportThemeCode(context: Context, prefs: org.lumio.data.datastore.model.AppearancePreferences): String {
        val wallpaperBase64 = prefs.customBackgroundUri?.let { uriStr ->
            compressWallpaperToBase64(context, uriStr)
        }
        val themeV3 = LumioThemeV3(
            version = 3,
            name = prefs.themePreset ?: "Custom Theme",
            theme = prefs.theme.name,
            pureBlackOled = prefs.pureBlackOled,
            accentHex = prefs.customAccentColorHex,
            folderHex = prefs.customFolderColorHex,
            gradientPreset = prefs.backgroundGradientPreset,
            dimLevel = prefs.backgroundDimLevel,
            blurRadius = prefs.backgroundBlurRadius,
            scrubberStyle = prefs.scrubberStyle.name,
            timeDisplayMode = prefs.timeDisplayMode.name,
            wallpaperBase64 = wallpaperBase64,
        )
        val jsonString = themeJson.encodeToString(themeV3)
        val encoded = android.util.Base64.encodeToString(jsonString.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
        return "lumio:v3:$encoded"
    }

    fun importThemeCode(context: Context, code: String): Boolean {
        val trimmed = code.trim()
        return try {
            if (trimmed.startsWith("lumio:v3:")) {
                val payload = trimmed.removePrefix("lumio:v3:").trim()
                val jsonBytes = android.util.Base64.decode(payload, android.util.Base64.DEFAULT)
                val jsonString = String(jsonBytes, Charsets.UTF_8)
                val themeV3 = themeJson.decodeFromString<LumioThemeV3>(jsonString)
                applyThemeV3Internal(context, themeV3)
                true
            } else {
                val decoded = runCatching {
                    String(android.util.Base64.decode(trimmed, android.util.Base64.DEFAULT), Charsets.UTF_8)
                }.getOrNull() ?: trimmed

                if (decoded.startsWith("lumio:v3:")) {
                    importThemeCode(context, decoded)
                } else if (decoded.startsWith("lumio:v2:") || trimmed.startsWith("lumio:v2:")) {
                    val raw = if (decoded.startsWith("lumio:v2:")) decoded else trimmed
                    val parts = raw.split(":")
                    if (parts.size >= 13 && parts[0] == "lumio" && parts[1] == "v2") {
                        val theme = runCatching { ThemeConfig.valueOf(parts[2]) }.getOrDefault(ThemeConfig.DARK)
                        val oled = parts[3] == "1"
                        val glass = parts[4] == "1"
                        val accent = if (parts[5] == "DEF") null else parts[5]
                        val folder = if (parts[6] == "DEF") null else parts[6]
                        val scrubber = runCatching { ScrubberStyle.valueOf(parts[7]) }.getOrDefault(ScrubberStyle.CAPSULE)
                        val timeMode = runCatching { TimeDisplayMode.valueOf(parts[8]) }.getOrDefault(TimeDisplayMode.ELAPSED_TOTAL)
                        val dim = (parts[9].toFloatOrNull() ?: 80f) / 100f
                        val blur = parts[10].toFloatOrNull() ?: 0f
                        val gradient = if (parts[11] == "none") null else parts[11]
                        val dock = parts[12].split(";").filter { it.isNotBlank() }

                        viewModelScope.launch {
                            userDataRepository.applyThemePreset(
                                presetId = "imported_${System.currentTimeMillis()}",
                                theme = theme,
                                pureBlackOled = oled,
                                accentHex = accent,
                                folderHex = folder,
                                bgUri = null,
                                gradientPreset = gradient,
                                dim = dim,
                                blur = blur,
                                glass = glass,
                                scrubberStyle = scrubber,
                            )
                            userDataRepository.setTimeDisplayMode(timeMode)
                            if (dock.isNotEmpty()) {
                                userDataRepository.setPlayerDockActions(dock)
                            }

                            val currentSaved = parseSavedThemes(preferences.value.appearance.savedThemesJson)
                            val newSavedTheme = SavedCustomTheme(
                                id = "imported_${System.currentTimeMillis()}",
                                title = "Imported Theme",
                                tag = "v2 Legacy",
                                theme = theme.name,
                                pureBlackOled = oled,
                                accentHex = accent ?: "#3B82F6",
                                folderHex = folder,
                                bgUri = null,
                                gradientPreset = gradient,
                                dimLevel = dim,
                                blurRadius = blur,
                                scrubberStyle = scrubber.name,
                                timeDisplayMode = timeMode.name,
                                previewColorsHex = listOfNotNull(
                                    accent ?: "#3B82F6",
                                    folder ?: "#71717A",
                                    if (oled) "#000000" else "#18181B",
                                ),
                            )
                            val updatedList = listOf(newSavedTheme) + currentSaved
                            userDataRepository.setSavedThemes(serializeSavedThemes(updatedList))
                        }
                        true
                    } else false
                } else false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun applyThemeV3Internal(context: Context, themeV3: LumioThemeV3, author: String = "") {
        val savedUri = themeV3.wallpaperBase64?.let { b64 ->
            runCatching {
                val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
                WallpaperStorageHelper.saveWallpaperBytes(context, bytes)
            }.getOrNull()
        }
        val themeConfig = runCatching { ThemeConfig.valueOf(themeV3.theme) }.getOrDefault(ThemeConfig.DARK)
        val scrubber = runCatching { ScrubberStyle.valueOf(themeV3.scrubberStyle) }.getOrDefault(ScrubberStyle.CAPSULE)
        val timeMode = runCatching { TimeDisplayMode.valueOf(themeV3.timeDisplayMode) }.getOrDefault(TimeDisplayMode.ELAPSED_TOTAL)
        viewModelScope.launch {
            userDataRepository.applyThemePreset(
                presetId = "imported_${System.currentTimeMillis()}",
                theme = themeConfig,
                pureBlackOled = themeV3.pureBlackOled,
                accentHex = themeV3.accentHex,
                folderHex = themeV3.folderHex,
                bgUri = savedUri,
                gradientPreset = themeV3.gradientPreset,
                dim = themeV3.dimLevel,
                blur = themeV3.blurRadius,
                glass = false,
                scrubberStyle = scrubber,
            )
            userDataRepository.setTimeDisplayMode(timeMode)
            val currentSaved = parseSavedThemes(preferences.value.appearance.savedThemesJson)
            val newSavedTheme = SavedCustomTheme(
                id = "imported_${System.currentTimeMillis()}",
                title = if (themeV3.name.isNotBlank() && themeV3.name != "Custom Theme") themeV3.name else "Imported Theme",
                tag = if (author.isNotBlank()) "By $author" else "Imported",
                theme = themeConfig.name,
                pureBlackOled = themeV3.pureBlackOled,
                accentHex = themeV3.accentHex ?: "#3B82F6",
                folderHex = themeV3.folderHex,
                bgUri = savedUri,
                gradientPreset = themeV3.gradientPreset,
                dimLevel = themeV3.dimLevel,
                blurRadius = themeV3.blurRadius,
                scrubberStyle = scrubber.name,
                timeDisplayMode = timeMode.name,
                previewColorsHex = listOfNotNull(
                    themeV3.accentHex ?: "#3B82F6",
                    themeV3.folderHex ?: "#71717A",
                    if (themeV3.pureBlackOled) "#000000" else "#18181B",
                ),
            )
            val updatedList = listOf(newSavedTheme) + currentSaved
            userDataRepository.setSavedThemes(serializeSavedThemes(updatedList))
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            userDataRepository.setTheme(ThemeConfig.DARK)
            userDataRepository.setDynamicColor(false)
            userDataRepository.setCustomAccentColor(null)
            userDataRepository.setCustomFolderColor(null)
            userDataRepository.setCustomBackground(null, null, 0.80f)
            userDataRepository.setBackgroundBlurRadius(0f)
            userDataRepository.setCardGlassmorphism(false)
            userDataRepository.setPureBlackOled(false)
            userDataRepository.setThemePreset(null)
            userDataRepository.setScrubberStyle(ScrubberStyle.CAPSULE)
            userDataRepository.setTimeDisplayMode(TimeDisplayMode.ELAPSED_TOTAL)
            userDataRepository.setPlayerDockActions(listOf("SUBTITLES", "AUDIO_TRACK", "SPEED", "AB_LOOP", "LOCK"))
            userDataRepository.setShowTechnicalBadges(true)
        }
    }
}

@Composable
fun CustomizeRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CustomizeViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current

    CustomizeScreen(
        preferences = prefs,
        onSetThemeMode = viewModel::setTheme,
        onSetPureBlackOled = viewModel::setPureBlackOled,
        onSetDynamicColor = viewModel::setDynamicColor,
        onSetCustomAccentColor = viewModel::setCustomAccentColor,
        onSetCustomFolderColor = viewModel::setCustomFolderColor,
        onSetCustomBackground = viewModel::setCustomBackground,
        onSetBackgroundDimLevel = viewModel::setBackgroundDimLevel,
        onSetBackgroundBlurRadius = viewModel::setBackgroundBlurRadius,
        onSetCardGlassmorphism = viewModel::setCardGlassmorphism,
        onApplyThemePreset = viewModel::applyThemePreset,
        onApplySavedTheme = viewModel::applySavedTheme,
        onDeleteSavedTheme = viewModel::deleteSavedTheme,
        onSetScrubberStyle = viewModel::setScrubberStyle,
        onSetTimeDisplayMode = viewModel::setTimeDisplayMode,
        onSetPlayerDockActions = viewModel::setPlayerDockActions,
        onSetShowTechnicalBadges = viewModel::setShowTechnicalBadges,
        onSaveTheme = viewModel::saveTheme,
        onBuildThemePackage = { name, author -> viewModel.createThemePackage(context, prefs.appearance, name, author) },
        onApplyThemePackage = { pkg -> viewModel.applyThemePackage(context, pkg) },
        onResetToDefaults = viewModel::resetToDefaults,
        onBackClick = onBackClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeScreen(
    preferences: UserPreferences,
    onSetThemeMode: (ThemeConfig) -> Unit,
    onSetPureBlackOled: (Boolean) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomFolderColor: (String?) -> Unit,
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onSetBackgroundBlurRadius: (Float) -> Unit,
    onSetCardGlassmorphism: (Boolean) -> Unit,
    onApplyThemePreset: (DesignerTheme) -> Unit,
    onApplySavedTheme: (SavedCustomTheme) -> Unit,
    onDeleteSavedTheme: (String) -> Unit,
    onSetScrubberStyle: (ScrubberStyle) -> Unit,
    onSetTimeDisplayMode: (TimeDisplayMode) -> Unit,
    onSetPlayerDockActions: (List<String>) -> Unit,
    onSetShowTechnicalBadges: (Boolean) -> Unit,
    onSaveTheme: (name: String, author: String) -> Unit = { _, _ -> },
    onBuildThemePackage: (name: String, author: String) -> LumioThemePackage,
    onApplyThemePackage: (LumioThemePackage) -> Unit,
    onResetToDefaults: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val appearance = preferences.appearance

    val activeAccent = appearance.customAccentColorHex
    val activeFolderColor = appearance.customFolderColorHex
    val activeBgUri = appearance.customBackgroundUri
    val activePreset = appearance.backgroundGradientPreset
    val activeDim = appearance.backgroundDimLevel
    val activeBlur = appearance.backgroundBlurRadius
    val activeGlass = appearance.cardGlassmorphism
    val activePureBlackOled = appearance.pureBlackOled
    val isDark = appearance.theme == ThemeConfig.DARK

    var selectedTab by remember { mutableStateOf(StudioTab.THEMES) }

    var showSaveThemeDialog by remember { mutableStateOf(false) }
    var saveThemeNameInput by remember { mutableStateOf("") }
    var saveAuthorInput by remember { mutableStateOf("") }
    var showExportFileDialog by remember { mutableStateOf(false) }
    var exportThemeNameInput by remember { mutableStateOf("") }
    var exportAuthorInput by remember { mutableStateOf("") }
    var pendingImportPackage by remember { mutableStateOf<LumioThemePackage?>(null) }
    var showVisualColorPickerForAccent by remember { mutableStateOf(false) }
    var showVisualColorPickerForFolder by remember { mutableStateOf(false) }
    var showCustomGradientDialog by remember { mutableStateOf(false) }

    val exportFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            try {
                val pkg = onBuildThemePackage(exportThemeNameInput.ifBlank { "Custom Theme" }, exportAuthorInput)
                val jsonString = themeJson.encodeToString(pkg)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(jsonString.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Theme exported successfully!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to export theme: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }?.trim()
                if (!content.isNullOrBlank()) {
                    val pkg = parseThemePackage(content)
                    if (pkg != null) {
                        pendingImportPackage = pkg
                    } else {
                        Toast.makeText(context, "Invalid theme file format", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to read file: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val permanentUri = WallpaperStorageHelper.saveWallpaperImage(context, uri)
            onSetCustomBackground(permanentUri ?: uri.toString(), null, activeDim)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val previewAccentColor = remember(activeAccent, isDark) {
        if (activeAccent != null) {
            if (activeAccent.equals("#FFFFFF", ignoreCase = true) && !isDark) {
                Color(0xFF0F172A)
            } else {
                runCatching { Color(android.graphics.Color.parseColor(activeAccent)) }.getOrDefault(Color(0xFF3B82F6))
            }
        } else {
            Color(0xFF3B82F6)
        }
    }

    val previewFolderColor = remember(activeFolderColor) {
        if (activeFolderColor != null) {
            runCatching { Color(android.graphics.Color.parseColor(activeFolderColor)) }.getOrDefault(Color(0xFF71717A))
        } else {
            Color(0xFF71717A)
        }
    }

    if (showVisualColorPickerForAccent) {
        VisualColorPickerDialog(
            title = "Pick Custom Accent Color",
            initialHex = activeAccent ?: "#3B82F6",
            onColorSelected = { hex ->
                onSetCustomAccentColor(hex)
                showVisualColorPickerForAccent = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDismiss = { showVisualColorPickerForAccent = false },
        )
    }

    if (showVisualColorPickerForFolder) {
        VisualColorPickerDialog(
            title = "Pick Custom Folder Color",
            initialHex = activeFolderColor ?: "#71717A",
            onColorSelected = { hex ->
                onSetCustomFolderColor(hex)
                showVisualColorPickerForFolder = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDismiss = { showVisualColorPickerForFolder = false },
        )
    }

    if (showCustomGradientDialog) {
        CustomGradientBuilderDialog(
            initialPresetId = activePreset,
            onGradientSelected = { presetId ->
                onSetCustomBackground(null, presetId, activeDim)
                showCustomGradientDialog = false
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDismiss = { showCustomGradientDialog = false },
        )
    }

    if (showSaveThemeDialog) {
        AlertDialog(
            onDismissRequest = { showSaveThemeDialog = false },
            title = { Text("Save Theme", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Save current styling setup to your saved themes:", style = LumioTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = saveThemeNameInput,
                        onValueChange = { saveThemeNameInput = it },
                        label = { Text("Theme Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = saveAuthorInput,
                        onValueChange = { saveAuthorInput = it },
                        label = { Text("Author (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = saveThemeNameInput.trim()
                        if (name.isNotBlank()) {
                            onSaveTheme(name, saveAuthorInput.trim())
                            Toast.makeText(context, "Theme '$name' saved successfully!", Toast.LENGTH_SHORT).show()
                            showSaveThemeDialog = false
                        }
                    },
                    enabled = saveThemeNameInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = previewAccentColor),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveThemeDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showExportFileDialog) {
        AlertDialog(
            onDismissRequest = { showExportFileDialog = false },
            title = { Text("Export Theme File", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter theme details to export a .lumiotheme file:", style = LumioTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = exportThemeNameInput,
                        onValueChange = { exportThemeNameInput = it },
                        label = { Text("Theme Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = exportAuthorInput,
                        onValueChange = { exportAuthorInput = it },
                        label = { Text("Author (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExportFileDialog = false
                        val safeName = exportThemeNameInput.trim().ifBlank { "theme" }.replace(Regex("""[^\w.-]"""), "_")
                        exportFileLauncher.launch("$safeName.lumiotheme")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = previewAccentColor),
                ) {
                    Text("Export File")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportFileDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    pendingImportPackage?.let { pkg ->
        AlertDialog(
            onDismissRequest = { pendingImportPackage = null },
            title = { Text("Import Theme Preview", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Apply theme: ${pkg.name}", fontWeight = FontWeight.Bold, color = LumioTheme.colors.onSurface)
                    if (pkg.author.isNotBlank()) {
                        Text("Author: ${pkg.author}", style = LumioTheme.typography.bodySmall, color = LumioTheme.colors.onSurfaceVariant)
                    }
                    val accent = pkg.themeV3.accentHex ?: "Default"
                    Text("Accent: $accent", style = LumioTheme.typography.bodySmall, color = LumioTheme.colors.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApplyThemePackage(pkg)
                        Toast.makeText(context, "Theme '${pkg.name}' applied successfully!", Toast.LENGTH_SHORT).show()
                        pendingImportPackage = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = previewAccentColor),
                ) {
                    Text("Apply Theme")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportPackage = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumioTheme.colors.background),
    ) {
        var showMenu by remember { mutableStateOf(false) }

        LumioTopBar(
            title = "Customize",
            subtitle = "Theme, canvas & playback personalization",
            onBackClick = onBackClick,
            actions = {
                TextButton(
                    onClick = {
                        saveThemeNameInput = appearance.themePreset ?: "My Theme"
                        saveAuthorInput = ""
                        showSaveThemeDialog = true
                    },
                ) {
                    Text(
                        text = "Save Theme",
                        fontWeight = FontWeight.Bold,
                        color = previewAccentColor,
                    )
                }

                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = LumioTheme.colors.onSurfaceVariant,
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Export Theme File") },
                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            exportThemeNameInput = appearance.themePreset ?: "My Theme"
                            exportAuthorInput = ""
                            showExportFileDialog = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Import Theme File") },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            importFileLauncher.launch(arrayOf("application/octet-stream", "*/*", "application/json"))
                        },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Reset to Defaults", color = LumioTheme.colors.error) },
                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, tint = LumioTheme.colors.error) },
                        onClick = {
                            showMenu = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onResetToDefaults()
                            Toast.makeText(context, "Reset to defaults", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 6.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                PhoneDeviceMockup(
                    accentColor = previewAccentColor,
                    folderColor = previewFolderColor,
                    customBackgroundUri = activeBgUri,
                    gradientPresetId = activePreset,
                    dimLevel = activeDim,
                    blurRadius = activeBlur,
                    isDark = isDark,
                    pureBlackOled = activePureBlackOled,
                    isGlass = activeGlass,
                    showTechnicalBadges = appearance.showTechnicalBadges,
                    modifier = Modifier
                        .width((maxWidth * 0.62f).coerceAtMost(280.dp))
                        .fillMaxHeight(),
                )
            }

            Surface(
                shape = RoundedCornerShape(32.dp),
                color = LumioTheme.colors.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .padding(vertical = 18.dp),
                ) {
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                        label = "StylePanelContent",
                    ) { tab ->
                        when (tab) {
                            StudioTab.THEMES -> ThemeTabContent(
                                activeThemeId = appearance.themePreset,
                                savedThemesJson = appearance.savedThemesJson,
                                accent = previewAccentColor,
                                onApplyThemePreset = onApplyThemePreset,
                                onApplySavedTheme = onApplySavedTheme,
                                onDeleteSavedTheme = onDeleteSavedTheme,
                                onCustomizeClick = { selectedTab = StudioTab.CREATE },
                            )
                            StudioTab.CREATE -> CustomizeTabContent(
                                activeAccent = activeAccent,
                                activeFolderColor = activeFolderColor,
                                previewAccentColor = previewAccentColor,
                                activeBgUri = activeBgUri,
                                activePreset = activePreset,
                                activeDim = activeDim,
                                activeBlur = activeBlur,
                                isDark = isDark,
                                pureBlackOled = activePureBlackOled,
                                onSetCustomAccentColor = onSetCustomAccentColor,
                                onSetCustomFolderColor = onSetCustomFolderColor,
                                onPickCustomAccent = { showVisualColorPickerForAccent = true },
                                onPickCustomFolder = { showVisualColorPickerForFolder = true },
                                onPickPhoto = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                onClearPhoto = {
                                    onSetCustomBackground(null, activePreset, activeDim)
                                },
                                onOpenGradientDialog = { showCustomGradientDialog = true },
                                onSelectPreset = { preset ->
                                    onSetPureBlackOled(preset.isOled)
                                    onSetCustomBackground(null, if (preset.isOled) null else preset.gradientPresetId, preset.dim)
                                    onSetBackgroundBlurRadius(preset.blur)
                                },
                                onSetBackgroundDimLevel = onSetBackgroundDimLevel,
                                onSetBackgroundBlurRadius = onSetBackgroundBlurRadius,
                                onSetThemeMode = onSetThemeMode,
                                onSetPureBlackOled = onSetPureBlackOled,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            StyleTabBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                accent = previewAccentColor,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Bottom style panel: tabs & content
// ---------------------------------------------------------------------------

@Composable
private fun StyleTabBar(
    selectedTab: StudioTab,
    onTabSelected: (StudioTab) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = LumioTheme.colors.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val background by animateColorAsState(
                    targetValue = if (isSelected) accent.copy(alpha = 0.28f) else Color.Transparent,
                    animationSpec = tween(200),
                    label = "styleTabBackground",
                )

                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .weight(1f)
                        .clip(CircleShape)
                        .background(background)
                        .clickable {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(tab)
                            }
                        }
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tab.title,
                        style = LumioTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

// ----------------------------- Theme Card & Tab ----------------------------

@Composable
private fun SavedThemeCard(
    theme: SavedCustomTheme,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val parsedColor = runCatching { Color(android.graphics.Color.parseColor(theme.accentHex)) }.getOrDefault(accent)

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f) else LumioTheme.colors.surfaceContainerHigh,
        border = if (isSelected) {
            BorderStroke(1.5.dp, accent)
        } else {
            BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f))
        },
        modifier = modifier
            .width(190.dp)
            .height(76.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = parsedColor.copy(alpha = 0.20f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = parsedColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 4.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = theme.title,
                    style = LumioTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    ),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = theme.tag,
                    style = LumioTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelete()
                },
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Delete theme",
                    tint = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: DesignerTheme,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val themeAccent = theme.previewColors.firstOrNull() ?: accent

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f) else LumioTheme.colors.surfaceContainerHigh,
        border = if (isSelected) {
            BorderStroke(1.5.dp, accent)
        } else {
            BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f))
        },
        modifier = modifier
            .width(184.dp)
            .height(76.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = themeAccent.copy(alpha = 0.20f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = theme.icon,
                        contentDescription = null,
                        tint = themeAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp, end = 6.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = theme.title,
                    style = LumioTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                    ),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = theme.tag,
                    style = LumioTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = LumioTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(3.5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                theme.previewColors.take(3).forEach { dotColor ->
                    Box(
                        modifier = Modifier
                            .size(7.5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(0.6.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeTabContent(
    activeThemeId: String?,
    savedThemesJson: String,
    accent: Color,
    onApplyThemePreset: (DesignerTheme) -> Unit,
    onApplySavedTheme: (SavedCustomTheme) -> Unit,
    onDeleteSavedTheme: (String) -> Unit,
    onCustomizeClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val savedThemes = remember(savedThemesJson) { parseSavedThemes(savedThemesJson) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (savedThemes.isNotEmpty()) {
            Text(
                text = "MY THEMES",
                style = LumioTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                savedThemes.forEach { savedTheme ->
                    val isSelected = activeThemeId == savedTheme.id
                    SavedThemeCard(
                        theme = savedTheme,
                        isSelected = isSelected,
                        accent = accent,
                        onClick = { onApplySavedTheme(savedTheme) },
                        onDelete = { onDeleteSavedTheme(savedTheme.id) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            text = "CURATED PRESETS",
            style = LumioTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = LumioTheme.colors.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CuratedThemes.forEach { theme ->
                val isSelected = activeThemeId == theme.id || (activeThemeId == null && theme.id == "default")
                ThemeCard(
                    theme = theme,
                    isSelected = isSelected,
                    accent = accent,
                    onClick = { onApplyThemePreset(theme) },
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCustomizeClick()
            },
            shape = RoundedCornerShape(14.dp),
            color = LumioTheme.colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(44.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Customize this theme",
                    style = LumioTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                    ),
                    color = LumioTheme.colors.onSurface,
                )
            }
        }
    }
}

// --------------------------- Customize Tab Content --------------------------

private val AccentSwatches = listOf(
    "#3B82F6",
    "#CBA6F7",
    "#F59E0B",
    "#7AA2F7",
    "#88C0D0",
    "#BD93F9",
    "#EBBCBA",
    "#10B981",
    "#FF2A6D",
    "#FFFFFF",
)

private val FolderSwatches = listOf(
    "#71717A",
    "#89B4FA",
    "#EA580C",
    "#BB9AF7",
    "#A3BE8C",
    "#FF79C6",
    "#31748F",
    "#059669",
    "#E11D48",
    "#E4E4E7",
)

@Composable
private fun CustomizeTabContent(
    activeAccent: String?,
    activeFolderColor: String?,
    previewAccentColor: Color,
    activeBgUri: String?,
    activePreset: String?,
    activeDim: Float,
    activeBlur: Float,
    isDark: Boolean,
    pureBlackOled: Boolean,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomFolderColor: (String?) -> Unit,
    onPickCustomAccent: () -> Unit,
    onPickCustomFolder: () -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onOpenGradientDialog: () -> Unit,
    onSelectPreset: (CanvasBackgroundPreset) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onSetBackgroundBlurRadius: (Float) -> Unit,
    onSetThemeMode: (ThemeConfig) -> Unit,
    onSetPureBlackOled: (Boolean) -> Unit,
) {
    var canvasSource by remember {
        mutableStateOf(
            if (activeBgUri != null) {
                CanvasSource.PHOTO
            } else if (pureBlackOled && activePreset == null) {
                CanvasSource.SOLID_OLED
            } else {
                CanvasSource.GRADIENTS
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        // --- Accent Color ---
        Text(
            text = "ACCENT COLOR",
            style = LumioTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = LumioTheme.colors.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccentSwatches.forEach { hex ->
                val isSelected = activeAccent.equals(hex, ignoreCase = true) ||
                    (activeAccent == null && hex.equals("#3B82F6", ignoreCase = true))
                val swatchColor = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF3B82F6))
                ColorSwatchDot(
                    color = swatchColor,
                    isSelected = isSelected,
                    onClick = { onSetCustomAccentColor(hex) },
                )
            }

            Surface(
                onClick = onPickCustomAccent,
                shape = CircleShape,
                color = LumioTheme.colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = "Custom accent",
                        tint = previewAccentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // --- Folder Color ---
        Text(
            text = "FOLDER COLOR",
            style = LumioTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = LumioTheme.colors.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FolderSwatches.forEach { hex ->
                val isSelected = activeFolderColor.equals(hex, ignoreCase = true) ||
                    (activeFolderColor == null && hex.equals("#71717A", ignoreCase = true))
                val swatchColor = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color(0xFF71717A))
                ColorSwatchDot(
                    color = swatchColor,
                    isSelected = isSelected,
                    onClick = { onSetCustomFolderColor(hex) },
                )
            }

            Surface(
                onClick = onPickCustomFolder,
                shape = CircleShape,
                color = LumioTheme.colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ColorLens,
                        contentDescription = "Custom folder color",
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // --- 2. Canvas Section: Segmented source selector + Breathing Room ---
        Text(
            text = "CANVAS",
            style = LumioTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = LumioTheme.colors.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Segmented Canvas Category Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(LumioTheme.colors.surfaceContainerHigh)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                CanvasSource.GRADIENTS to "Gradients",
                CanvasSource.PHOTO to "Custom Photo",
                CanvasSource.SOLID_OLED to "OLED Black",
            ).forEach { (source, label) ->
                val isSelected = canvasSource == source
                Surface(
                    onClick = { canvasSource = source },
                    shape = RoundedCornerShape(11.dp),
                    color = if (isSelected) previewAccentColor.copy(alpha = 0.22f) else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, previewAccentColor.copy(alpha = 0.4f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = LumioTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp,
                            ),
                            color = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Content based on selected Canvas category
        when (canvasSource) {
            CanvasSource.GRADIENTS -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isCustomGradient = activeBgUri == null && activePreset?.startsWith("CUSTOM:") == true
                    WallpaperTile(
                        label = "Custom",
                        isSelected = isCustomGradient,
                        accent = previewAccentColor,
                        onClick = onOpenGradientDialog,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "Custom Gradient",
                            tint = if (isCustomGradient) previewAccentColor else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    CanvasPresets.filter { !it.isOled }.forEach { preset ->
                        val isSelected = activeBgUri == null && activePreset == preset.gradientPresetId
                        WallpaperTile(
                            label = preset.title,
                            isSelected = isSelected,
                            accent = previewAccentColor,
                            onClick = { onSelectPreset(preset) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(preset.previewColors)),
                            )
                        }
                    }
                }
            }
            CanvasSource.PHOTO -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (activeBgUri != null) {
                            AsyncImage(
                                model = activeBgUri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Active Wallpaper Photo",
                                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Tap to replace or clear below",
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = onClearPhoto) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove photo",
                                    tint = LumioTheme.colors.error,
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = previewAccentColor.copy(alpha = 0.15f),
                                modifier = Modifier.size(54.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = previewAccentColor,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Custom Photo Canvas",
                                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = LumioTheme.colors.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Pick an image from your device gallery",
                                    style = LumioTheme.typography.labelSmall,
                                    color = LumioTheme.colors.onSurfaceVariant,
                                )
                            }
                            Button(
                                onClick = onPickPhoto,
                                colors = ButtonDefaults.buttonColors(containerColor = previewAccentColor),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text("Choose")
                            }
                        }
                    }
                }
            }
            CanvasSource.SOLID_OLED -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LumioTheme.colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                    onClick = {
                        val oledPreset = CanvasPresets.firstOrNull { it.isOled }
                        if (oledPreset != null) {
                            onSelectPreset(oledPreset)
                        } else {
                            onSetPureBlackOled(!pureBlackOled)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (pureBlackOled && activeBgUri == null) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pure Black OLED Canvas",
                                style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = LumioTheme.colors.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Zero background luminescence for maximum battery saving",
                                style = LumioTheme.typography.labelSmall,
                                color = LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Effects Card (Dim & Blur Sliders with Breathing Room)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = LumioTheme.colors.surfaceContainerHigh,
            border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    LabeledSlider(
                        label = "Dim",
                        valueText = "${(activeDim * 100).toInt()}%",
                        value = activeDim,
                        range = 0.15f..0.95f,
                        accent = previewAccentColor,
                        onValueChange = onSetBackgroundDimLevel,
                        modifier = Modifier.weight(1f),
                    )
                    LabeledSlider(
                        label = "Blur",
                        valueText = "${activeBlur.toInt()}dp",
                        value = activeBlur,
                        range = 0f..25f,
                        accent = previewAccentColor,
                        onValueChange = onSetBackgroundBlurRadius,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // --- 3. Mode: Dark/Light, OLED Black (Frosted Glass removed) ---
        Text(
            text = "DISPLAY MODE",
            style = LumioTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = LumioTheme.colors.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ModeChip(
                label = if (isDark) "Dark" else "Light",
                icon = if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                isSelected = true,
                accent = previewAccentColor,
                onClick = { onSetThemeMode(if (isDark) ThemeConfig.LIGHT else ThemeConfig.DARK) },
                modifier = Modifier.weight(1f),
            )
            ModeChip(
                label = "OLED Black",
                icon = Icons.Default.NightsStay,
                isSelected = pureBlackOled,
                accent = previewAccentColor,
                onClick = { onSetPureBlackOled(!pureBlackOled) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun ColorSwatchDot(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            val checkTint = if (color.luminance() > 0.5f) Color.Black else Color.White
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = checkTint,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun WallpaperTile(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = LumioTheme.colors.surfaceContainerHigh,
            border = if (isSelected) {
                BorderStroke(2.dp, accent)
            } else {
                BorderStroke(1.dp, LumioTheme.colors.outlineVariant)
            },
            modifier = Modifier.size(44.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
                content = content,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (isSelected) accent else LumioTheme.colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = accent.copy(alpha = 0.15f),
            ) {
                Text(
                    text = valueText,
                    style = LumioTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = accent,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = LumioTheme.colors.outlineVariant,
            ),
        )
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accent.copy(alpha = 0.15f) else LumioTheme.colors.surfaceContainerHigh,
        border = if (isSelected) {
            BorderStroke(1.2.dp, accent)
        } else {
            BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f))
        },
        modifier = modifier.height(44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) accent else LumioTheme.colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = LumioTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                ),
                color = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Phone device preview mockup (Modern Bezel-less Floating Canvas)
// ---------------------------------------------------------------------------

@Composable
private fun PhoneDeviceMockup(
    accentColor: Color,
    folderColor: Color,
    customBackgroundUri: String?,
    gradientPresetId: String?,
    dimLevel: Float,
    blurRadius: Float,
    isDark: Boolean,
    pureBlackOled: Boolean,
    isGlass: Boolean,
    showTechnicalBadges: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        // Soft ambient glow behind the mockup matching theme accent
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .blur(28.dp)
                .background(accentColor.copy(alpha = 0.18f), shape),
        )

        Surface(
            shape = shape,
            color = if (pureBlackOled && isDark) Color.Black else LumioTheme.colors.surfaceContainerLowest,
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val scrimColor = if (isDark) Color.Black else Color.White
                if (customBackgroundUri != null) {
                    AsyncImage(
                        model = customBackgroundUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (blurRadius > 0.5f) Modifier.blur(blurRadius.dp) else Modifier),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(scrimColor.copy(alpha = dimLevel.coerceIn(0.15f, 0.95f))),
                    )
                } else if (gradientPresetId != null) {
                    val preset = LumioWallpaperPresets.getPreset(gradientPresetId)
                    if (preset != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(preset.colors))
                                .then(if (blurRadius > 0.5f) Modifier.blur(blurRadius.dp) else Modifier),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(scrimColor.copy(alpha = (dimLevel * 0.55f).coerceIn(0.1f, 0.85f))),
                        )
                    }
                }

                LumioHomePreview(
                    accentColor = accentColor,
                    folderColor = folderColor,
                    isGlass = isGlass,
                    showTechnicalBadges = showTechnicalBadges,
                )
            }
        }
    }
}

private data class HomeShortcut(
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
    val usesFolderColor: Boolean = false,
)

private val HomeShortcutsTop = listOf(
    HomeShortcut("Files", Icons.Rounded.Folder, usesFolderColor = true),
    HomeShortcut("Videos", Icons.Default.Movie, badge = "4K"),
    HomeShortcut("Audio", Icons.Default.MusicNote),
    HomeShortcut("Streams", Icons.Default.Language),
)

private val HomeShortcutsBottom = listOf(
    HomeShortcut("Favorites", Icons.Default.Favorite),
    HomeShortcut("Playlists", Icons.AutoMirrored.Filled.PlaylistPlay),
    HomeShortcut("History", Icons.Default.History),
    HomeShortcut("Search", Icons.Default.Search),
)

@Composable
private fun LumioHomePreview(
    accentColor: Color,
    folderColor: Color,
    isGlass: Boolean,
    showTechnicalBadges: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
            .padding(top = 24.dp, bottom = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "09:41",
                style = LumioTheme.typography.titleLarge.copy(fontSize = 26.sp, fontWeight = FontWeight.Light),
                color = LumioTheme.colors.onSurface,
            )
            Text(
                text = "Lumio",
                style = LumioTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Medium),
                color = LumioTheme.colors.onSurfaceVariant,
            )
        }

        HomeShortcutRow(HomeShortcutsTop, accentColor, folderColor, isGlass, showTechnicalBadges)
        Spacer(modifier = Modifier.height(12.dp))
        HomeShortcutRow(HomeShortcutsBottom, accentColor, folderColor, isGlass, showTechnicalBadges)
        Spacer(modifier = Modifier.height(14.dp))
        HomeMiniPlayerPill(accentColor = accentColor, isGlass = isGlass)
    }
}

@Composable
private fun HomeShortcutRow(
    shortcuts: List<HomeShortcut>,
    accentColor: Color,
    folderColor: Color,
    isGlass: Boolean,
    showTechnicalBadges: Boolean,
) {
    val tileColor = if (isGlass) {
        LumioTheme.colors.surfaceContainer.copy(alpha = 0.60f)
    } else {
        LumioTheme.colors.surfaceContainerHigh
    }
    val tileBorder = if (isGlass) BorderStroke(0.6.dp, Color.White.copy(alpha = 0.30f)) else null

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        shortcuts.forEach { shortcut ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(modifier = Modifier.size(30.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tileColor,
                        border = tileBorder,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = shortcut.icon,
                                contentDescription = null,
                                tint = if (shortcut.usesFolderColor) folderColor else accentColor,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    if (shortcut.badge != null && showTechnicalBadges) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = accentColor,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-3).dp),
                        ) {
                            Text(
                                text = shortcut.badge,
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 5.sp, fontWeight = FontWeight.Bold),
                                color = if (accentColor.luminance() > 0.5f) Color.Black else Color.White,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = shortcut.label,
                    style = LumioTheme.typography.labelSmall.copy(fontSize = 7.sp),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeMiniPlayerPill(accentColor: Color, isGlass: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isGlass) {
            LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.85f)
        } else {
            LumioTheme.colors.surfaceContainerHighest
        },
        border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.40f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier.size(15.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (accentColor.luminance() > 0.5f) Color.Black else Color.White,
                            modifier = Modifier.size(9.dp),
                        )
                    }
                }
                Text(
                    text = "Cornfield Chase",
                    style = LumioTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold),
                    color = LumioTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "02:14",
                    style = LumioTheme.typography.labelSmall.copy(fontSize = 6.5.sp),
                    color = accentColor,
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(LumioTheme.colors.onSurface.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .height(2.dp)
                        .background(accentColor),
                )
            }
        }
    }
}

@Composable
fun VisualColorPickerDialog(
    title: String,
    initialHex: String?,
    onColorSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var hue by remember {
        val initialColor = runCatching { Color(android.graphics.Color.parseColor(initialHex ?: "#3B82F6")) }.getOrDefault(Color(0xFF3B82F6))
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(
            android.graphics.Color.rgb(
                (initialColor.red * 255).toInt(),
                (initialColor.green * 255).toInt(),
                (initialColor.blue * 255).toInt(),
            ),
            hsv,
        )
        mutableFloatStateOf(hsv[0])
    }
    var saturation by remember { mutableFloatStateOf(0.9f) }
    var lightness by remember { mutableFloatStateOf(0.95f) }

    val currentColor = remember(hue, saturation, lightness) {
        hsvToColor(hue, saturation, lightness)
    }
    val currentHex = remember(currentColor) {
        colorToHex(currentColor)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = currentColor,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = currentHex,
                            style = LumioTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                            ),
                            color = if (currentColor.luminance() > 0.5f) Color.Black else Color.White,
                        )
                    }
                }

                Column {
                    Text("Hue", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant)
                    Slider(
                        value = hue,
                        onValueChange = { hue = it },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(thumbColor = currentColor, activeTrackColor = currentColor),
                    )
                }

                Column {
                    Text("Saturation", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant)
                    Slider(
                        value = saturation,
                        onValueChange = { saturation = it },
                        valueRange = 0.2f..1f,
                        colors = SliderDefaults.colors(thumbColor = currentColor, activeTrackColor = currentColor),
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onColorSelected(currentHex) }) {
                Text("Select Color")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun CustomGradientBuilderDialog(
    initialPresetId: String?,
    onGradientSelected: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultColors = listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF311042))
    var color1 by remember { mutableStateOf(defaultColors[0]) }
    var color2 by remember { mutableStateOf(defaultColors[1]) }
    var color3 by remember { mutableStateOf(defaultColors[2]) }

    val gradientString = remember(color1, color2, color3) {
        "CUSTOM:${colorToHex(color1)},${colorToHex(color2)},${colorToHex(color3)}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Gradient Builder", style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(color1, color2, color3))))
                }

                Text("Pick quick tone:", style = LumioTheme.typography.labelSmall, color = LumioTheme.colors.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(Color(0xFF030308), Color(0xFF0F0C29), Color(0xFF040B18)),
                        Triple(Color(0xFF1E1E2E), Color(0xFF313244), Color(0xFF181825)),
                        Triple(Color(0xFF1A1B26), Color(0xFF24283B), Color(0xFF16161E)),
                        Triple(Color(0xFF282A36), Color(0xFF44475A), Color(0xFF21222C)),
                    ).forEach { (c1, c2, c3) ->
                        Surface(
                            onClick = {
                                color1 = c1
                                color2 = c2
                                color3 = c3
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c1, c2, c3))))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onGradientSelected(gradientString) }) {
                Text("Apply Gradient")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
