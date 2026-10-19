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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioCustomizerSheet(
    preferences: UserPreferences,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appearance = preferences.appearance

    var stagedAccent by remember { mutableStateOf(appearance.customAccentColorHex) }
    var stagedBgUri by remember { mutableStateOf(appearance.customBackgroundUri) }
    var stagedPreset by remember { mutableStateOf(appearance.backgroundGradientPreset) }
    var stagedDim by remember { androidx.compose.runtime.mutableFloatStateOf(appearance.backgroundDimLevel) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            stagedBgUri = uri.toString()
            stagedPreset = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0C0C0E),
        contentColor = Color.White,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Studio Customizer",
                            style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Text(
                        text = "Tailor accents, ambient gradients & bespoke backdrops",
                        style = LumioTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                    )
                }

                OutlinedButton(
                    onClick = {
                        stagedAccent = null
                        stagedBgUri = null
                        stagedPreset = null
                        stagedDim = 0.80f
                    },
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, Color.White.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Reset",
                        style = LumioTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 1. Accent Color Section
            Text(
                text = "ACCENT COLOR",
                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AvailableAccents.forEach { preset ->
                    val isSelected = (stagedAccent ?: "#3B82F6").equals(preset.hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(preset.color)
                            .border(
                                width = if (isSelected) 2.5.dp else 0.8.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                shape = CircleShape,
                            )
                            .clickable {
                                stagedAccent = preset.hex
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
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(16.dp))

            // 2. Backdrop Style (Gradients & Custom Photo)
            Text(
                text = "BACKDROP CANVAS",
                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                letterSpacing = 1.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Choose a pure black AMOLED canvas, luxury gradient, or custom photo",
                style = LumioTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.6f),
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Pure AMOLED and Custom Photo options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val isDefaultAmoled = stagedBgUri.isNullOrBlank() && stagedPreset.isNullOrBlank()

                Surface(
                    onClick = {
                        stagedBgUri = null
                        stagedPreset = null
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF141418),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isDefaultAmoled) 1.5.dp else 0.6.dp,
                        color = if (isDefaultAmoled) Color.White else Color.White.copy(alpha = 0.12f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                                .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Pure AMOLED",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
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
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF141418),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (!stagedBgUri.isNullOrBlank()) 1.5.dp else 0.6.dp,
                        color = if (!stagedBgUri.isNullOrBlank()) Color.White else Color.White.copy(alpha = 0.12f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = "Pick Custom Photo",
                            tint = if (!stagedBgUri.isNullOrBlank()) Color.White else Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(32.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (!stagedBgUri.isNullOrBlank()) "Photo Selected" else "Upload Photo",
                            style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (!stagedBgUri.isNullOrBlank()) Color.White else Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Ambient Gradient Presets
            Text(
                text = "Ambient Gradients",
                style = LumioTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.8f),
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LumioWallpaperPresets.presets.forEach { preset ->
                    val isSelected = stagedBgUri.isNullOrBlank() &&
                        preset.id.equals(stagedPreset, ignoreCase = true)

                    Surface(
                        onClick = {
                            stagedBgUri = null
                            stagedPreset = preset.id
                        },
                        modifier = Modifier
                            .width(100.dp)
                            .height(64.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (isSelected) 2.dp else 0.6.dp,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.15f),
                        ),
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
                                    .background(Color.Black.copy(alpha = 0.45f))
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

            // 3. Contrast Scrim Dim Level Slider (when custom background or gradient is active)
            val hasBackdropActive = !stagedBgUri.isNullOrBlank() || !stagedPreset.isNullOrBlank()

            if (hasBackdropActive) {
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "BACKDROP DIM SCRIM",
                        style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "${(stagedDim * 100).toInt()}%",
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
                    value = stagedDim,
                    onValueChange = { stagedDim = it },
                    valueRange = 0.35f..0.95f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Save & Apply and Cancel actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.6f))
                }

                Button(
                    onClick = {
                        onSetCustomAccentColor(stagedAccent)
                        onSetCustomBackground(stagedBgUri, stagedPreset, stagedDim)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save & Apply",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun MakeLumioYourOwnSheet(
    preferences: UserPreferences,
    onSetCustomAccentColor: (String?) -> Unit,
    onSetCustomBackground: (uri: String?, gradientPreset: String?, dimLevel: Float) -> Unit,
    onSetBackgroundDimLevel: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StudioCustomizerSheet(
        preferences = preferences,
        onSetCustomAccentColor = onSetCustomAccentColor,
        onSetCustomBackground = onSetCustomBackground,
        onSetBackgroundDimLevel = onSetBackgroundDimLevel,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}
