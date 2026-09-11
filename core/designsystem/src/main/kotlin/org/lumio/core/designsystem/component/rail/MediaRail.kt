package org.lumio.core.designsystem.component.rail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.component.card.MediaCard
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.model.media.MediaItem
import org.lumio.core.model.playback.PlaybackPosition

@Composable
fun MediaRail(
    title: String,
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    onSeeAllClick: (() -> Unit)? = null,
    onItemLongClick: ((MediaItem) -> Unit)? = null,
    positions: Map<String, PlaybackPosition> = emptyMap(),
    format: CardFormat = CardFormat.LANDSCAPE,
) {
    if (items.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = LumioTheme.spacing.marginMobile),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = LumioTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = LumioTheme.colors.onSurface,
            )

            if (onSeeAllClick != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSeeAllClick() }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "See all",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = LumioTheme.colors.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = null,
                        tint = LumioTheme.colors.onSurfaceVariant,
                        modifier = Modifier.size(10.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(LumioTheme.spacing.space12))

        // Horizontal Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = LumioTheme.spacing.marginMobile),
            horizontalArrangement = Arrangement.spacedBy(LumioTheme.spacing.gutter),
        ) {
            items(items, key = { it.id }, contentType = { "media_card" }) { item ->
                MediaCard(
                    mediaItem = item,
                    onClick = onItemClick,
                    onLongClick = onItemLongClick,
                    position = positions[item.id],
                    format = format,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}
