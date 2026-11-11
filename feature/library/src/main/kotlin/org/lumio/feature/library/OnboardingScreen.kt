package org.lumio.feature.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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

    val pagerState = rememberPagerState(pageCount = { 4 })

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color.Black,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Bar: Clean minimal branding & Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LumioLogo(size = 26.dp)
                    Text(
                        text = "LUMIO",
                        style = LumioTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp,
                        ),
                        color = Color.White,
                    )
                }

                if (pagerState.currentPage < 3) {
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
                            ),
                            color = Color.White.copy(alpha = 0.5f),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // Minimalist Content Viewport
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> OnboardingWelcomePage()
                    1 -> OnboardingVideoPage()
                    2 -> OnboardingAudioPage()
                    3 -> OnboardingStudioPage()
                }
            }

            // Bottom Navigation: Indicator lines & Clean Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Minimalist indicator bars
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 28.dp),
                ) {
                    repeat(4) { index ->
                        val isSelected = pagerState.currentPage == index
                        val barWidth by animateDpAsState(
                            targetValue = if (isSelected) 36.dp else 12.dp,
                            animationSpec = tween(300),
                            label = "barWidth",
                        )
                        val barColor by animateColorAsState(
                            targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                            animationSpec = tween(300),
                            label = "barColor",
                        )
                        Box(
                            modifier = Modifier
                                .height(3.dp)
                                .width(barWidth)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(barColor)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                },
                        )
                    }
                }

                val isLastPage = pagerState.currentPage == 3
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
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    val buttonText = when {
                        !isLastPage -> "Continue"
                        !hasPermission -> "Grant Storage Access"
                        else -> "Enter Lumio"
                    }
                    Text(
                        text = buttonText,
                        style = LumioTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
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
private fun OnboardingWelcomePage(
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
        Image(
            painter = painterResource(org.lumio.core.designsystem.R.drawable.img_onboarding_1),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(bottom = 16.dp),
            contentScale = ContentScale.Fit,
        )

        Text(
            text = "01 / WELCOME",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
                fontSize = 11.sp,
            ),
            color = Color.White.copy(alpha = 0.45f),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "MEET LUMIO.\nYOUR MEDIA.",
            style = LumioTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.8).sp,
                lineHeight = 48.sp,
                fontSize = 44.sp,
            ),
            color = Color.White,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "No accounts. No recommendation feeds. No telemetry watching what you watch. What lives on your hardware is sovereign, confidential, and exclusively yours.",
            style = LumioTheme.typography.bodyLarge.copy(
                lineHeight = 28.sp,
                fontSize = 17.sp,
            ),
            color = Color.White.copy(alpha = 0.7f),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "100% OFFLINE • ZERO TELEMETRY • ZERO ADS",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = Color.White.copy(alpha = 0.45f),
        )
    }
}

@Composable
private fun OnboardingVideoPage(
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
        Image(
            painter = painterResource(org.lumio.core.designsystem.R.drawable.img_onboarding_2),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(bottom = 16.dp),
            contentScale = ContentScale.Fit,
        )

        Text(
            text = "02 / VIDEO",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
                fontSize = 11.sp,
            ),
            color = Color.White.copy(alpha = 0.45f),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "CINEMA FIDELITY.\nRAW SILICON.",
            style = LumioTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.8).sp,
                lineHeight = 48.sp,
                fontSize = 44.sp,
            ),
            color = Color.White,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Direct MediaCodec hardware pipeline for 4K HDR. Native C++ LibASS engine for styled subtitles, smooth scrubbing with zero obstruction, and seamless Picture-in-Picture.",
            style = LumioTheme.typography.bodyLarge.copy(
                lineHeight = 28.sp,
                fontSize = 17.sp,
            ),
            color = Color.White.copy(alpha = 0.7f),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "HARDWARE ACCELERATION • NATIVE LIBASS • PIP",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = Color.White.copy(alpha = 0.45f),
        )
    }
}

@Composable
private fun OnboardingAudioPage(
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
        Image(
            painter = painterResource(org.lumio.core.designsystem.R.drawable.img_onboarding_3),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(bottom = 16.dp),
            contentScale = ContentScale.Fit,
        )

        Text(
            text = "03 / AUDIO",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
                fontSize = 11.sp,
            ),
            color = Color.White.copy(alpha = 0.45f),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "HI-FI SOUND.\nIMMERSIVE MUSIC.",
            style = LumioTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.8).sp,
                lineHeight = 48.sp,
                fontSize = 44.sp,
            ),
            color = Color.White,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "High-fidelity local audio player with background playback, synchronized real-time lyrics, gapless queue management, and lossless studio sound at full dynamic range.",
            style = LumioTheme.typography.bodyLarge.copy(
                lineHeight = 28.sp,
                fontSize = 17.sp,
            ),
            color = Color.White.copy(alpha = 0.7f),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "SYNCED LYRICS • BACKGROUND PLAYBACK • LOSSLESS AUDIO",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = Color.White.copy(alpha = 0.45f),
        )
    }
}

@Composable
private fun OnboardingStudioPage(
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
        Image(
            painter = painterResource(org.lumio.core.designsystem.R.drawable.img_onboarding_4),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(bottom = 16.dp),
            contentScale = ContentScale.Fit,
        )

        Text(
            text = "04 / STUDIO",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.5.sp,
                fontSize = 11.sp,
            ),
            color = Color.White.copy(alpha = 0.45f),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "MAKE IT YOURS.\nCUSTOM STYLE.",
            style = LumioTheme.typography.displayMedium.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.8).sp,
                lineHeight = 48.sp,
                fontSize = 44.sp,
            ),
            color = Color.White,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Personalize your media experience with dynamic themes, custom accent colors, intuitive gesture tuning, and tactile controls designed for speed and clarity.",
            style = LumioTheme.typography.bodyLarge.copy(
                lineHeight = 28.sp,
                fontSize = 17.sp,
            ),
            color = Color.White.copy(alpha = 0.7f),
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "DYNAMIC THEMES • CUSTOM ACCENTS • GESTURE TUNING",
            style = LumioTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
            ),
            color = Color.White.copy(alpha = 0.45f),
        )
    }
}
