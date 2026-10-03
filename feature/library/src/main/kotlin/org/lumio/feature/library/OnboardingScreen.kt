package org.lumio.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.platform.permission.PermissionUtils

@Composable
fun OnboardingScreen(
    onCompleteOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val currentTheme by viewModel.currentTheme.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(PermissionUtils.hasMediaPermission(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = PermissionUtils.hasMediaPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        hasPermission = PermissionUtils.hasMediaPermission(context)
    }

    val completePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        hasPermission = PermissionUtils.hasMediaPermission(context)
        viewModel.completeOnboarding(currentTheme)
        onCompleteOnboarding()
    }

    val pagerState = rememberPagerState(pageCount = { 3 })

    Surface(
        modifier = modifier.fillMaxSize(),
        color = LumioTheme.colors.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Bar: Clean typography branding & subtle Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LumioLogo(size = 28.dp)
                    Text(
                        text = "LUMIO",
                        style = LumioTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                        ),
                        color = LumioTheme.colors.onSurface,
                    )
                }

                if (pagerState.currentPage < 2) {
                    TextButton(
                        onClick = {
                            viewModel.completeOnboarding(currentTheme)
                            onCompleteOnboarding()
                        },
                    ) {
                        Text(
                            text = "Skip",
                            style = LumioTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.5.sp,
                            ),
                            color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // Central Feature & Guide Viewport
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> OnboardingGesturesPage()
                    1 -> OnboardingFidelityPage()
                    2 -> OnboardingPermissionPage(hasPermission = hasPermission)
                }
            }

            // Bottom Navigation: Elegant dots and Action Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Minimalist step indicator pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 28.dp),
                ) {
                    repeat(3) { index ->
                        val isSelected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isSelected) 28.dp else 6.dp,
                            animationSpec = tween(300),
                            label = "dotWidth",
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant.copy(alpha = 0.4f),
                            animationSpec = tween(300),
                            label = "dotColor",
                        )
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                },
                        )
                    }
                }

                val isLastPage = pagerState.currentPage == 2
                Button(
                    onClick = {
                        if (!isLastPage) {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            if (!hasPermission) {
                                completePermissionLauncher.launch(PermissionUtils.getRequiredMediaPermissions())
                            } else {
                                viewModel.completeOnboarding(currentTheme)
                                onCompleteOnboarding()
                            }
                        }
                    },
                    shape = LumioTheme.customShapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primary,
                        contentColor = LumioTheme.colors.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    val buttonText = when {
                        !isLastPage -> "Continue"
                        !hasPermission -> "Grant Access"
                        else -> "Enter Lumio"
                    }
                    Text(
                        text = buttonText,
                        style = LumioTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                        ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isLastPage && hasPermission) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingGesturesPage(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "01 / GESTURES",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
            ),
            color = LumioTheme.colors.primary,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Effortless In-Player Control",
            style = LumioTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
            color = LumioTheme.colors.onSurface,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Navigate and control playback seamlessly without reaching for small buttons.",
            style = LumioTheme.typography.bodyMedium,
            color = LumioTheme.colors.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            GestureGuideRow(
                icon = Icons.Default.BrightnessMedium,
                title = "Left Edge Swipe",
                subtitle = "Slide up or down to adjust screen brightness",
            )
            GestureGuideRow(
                icon = Icons.AutoMirrored.Filled.VolumeUp,
                title = "Right Edge Swipe",
                subtitle = "Slide up or down to adjust volume",
            )
            GestureGuideRow(
                icon = Icons.Default.FastForward,
                title = "Double Tap Sides",
                subtitle = "Quickly seek forward or backward by 10s",
            )
            GestureGuideRow(
                icon = Icons.Default.AspectRatio,
                title = "Pinch to Fill",
                subtitle = "Pinch to toggle between original aspect and full screen",
            )
        }
    }
}

@Composable
private fun OnboardingFidelityPage(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "02 / FIDELITY",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
            ),
            color = LumioTheme.colors.primary,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Pure Formats & High Fidelity",
            style = LumioTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
            color = LumioTheme.colors.onSurface,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Engineered for uncompromising local offline playback.",
            style = LumioTheme.typography.bodyMedium,
            color = LumioTheme.colors.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            GestureGuideRow(
                icon = Icons.Default.Lock,
                title = "100% Offline Sanctuary",
                subtitle = "No feeds, no tracking, and zero ads. Your files remain private.",
            )
            GestureGuideRow(
                icon = Icons.Default.GraphicEq,
                title = "Lossless Audio Engine",
                subtitle = "FLAC, ALAC, Opus, MP3 up to 24-bit/192kHz studio quality.",
            )
            GestureGuideRow(
                icon = Icons.Default.Subtitles,
                title = "Advanced Subtitles & MKV",
                subtitle = "Hardware-accelerated HDR playback and rich ASS/SSA styled anime subtitles.",
            )
        }
    }
}

@Composable
private fun OnboardingPermissionPage(
    hasPermission: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "03 / MEDIA ACCESS",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
            ),
            color = LumioTheme.colors.primary,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Unlock Your Media Library",
            style = LumioTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
            ),
            color = LumioTheme.colors.onSurface,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Grant access so Lumio can index and organize your videos and audio.",
            style = LumioTheme.typography.bodyMedium,
            color = LumioTheme.colors.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = LumioTheme.colors.surfaceContainerLow,
            border = BorderStroke(
                0.5.dp,
                LumioTheme.colors.outlineVariant.copy(alpha = 0.3f),
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (hasPermission) {
                                    LumioTheme.colors.primary.copy(alpha = 0.15f)
                                } else {
                                    LumioTheme.colors.surfaceContainerHigh
                                }
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (hasPermission) Icons.Default.Check else Icons.Default.Folder,
                            contentDescription = null,
                            tint = LumioTheme.colors.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column {
                        Text(
                            text = if (hasPermission) "Media Library Connected" else "Media Access Required",
                            style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = LumioTheme.colors.onSurface,
                        )
                        Text(
                            text = if (hasPermission) "Your audio and video files are ready" else "Required to discover videos and audio",
                            style = LumioTheme.typography.bodySmall,
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                }

                HorizontalDivider(color = LumioTheme.colors.outlineVariant.copy(alpha = 0.2f), thickness = 0.5.dp)

                Text(
                    text = "Lumio indexes your files directly on your device. Zero telemetry, zero uploads, and no external tracking.",
                    style = LumioTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = LumioTheme.colors.onSurfaceVariant.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun GestureGuideRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = LumioTheme.colors.surfaceContainerLow,
        border = BorderStroke(
            0.5.dp,
            LumioTheme.colors.outlineVariant.copy(alpha = 0.3f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(LumioTheme.colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = LumioTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
                Text(
                    text = subtitle,
                    style = LumioTheme.typography.bodySmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}
