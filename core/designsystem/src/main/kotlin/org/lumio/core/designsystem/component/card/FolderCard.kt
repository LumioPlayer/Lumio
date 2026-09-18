package org.lumio.core.designsystem.component.card

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.Folder

@Composable
fun FolderCard(
    folder: Folder,
    onClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(160.dp)
            .clickable { onClick(folder) },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .clip(RoundedCornerShape(12.dp))
                .background(LumioTheme.colors.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = null,
                tint = LumioTheme.colors.primary,
                modifier = Modifier.size(48.dp),
            )

            // Item count badge
            if (folder.itemCount > 0) {
                Text(
                    text = "${folder.itemCount} items",
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .background(
                            color = LumioTheme.colors.surfaceContainerHighest,
                            shape = RoundedCornerShape(4.dp),
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

        Text(
            text = folder.name,
            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = LumioTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        val relativePath = folder.path.substringAfter("/storage/emulated/0/").ifBlank { "" }
        if (relativePath.isNotBlank() && relativePath != folder.name) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = relativePath,
                style = LumioTheme.typography.labelSmall,
                color = LumioTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
