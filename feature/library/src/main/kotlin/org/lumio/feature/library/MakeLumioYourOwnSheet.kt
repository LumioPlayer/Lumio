package org.lumio.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.lumio.core.designsystem.component.wallpaper.LumioWallpaperPresets
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.data.datastore.model.ThemeConfig
import org.lumio.data.datastore.model.UserPreferences

data class AccentPreset(
    val hex: String,
    val name: String,
    val color: Color,
)

val AvailableAccents = listOf(
    AccentPreset("#3B82F6", "Electric Blue", Color(0xFF3B82F6)),
    AccentPreset("#FF2A6D", "Neon Pink", Color(0xFFFF2A6D)),
    AccentPreset("#10B981", "Emerald Mint", Color(0xFF10B981)),
    AccentPreset("#00E5FF", "Cyan Glow", Color(0xFF00E5FF)),
    AccentPreset("#F59E0B", "Amber Gold", Color(0xFFF59E0B)),
    AccentPreset("#8B5CF6", "Royal Violet", Color(0xFF8B5CF6)),
    AccentPreset("#F43F5E", "Rose Quartz", Color(0xFFF43F5E)),
    AccentPreset("#FFFFFF", "Monochrome", Color(0xFFFFFFFF)),
)

data class FolderColorPreset(
    val hex: String?,
    val name: String,
    val color: Color,
)

