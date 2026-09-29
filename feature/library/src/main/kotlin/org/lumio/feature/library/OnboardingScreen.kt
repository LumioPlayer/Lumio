package org.lumio.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import org.lumio.core.designsystem.component.logo.LumioLogo
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.platform.permission.PermissionUtils
import org.lumio.data.datastore.model.ThemeConfig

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
            // Top Bar: Logo on left, subtle Skip on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LumioLogo(size = 30.dp)
                    Text(
                        text = "LUMIO",
                        style = LumioTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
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
                            style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = LumioTheme.colors.onSurfaceVariant,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // Central Content: Calm, focused 3-step carousel
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> OnboardingWelcomePage()
                    1 -> OnboardingThemePage(
                        selectedTheme = currentTheme,
                        onThemeSelect = viewModel::selectTheme,
                    )
                    2 -> OnboardingPermissionPage(
                        hasPermission = hasPermission,
                        onRequestPermission = {
                            permissionLauncher.launch(PermissionUtils.getRequiredMediaPermissions())
                        },
                    )
                }
            }

            // Bottom Navigation: Subtle indicators and primary Continue/Get Started button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Subtle step dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 20.dp),
                ) {
                    repeat(3) { index ->
                        val isSelected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isSelected) 22.dp else 6.dp,
                            animationSpec = tween(250),
                            label = "dotWidth",
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.outlineVariant,
                            animationSpec = tween(250),
                            label = "dotColor",
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumioTheme.colors.primary,
                        contentColor = LumioTheme.colors.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = if (isLastPage) "Get Started" else "Continue",
                        style = LumioTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingWelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LumioLogo(size = 72.dp)

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Your Media, Refined",
            style = LumioTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = LumioTheme.colors.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Engineered for pure audiophile fidelity and cinematic playback with zero ads or tracking.",
            style = LumioTheme.typography.bodySmall.copy(lineHeight = 18.sp),
            color = LumioTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Feature Highlight Tiles
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OnboardingFeatureCard(
                icon = Icons.Default.PlayCircle,
                title = "Cinematic & Gesture Seeking",
                description = "Instant frame double-tap seek, brightness & volume slides, aspect ratio pills.",
            )
            OnboardingFeatureCard(
                icon = Icons.Default.GraphicEq,
                title = "Audiophile Studio Fidelity",
                description = "FLAC/Hi-Res pass-through, multi-band equalizer, and background music mode.",
            )
            OnboardingFeatureCard(
                icon = Icons.Default.Security,
                title = "Biometric Private Vault",
                description = "Lock private media behind fingerprint or PIN with direct in-vault playback.",
            )
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = LumioTheme.colors.surfaceContainerHigh.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(LumioTheme.colors.primary.copy(alpha = 0.15f)),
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
                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = LumioTheme.colors.onSurface,
                )
                Text(
                    text = description,
                    style = LumioTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OnboardingThemePage(
    selectedTheme: ThemeConfig,
    onThemeSelect: (ThemeConfig) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Appearance & Theme",
            style = LumioTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = LumioTheme.colors.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Select your preferred theme. Tap any option to preview it live below.",
            style = LumioTheme.typography.bodySmall,
            color = LumioTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Live Interactive Mockup
        LiveThemeMockupCard(
            theme = selectedTheme,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeOptionCard(
                title = "OLED Black (Default)",
                subtitle = "Pure #000000 black • Maximum contrast",
                theme = ThemeConfig.BLACK,
                icon = Icons.Default.DarkMode,
                isSelected = selectedTheme == ThemeConfig.BLACK,
                previewColor = Color.Black,
                onClick = { onThemeSelect(ThemeConfig.BLACK) },
            )
            ThemeOptionCard(
                title = "Deep Dark",
                subtitle = "Charcoal surfaces • Low-glare dark mode",
                theme = ThemeConfig.DARK,
                icon = Icons.Default.DarkMode,
                isSelected = selectedTheme == ThemeConfig.DARK,
                previewColor = Color(0xFF161920),
                onClick = { onThemeSelect(ThemeConfig.DARK) },
            )
            ThemeOptionCard(
                title = "Warm Light",
                subtitle = "Clean off-white & cream tones",
                theme = ThemeConfig.LIGHT,
                icon = Icons.Default.LightMode,
                isSelected = selectedTheme == ThemeConfig.LIGHT,
                previewColor = Color(0xFFF7F4EE),
                onClick = { onThemeSelect(ThemeConfig.LIGHT) },
            )
            ThemeOptionCard(
                title = "Amber Glow",
                subtitle = "Warm amber & burnt orange accents",
                theme = ThemeConfig.AMBER,
                icon = Icons.Default.Palette,
                isSelected = selectedTheme == ThemeConfig.AMBER,
                previewColor = Color(0xFF100F0D),
                onClick = { onThemeSelect(ThemeConfig.AMBER) },
            )
            ThemeOptionCard(
                title = "System Default",
                subtitle = "Matches device display settings",
                theme = ThemeConfig.SYSTEM,
                icon = Icons.Default.BrightnessAuto,
                isSelected = selectedTheme == ThemeConfig.SYSTEM,
                previewColor = Color(0xFF2B313F),
                onClick = { onThemeSelect(ThemeConfig.SYSTEM) },
            )
        }
    }
}

