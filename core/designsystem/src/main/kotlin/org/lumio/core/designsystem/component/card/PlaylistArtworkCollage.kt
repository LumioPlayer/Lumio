package org.lumio.core.designsystem.component.card

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import org.lumio.core.designsystem.theme.LumioTheme

@Composable
fun PlaylistArtworkCollage(
    artworkUris: List<String>,
    modifier: Modifier = Modifier,
    shape: Shape = LumioTheme.customShapes.control,
    contentDescription: String? = null,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        if (artworkUris.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LumioTheme.colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    contentDescription = contentDescription,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else if (artworkUris.size in 1..3) {
            AsyncImage(
                model = artworkUris.first(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f)) {
                    AsyncImage(
                        model = artworkUris[0],
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                    AsyncImage(
                        model = artworkUris[1],
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                }
                Row(modifier = Modifier.weight(1f)) {
                    AsyncImage(
                        model = artworkUris[2],
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                    AsyncImage(
                        model = artworkUris[3],
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    )
                }
            }
        }
    }
}
