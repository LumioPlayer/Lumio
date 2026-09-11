package org.lumio.core.designsystem.component.state

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.lumio.core.designsystem.component.card.CardFormat
import org.lumio.core.designsystem.theme.LumioTheme

@Composable
fun rememberShimmerBrush(
    baseColor: Color = LumioTheme.colors.surfaceContainerHigh,
    highlightColor: Color = LumioTheme.colors.surfaceContainerHighest,
): Brush {
    val transition = rememberInfiniteTransition(label = "lumioShimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "lumioShimmerTranslate",
    )

    return Brush.linearGradient(
        colors = listOf(
            baseColor.copy(alpha = 0.6f),
            highlightColor.copy(alpha = 0.95f),
            baseColor.copy(alpha = 0.6f),
        ),
        start = Offset(translateAnim - 400f, translateAnim - 400f),
        end = Offset(translateAnim, translateAnim),
    )
}

@Composable
fun Modifier.lumioPlaceholder(
    shape: Shape = RoundedCornerShape(8.dp),
    brush: Brush? = null,
    color: Color = LumioTheme.colors.surfaceContainerHigh,
): Modifier {
    val effectiveBrush = brush ?: rememberShimmerBrush(baseColor = color)
    return this
        .clip(shape)
        .background(effectiveBrush)
}

@Composable
fun MediaCardSkeleton(
    format: CardFormat = CardFormat.LANDSCAPE,
    modifier: Modifier = Modifier,
) {
    val cardWidth = when (format) {
        CardFormat.LANDSCAPE -> 210.dp
        CardFormat.SQUARE -> 150.dp
        CardFormat.POSTER -> 135.dp
    }
    val aspect = when (format) {
        CardFormat.LANDSCAPE -> 16f / 9f
        CardFormat.SQUARE -> 1f
        CardFormat.POSTER -> 2f / 3f
    }

    Column(
        modifier = modifier.width(cardWidth),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .lumioPlaceholder(shape = RoundedCornerShape(12.dp)),
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(13.dp)
                .lumioPlaceholder(shape = RoundedCornerShape(4.dp)),
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(10.dp)
                .lumioPlaceholder(shape = RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
fun MediaListItemSkeleton(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .lumioPlaceholder(shape = RoundedCornerShape(8.dp)),
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(14.dp)
                    .lumioPlaceholder(shape = RoundedCornerShape(4.dp)),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(11.dp)
                    .lumioPlaceholder(shape = RoundedCornerShape(3.dp)),
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Box(
            modifier = Modifier
                .width(36.dp)
                .height(11.dp)
                .lumioPlaceholder(shape = RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
fun SearchSkeleton(
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        items(8) {
            MediaCardSkeleton(format = CardFormat.LANDSCAPE)
        }
    }
}

@Composable
fun HomeSkeleton(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Hero Skeleton
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(190.dp)
                .lumioPlaceholder(shape = RoundedCornerShape(16.dp)),
        )

        // Rail 1 Skeleton
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .width(130.dp)
                    .height(18.dp)
                    .lumioPlaceholder(shape = RoundedCornerShape(4.dp)),
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(4) {
                    MediaCardSkeleton(format = CardFormat.LANDSCAPE)
                }
            }
        }

        // Rail 2 Skeleton
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .width(110.dp)
                    .height(18.dp)
                    .lumioPlaceholder(shape = RoundedCornerShape(4.dp)),
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(4) {
                    MediaCardSkeleton(format = CardFormat.SQUARE)
                }
            }
        }
    }
}

@Composable
fun FolderCardSkeleton(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.width(160.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .lumioPlaceholder(shape = RoundedCornerShape(12.dp)),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(14.dp)
                .lumioPlaceholder(shape = RoundedCornerShape(4.dp)),
        )
    }
}

@Composable
fun FolderListItemSkeleton(
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .lumioPlaceholder(shape = RoundedCornerShape(8.dp)),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(14.dp)
                    .lumioPlaceholder(shape = RoundedCornerShape(4.dp)),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.3f)
                    .height(11.dp)
                    .lumioPlaceholder(shape = RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
fun FoldersSkeleton(
    viewMode: String = "GRID",
    modifier: Modifier = Modifier,
) {
    when (viewMode) {
        "LIST", "DETAILED" -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp),
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .width(110.dp)
                            .height(14.dp)
                            .lumioPlaceholder(shape = RoundedCornerShape(4.dp)),
                    )
                }
                items(8) {
                    FolderListItemSkeleton()
                }
            }
        }
        else -> {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = modifier.fillMaxSize(),
            ) {
                items(10) {
                    FolderCardSkeleton()
                }
            }
        }
    }
}

