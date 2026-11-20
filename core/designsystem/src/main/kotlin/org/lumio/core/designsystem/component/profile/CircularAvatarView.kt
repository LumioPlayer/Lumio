package org.lumio.core.designsystem.component.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.profile.ProfileIdentity

fun getAvatarPresetIcon(id: String): ImageVector = when (id) {
    "avatar_1" -> Icons.Default.Movie
    "avatar_2" -> Icons.Default.MusicNote
    "avatar_3" -> Icons.Default.Folder
    "avatar_4" -> Icons.Default.Videocam
    "avatar_5" -> Icons.Default.GraphicEq
    "avatar_6" -> Icons.Default.Explore
    "avatar_7" -> Icons.Default.Tune
    else -> Icons.Default.Person
}

@Composable
fun CircularAvatarView(
    avatarId: String,
    customAvatarUri: String? = null,
    frameId: String = "none",
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    showBorderRing: Boolean = false,
    ringColor: Color = LumioTheme.colors.primary,
    iconTint: Color? = null,
) {
    val preset = remember(avatarId) {
        ProfileIdentity.getPreset(avatarId)
    }

    val borderModifier = if (showBorderRing) {
        Modifier
            .border(1.5.dp, ringColor, CircleShape)
            .padding(1.5.dp)
    } else Modifier

    AvatarFrameDecoration(
        frameId = frameId,
        size = size,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(borderModifier)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (!customAvatarUri.isNullOrBlank()) {
                AsyncImage(
                    model = customAvatarUri,
                    contentDescription = "Profile Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val gradient = Brush.verticalGradient(
                    listOf(
                        Color(0xFF2C2C32),
                        Color(0xFF161619),
                    ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(gradient)
                        .border(0.6.dp, Color.White.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = getAvatarPresetIcon(preset.id),
                        contentDescription = preset.name,
                        tint = iconTint ?: Color(0xFFF4F4F5),
                        modifier = Modifier.size(size * 0.48f),
                    )
                }
            }
        }
    }
}
