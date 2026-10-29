package org.lumio.feature.player.component

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.lumio.core.designsystem.component.card.MediaArtworkPlaceholder
import org.lumio.core.designsystem.component.sheet.LumioBottomSheet
import org.lumio.core.designsystem.component.sheet.LumioSheetTile
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.playback.AudioQualityResolver
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerUiState

@Composable
fun AudioActionBottomSheet(
    uiState: PlayerUiState,
    onShowSheet: (ActiveSheet) -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val item = uiState.mediaItem
    val trackInfo = uiState.tracksState.selectedAudioTrack ?: uiState.tracksState.audioTracks.firstOrNull()
    val qualityInfo = remember(item, trackInfo) {
        AudioQualityResolver.resolve(item, trackInfo)
    }

    LumioBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = LumioTheme.colors.surfaceContainerHigh,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile)
                .padding(top = 12.dp, bottom = LumioTheme.spacing.space16),
        ) {
            // Header: Album Artwork (44.dp), Track Title, Artist, Audio Quality Capsule Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = LumioTheme.spacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (item != null) {
                            MediaArtworkPlaceholder(
                                mediaItem = item,
                                modifier = Modifier.fillMaxSize(),
                                isCompact = true,
                            )
                        }
                        val model = item?.uri?.ifBlank { item.path }?.takeIf { it.isNotBlank() }
                        if (model != null) {
                            AsyncImage(
                                model = model,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item?.title ?: "Unknown Track",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = LumioTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item?.artist ?: item?.album ?: "Unknown Artist",
                        style = LumioTheme.typography.bodySmall,
                        color = LumioTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Audio Quality Capsule Badge
                AudioQualityBadge(
                    qualityInfo = qualityInfo,
                    onClick = {
                        onDismiss()
                        onShowSheet(ActiveSheet.MEDIA_INFO)
                    },
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Quick-Action Stadium Pills Grid (2x2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickActionPill(
                    label = "⚡ ${uiState.playbackSpeed}x",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                        onShowSheet(ActiveSheet.SPEED)
                    },
                    isActive = uiState.playbackSpeed != 1.0f,
                    modifier = Modifier.weight(1f),
                )
                val sleepLabel = if (uiState.sleepTimerRemainingMinutes != null) "⏱ ${uiState.sleepTimerRemainingMinutes}m" else "⏱ Off"
                QuickActionPill(
                    label = sleepLabel,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                        onShowSheet(ActiveSheet.SLEEP_TIMER)
                    },
                    isActive = uiState.sleepTimerRemainingMinutes != null,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val eqPreset = uiState.equalizerState.presets.getOrNull(uiState.equalizerState.currentPresetIndex)
                    ?: if (uiState.equalizerState.isEnabled) "Custom" else "Default"
                QuickActionPill(
                    label = "🎚 EQ: $eqPreset",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                        onShowSheet(ActiveSheet.EQUALIZER)
                    },
                    isActive = uiState.equalizerState.isEnabled,
                    modifier = Modifier.weight(1f),
                )
                QuickActionPill(
                    label = "🎧 Audio Output",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDismiss()
                        onShowSheet(ActiveSheet.AUDIO_OUTPUT)
                    },
                    isActive = false,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

            // Action Tiles: Favorite & Media Info
            LumioSheetTile(
                title = if (uiState.isFavorite) "Favorited" else "Favorite",
                subtitle = if (uiState.isFavorite) "Remove track from favorites" else "Add track to favorites",
                leadingIcon = if (uiState.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                contentColor = if (uiState.isFavorite) Color(0xFFE91E63) else null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleFavorite()
                },
            )

            LumioSheetTile(
                title = "Media Information",
                subtitle = "Format, bitrate, sample rate & codec details",
                leadingIcon = Icons.Default.Info,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDismiss()
                    onShowSheet(ActiveSheet.MEDIA_INFO)
                },
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isActive) LumioTheme.colors.primary.copy(alpha = 0.16f) else LumioTheme.colors.surfaceContainerHighest,
        border = BorderStroke(
            1.dp,
            if (isActive) LumioTheme.colors.primary.copy(alpha = 0.40f) else LumioTheme.colors.outlineVariant.copy(alpha = 0.30f),
        ),
        modifier = modifier.height(38.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = LumioTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isActive) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