val AvailableFolderColors = listOf(
    FolderColorPreset(null, "Default Zinc", Color(0xFF71717A)),
    FolderColorPreset("#F59E0B", "Amber Gold", Color(0xFFF59E0B)),
    FolderColorPreset("#3B82F6", "Electric Blue", Color(0xFF3B82F6)),
    FolderColorPreset("#10B981", "Emerald Mint", Color(0xFF10B981)),
    FolderColorPreset("#FF2A6D", "Neon Pink", Color(0xFFFF2A6D)),
    FolderColorPreset("#00E5FF", "Cyan Glow", Color(0xFF00E5FF)),
    FolderColorPreset("#8B5CF6", "Royal Violet", Color(0xFF8B5CF6)),
    FolderColorPreset("#F43F5E", "Rose Quartz", Color(0xFFF43F5E)),
    FolderColorPreset("#F97316", "Sunset Coral", Color(0xFFF97316)),
    FolderColorPreset("#E4E4E7", "Pure Silver", Color(0xFFE4E4E7)),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizerSheet(
    preferences: UserPreferences,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomFolderColor: (String?) -> Unit,
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onSetThemeMode: (ThemeConfig) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appearance = preferences.appearance

    val activeAccent = appearance.customAccentColorHex
    val activeFolderColor = appearance.customFolderColorHex
    val activeBgUri = appearance.customBackgroundUri
    val activePreset = appearance.backgroundGradientPreset
    val activeDim = appearance.backgroundDimLevel

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onSetCustomBackground(uri.toString(), null, activeDim)
        }
    }

    // Dynamic colors for live mockup preview
    val previewAccentColor = remember(activeAccent) {
        if (activeAccent != null) {
            try {
                Color(android.graphics.Color.parseColor(activeAccent))
            } catch (_: Throwable) {
                Color(0xFF3B82F6)
            }
        } else {
            Color(0xFF3B82F6)
        }
    }

    val previewFolderColor = remember(activeFolderColor) {
        if (activeFolderColor != null) {
            try {
                Color(android.graphics.Color.parseColor(activeFolderColor))
            } catch (_: Throwable) {
                Color(0xFF71717A)
            }
        } else {
            Color(0xFF71717A)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumioTheme.colors.surfaceContainer,
        contentColor = LumioTheme.colors.onSurface,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lumio Studio",
                        style = LumioTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                        ),
                        color = LumioTheme.colors.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Customize theme, folder aesthetics & ambient canvas",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }

                TextButton(
                    onClick = {
                        onSetCustomAccentColor(null)
                        onSetCustomFolderColor(null)
                        onSetCustomBackground(null, null, 0.80f)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reset",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Studio Live Mockup Preview Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LumioTheme.colors.surfaceContainerLowest,
                border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Wallpaper inside preview
                    if (!activeBgUri.isNullOrBlank()) {
                        AsyncImage(
                            model = activeBgUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = activeDim.coerceIn(0.2f, 0.95f))),
                        )
                    } else if (activePreset != null) {
                        val preset = LumioWallpaperPresets.getPreset(activePreset)
                        if (preset != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(preset.colors)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = (activeDim * 0.5f).coerceIn(0.1f, 0.8f))),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(LumioTheme.colors.background),
                        )
                    }

                    // Simulated app content
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Mini Header / Top Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(previewAccentColor),
                                )
                                Text(
                                    text = "Lumio Library",
                                    style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LumioTheme.colors.onSurface,
                                )
                            }

                            Surface(
                                shape = LumioTheme.customShapes.pill,
                                color = previewAccentColor.copy(alpha = 0.20f),
                                border = BorderStroke(0.6.dp, previewAccentColor.copy(alpha = 0.50f)),
                            ) {
                                Text(
                                    text = "Live Preview",
                                    style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = previewAccentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }

                        // Mini Content: Preview Folder Card + Mini Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LumioTheme.colors.surfaceContainerLow.copy(alpha = 0.85f),
                                border = BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Folder,
                                        contentDescription = null,
                                        tint = previewFolderColor,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "Camera Videos",
                                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = LumioTheme.colors.onSurface,
                                        )
                                        Text(
                                            text = "18 files • 4.2 GB",
                                            style = LumioTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = LumioTheme.colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = previewAccentColor,
                                modifier = Modifier.height(34.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Play",
                                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (previewAccentColor.luminance() > 0.5f) Color(0xFF0F172A) else Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Theme Mode Switcher (Dark / Light)
            Text(
                text = "THEME MODE",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LumioTheme.colors.surfaceContainerLow)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val isDark = appearance.theme == ThemeConfig.DARK
                val isLight = appearance.theme == ThemeConfig.LIGHT

                Surface(
                    onClick = { onSetThemeMode(ThemeConfig.DARK) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isDark) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = if (isDark) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Dark Mode",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = if (isDark) FontWeight.Bold else FontWeight.Normal),
                            color = if (isDark) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    onClick = { onSetThemeMode(ThemeConfig.LIGHT) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isLight) LumioTheme.colors.surfaceContainerHighest else Color.Transparent,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.LightMode,
                            contentDescription = null,
                            tint = if (isLight) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Light Mode",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = if (isLight) FontWeight.Bold else FontWeight.Normal),
                            color = if (isLight) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(18.dp))

            // 3. Accent Color Section
            Text(
                text = "ACCENT COLOR",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AvailableAccents.forEach { preset ->
                    val isSelected = (activeAccent ?: "#3B82F6").equals(preset.hex, ignoreCase = true)
                    Surface(
                        onClick = { onSetCustomAccentColor(preset.hex) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) LumioTheme.colors.surfaceContainerHigh else LumioTheme.colors.surfaceContainerLow,
                        border = if (isSelected) BorderStroke(1.5.dp, LumioTheme.colors.primary) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.height(44.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(preset.color)
                                    .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.3f)), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = if (preset.color.luminance() > 0.5f) Color.Black else Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            Text(
                                text = preset.name,
                                style = LumioTheme.typography.labelMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
                                color = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(18.dp))

            // 4. Folder Color Section: Literal Folders in Different Colors
            Text(
                text = "FOLDER COLOR",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Folder styling applied directly across Folders and Library screens",
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AvailableFolderColors.forEach { preset ->
                    val isSelected = if (preset.hex == null) {
                        activeFolderColor == null
                    } else {
                        preset.hex.equals(activeFolderColor, ignoreCase = true)
                    }

                    Surface(
                        onClick = { onSetCustomFolderColor(preset.hex) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) LumioTheme.colors.surfaceContainerHigh else LumioTheme.colors.surfaceContainerLow,
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, LumioTheme.colors.primary)
                        } else {
                            BorderStroke(0.8.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.5f))
                        },
                        modifier = Modifier.width(88.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = preset.name,
                                    tint = preset.color,
                                    modifier = Modifier.size(38.dp),
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(LumioTheme.colors.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = LumioTheme.colors.onPrimary,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = preset.name,
                                style = LumioTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isSelected) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = LumioTheme.colors.outlineVariant, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(18.dp))

            // 5. Backdrop Style (Gradients & Custom Photo)
            Text(
                text = "BACKDROP CANVAS",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Default background, subtle ambient gradient, or custom photo",
                style = LumioTheme.typography.bodySmall,
                color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Default and Custom Photo options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val isDefault = activeBgUri.isNullOrBlank() && activePreset.isNullOrBlank()

                Surface(
                    onClick = {
                        onSetCustomBackground(null, null, activeDim)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerLow,
                    border = if (isDefault) BorderStroke(1.5.dp, LumioTheme.colors.primary) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(LumioTheme.colors.background)
                                .border(1.dp, LumioTheme.colors.outlineVariant, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isDefault) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = LumioTheme.colors.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Default",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isDefault) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerLow,
                    border = if (!activeBgUri.isNullOrBlank()) BorderStroke(1.5.dp, LumioTheme.colors.primary) else BorderStroke(0.6.dp, LumioTheme.colors.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Pick Custom Photo",
                            tint = if (!activeBgUri.isNullOrBlank()) LumioTheme.colors.primary else LumioTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (!activeBgUri.isNullOrBlank()) "Photo Active" else "Upload Photo",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (!activeBgUri.isNullOrBlank()) LumioTheme.colors.onSurface else LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Ambient Gradient Presets
            Text(
                text = "Ambient Gradients",
                style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = LumioTheme.colors.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LumioWallpaperPresets.presets.forEach { preset ->
                    val isSelected = activeBgUri.isNullOrBlank() &&
                        preset.id.equals(activePreset, ignoreCase = true)

                    Surface(
                        onClick = {
                            onSetCustomBackground(null, preset.id, activeDim)
                        },
                        modifier = Modifier
                            .width(104.dp)
                            .height(64.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = if (isSelected) BorderStroke(1.5.dp, LumioTheme.colors.primary) else null,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(preset.colors)),
                            contentAlignment = Alignment.BottomStart,
                        ) {
                            Text(
                                text = preset.name,
                                style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.50f))
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(LumioTheme.colors.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = LumioTheme.colors.onPrimary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dim Scrim Slider
            val hasBackdropActive = !activeBgUri.isNullOrBlank() || !activePreset.isNullOrBlank()

            if (hasBackdropActive) {
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = LumioTheme.colors.outlineVariant, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BACKDROP DIM SCRIM",
                        style = LumioTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                        ),
                        color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                    Text(
                        text = "${(activeDim * 100).toInt()}%",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.onSurface,
                    )
                }

                Text(
                    text = "Controls dark scrim intensity to guarantee text legibility",
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                )

                Slider(
                    value = activeDim,
                    onValueChange = onSetBackgroundDimLevel,
                    valueRange = 0.35f..0.95f,
                    colors = SliderDefaults.colors(
                        thumbColor = LumioTheme.colors.primary,
                        activeTrackColor = LumioTheme.colors.primary,
                        inactiveTrackColor = LumioTheme.colors.surfaceContainerHighest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Done action (changes applied live!)
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LumioTheme.colors.primary,
                    contentColor = LumioTheme.colors.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = "Done",
                    style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun MakeLumioYourOwnSheet(
    preferences: UserPreferences,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomFolderColor: (String?) -> Unit = {},
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onSetThemeMode: (ThemeConfig) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CustomizerSheet(
        preferences = preferences,
        onSetCustomAccentColor = onSetCustomAccentColor,
        onSetCustomFolderColor = onSetCustomFolderColor,
        onSetCustomBackground = onSetCustomBackground,
        onSetBackgroundDimLevel = onSetBackgroundDimLevel,
        onSetThemeMode = onSetThemeMode,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Composable
fun StudioCustomizerSheet(
    preferences: UserPreferences,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomFolderColor: (String?) -> Unit = {},
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onSetThemeMode: (ThemeConfig) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CustomizerSheet(
        preferences = preferences,
        onSetCustomAccentColor = onSetCustomAccentColor,
        onSetCustomFolderColor = onSetCustomFolderColor,
        onSetCustomBackground = onSetCustomBackground,
        onSetBackgroundDimLevel = onSetBackgroundDimLevel,
        onSetThemeMode = onSetThemeMode,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}
