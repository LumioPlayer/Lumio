package org.lumio.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.component.wallpaper.LumioWallpaperPresets
import org.lumio.core.designsystem.theme.LumioTheme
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
    FolderColorPreset(null, "Default Zinc", Color(0xFF27272A)),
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0D0D10),
        contentColor = Color.White,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            // Header: Clean & un-cramped
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customizer",
                        style = LumioTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                        ),
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Live theme, folder & ambient palette",
                        style = LumioTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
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
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Reset",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.75f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 1. Accent Color Section
            Text(
                text = "ACCENT COLOR",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = Color.White.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AvailableAccents.forEach { preset ->
                    val isSelected = (activeAccent ?: "#3B82F6").equals(preset.hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(preset.color)
                            .clickable {
                                onSetCustomAccentColor(preset.hex)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = if (preset.hex == "#FFFFFF") Color.Black else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(20.dp))

            // 2. Folder Color Section
            Text(
                text = "FOLDER COLOR",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = Color.White.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Folder pocket & badge tint to match your chosen aesthetics",
                style = LumioTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f),
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AvailableFolderColors.forEach { preset ->
                    val isSelected = if (preset.hex == null) {
                        activeFolderColor == null
                    } else {
                        preset.hex.equals(activeFolderColor, ignoreCase = true)
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(preset.color)
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) Color.White else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable {
                                onSetCustomFolderColor(preset.hex)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = if (preset.hex == "#E4E4E7") Color.Black else Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(20.dp))

            // 3. Backdrop Style (Gradients & Custom Photo)
            Text(
                text = "BACKDROP CANVAS",
                style = LumioTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                ),
                color = Color.White.copy(alpha = 0.7f),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pure AMOLED, subtle luxury gradient, or custom photo",
                style = LumioTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f),
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Pure AMOLED and Custom Photo options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val isDefaultAmoled = activeBgUri.isNullOrBlank() && activePreset.isNullOrBlank()

                Surface(
                    onClick = {
                        onSetCustomBackground(null, null, activeDim)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = LumioTheme.colors.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isDefaultAmoled) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pure AMOLED",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isDefaultAmoled) Color.White else Color.White.copy(alpha = 0.7f),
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
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Pick Custom Photo",
                            tint = if (!activeBgUri.isNullOrBlank()) Color.White else Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (!activeBgUri.isNullOrBlank()) "Photo Active" else "Upload Photo",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (!activeBgUri.isNullOrBlank()) Color.White else Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Ambient Gradient Presets
            Text(
                text = "Ambient Gradients",
                style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.75f),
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
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Contrast Scrim Dim Level Slider
            val hasBackdropActive = !activeBgUri.isNullOrBlank() || !activePreset.isNullOrBlank()

            if (hasBackdropActive) {
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), thickness = 0.5.dp)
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
                        color = Color.White.copy(alpha = 0.7f),
                    )
                    Text(
                        text = "${(activeDim * 100).toInt()}%",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                }

                Text(
                    text = "Controls dark scrim intensity to guarantee text legibility",
                    style = LumioTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f),
                )

                Slider(
                    value = activeDim,
                    onValueChange = onSetBackgroundDimLevel,
                    valueRange = 0.35f..0.95f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Done action (changes already applied live!)
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black,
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
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CustomizerSheet(
        preferences = preferences,
        onSetCustomAccentColor = onSetCustomAccentColor,
        onSetCustomFolderColor = onSetCustomFolderColor,
        onSetCustomBackground = onSetCustomBackground,
        onSetBackgroundDimLevel = onSetBackgroundDimLevel,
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
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CustomizerSheet(
        preferences = preferences,
        onSetCustomAccentColor = onSetCustomAccentColor,
        onSetCustomFolderColor = onSetCustomFolderColor,
        onSetCustomBackground = onSetCustomBackground,
        onSetBackgroundDimLevel = onSetBackgroundDimLevel,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}