@Composable
private fun LiveThemeMockupCard(
    theme: ThemeConfig,
    modifier: Modifier = Modifier,
) {
    val isLight = theme == ThemeConfig.LIGHT
    val bgColor = when (theme) {
        ThemeConfig.BLACK -> Color(0xFF000000)
        ThemeConfig.DARK -> Color(0xFF111317)
        ThemeConfig.LIGHT -> Color(0xFFFFFFFF)
        ThemeConfig.AMBER -> Color(0xFF100F0D)
        ThemeConfig.SYSTEM -> LumioTheme.colors.background
    }
    val surfaceColor = when (theme) {
        ThemeConfig.BLACK -> Color(0xFF121212)
        ThemeConfig.DARK -> Color(0xFF1A1E26)
        ThemeConfig.LIGHT -> Color(0xFFF1F5F9)
        ThemeConfig.AMBER -> Color(0xFF1E1B17)
        ThemeConfig.SYSTEM -> LumioTheme.colors.surfaceContainer
    }
    val textColor = when (theme) {
        ThemeConfig.BLACK -> Color(0xFFF8FAFC)
        ThemeConfig.DARK -> Color(0xFFECEFF2)
        ThemeConfig.LIGHT -> Color(0xFF0F172A)
        ThemeConfig.AMBER -> Color(0xFFF5EFE6)
        ThemeConfig.SYSTEM -> LumioTheme.colors.onSurface
    }
    val textVariantColor = when (theme) {
        ThemeConfig.BLACK -> Color(0xFF94A3B8)
        ThemeConfig.DARK -> Color(0xFF8E98A5)
        ThemeConfig.LIGHT -> Color(0xFF64748B)
        ThemeConfig.AMBER -> Color(0xFFA69E92)
        ThemeConfig.SYSTEM -> LumioTheme.colors.onSurfaceVariant
    }
    val accentColor = when (theme) {
        ThemeConfig.BLACK -> Color(0xFFFFFFFF)
        ThemeConfig.DARK -> Color(0xFF8FA8BF)
        ThemeConfig.LIGHT -> Color(0xFF0F172A)
        ThemeConfig.AMBER -> Color(0xFFFF9800)
        ThemeConfig.SYSTEM -> LumioTheme.colors.primary
    }
    val onAccentColor = when (theme) {
        ThemeConfig.BLACK -> Color(0xFF000000)
        ThemeConfig.DARK -> Color(0xFF0F1A24)
        ThemeConfig.LIGHT -> Color(0xFFFFFFFF)
        ThemeConfig.AMBER -> Color(0xFF381E00)
        ThemeConfig.SYSTEM -> LumioTheme.colors.onPrimary
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (isLight) Color(0xFFE2E8F0) else Color(0xFF282D38)),
        modifier = modifier.fillMaxWidth(),
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(accentColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Now Playing Preview",
                            style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = textColor,
                        )
                        Text(
                            text = "Lumio Audio Engine • FLAC Lossless",
                            style = LumioTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = textVariantColor,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.15f),
                ) {
                    Text(
                        text = "LIVE PREVIEW",
                        style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mini Scrubber Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(surfaceColor),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
        }
    }
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    theme: ThemeConfig,
    icon: ImageVector,
    isSelected: Boolean,
    previewColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) LumioTheme.colors.primary.copy(alpha = 0.10f) else LumioTheme.colors.surfaceContainer,
        border = if (isSelected) BorderStroke(1.5.dp, LumioTheme.colors.primary) else BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Color Swatch
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(previewColor)
                    .border(1.dp, LumioTheme.colors.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (theme == ThemeConfig.LIGHT) Color(0xFF333333) else Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSelected) LumioTheme.colors.primary else LumioTheme.colors.onSurface,
                )
                Text(
                    text = subtitle,
                    style = LumioTheme.typography.labelSmall,
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(LumioTheme.colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = LumioTheme.colors.onPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPermissionPage(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(id = org.lumio.core.designsystem.R.drawable.img_onboarding_permission),
            contentDescription = "Library Access",
            modifier = Modifier.size(200.dp),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = if (hasPermission) "Storage Access Ready" else "Library Access",
            style = LumioTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = LumioTheme.colors.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (hasPermission)
                "Your storage permission is granted. Lumio is ready to index your local audio and video files."
            else
                "Lumio needs permission to read media files from your device storage to discover songs, albums, videos, and folders.",
            style = LumioTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = LumioTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        // Security Guarantee Badge
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = LumioTheme.colors.surfaceContainerHighest.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, LumioTheme.colors.outlineVariant.copy(alpha = 0.3f)),
            modifier = Modifier.padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = LumioTheme.colors.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "100% Offline • Zero Telemetry • Local Only",
                    style = LumioTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = LumioTheme.colors.onSurfaceVariant,
                )
            }
        }

        if (!hasPermission) {
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LumioTheme.colors.primary,
                    contentColor = LumioTheme.colors.onPrimary,
                ),
            ) {
                Icon(
                    imageVector = Icons.Default.FolderShared,
                    contentDescription = null,
                    tint = LumioTheme.colors.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Grant Media Access",
                    style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumioTheme.colors.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, LumioTheme.colors.primary.copy(alpha = 0.4f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = LumioTheme.colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Storage Permission Active",
                        style = LumioTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = LumioTheme.colors.primary,
                    )
                }
            }
        }
    }
}
