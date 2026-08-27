package org.lumio.core.designsystem.component.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.theme.LumioTheme

@Composable
fun EmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.VideoLibrary,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(LumioTheme.spacing.space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = LumioTheme.colors.outlineVariant,
            modifier = Modifier.size(64.dp),
        )

        Spacer(modifier = Modifier.height(LumioTheme.spacing.space16))

        Text(
            text = title,
            style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = LumioTheme.colors.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(LumioTheme.spacing.space8))

        Text(
            text = description,
            style = LumioTheme.typography.bodyMedium,
            color = LumioTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(LumioTheme.spacing.space24))

            Button(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LumioTheme.colors.primaryContainer,
                    contentColor = LumioTheme.colors.onPrimaryContainer,
                ),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
