package org.lumio.core.designsystem.component.card

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lumio.core.designsystem.theme.LumioMotion
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.tactilePressEffect
import org.lumio.core.model.media.Folder

fun getFolderCategoryIcon(folder: Folder): ImageVector = Icons.Rounded.Folder

fun getFolderCategoryIcon(folderName: String): ImageVector = Icons.Rounded.Folder

@Composable
fun FolderCard(
    folder: Folder,
    onClick: (Folder) -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 88.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val baseModifier = if (modifier == Modifier) Modifier.fillMaxWidth() else modifier

    val defaultFolderColor = if (isSystemInDarkTheme()) {
        Color(0xFF8E8E93) // Apple/Material slate gray
    } else {
        Color(0xFF757575)
    }
    val activeFolderTint = LumioTheme.folderColor ?: defaultFolderColor

    Column(
        modifier = baseModifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(folder) },
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = activeFolderTint,
            modifier = Modifier.size(iconSize),
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = folder.name,
            style = LumioTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
            ),
            color = LumioTheme.colors.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "${folder.itemCount} files",
            style = LumioTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
            ),
            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.70f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
