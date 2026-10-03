package org.lumio.feature.library

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Quality profiles for the metal shader effect.
 */
enum class MetalShaderQuality {
    HIGH,
    NORMAL,
    LOW,
}

/**
 * AGSL (Android Graphics Shading Language) source code for the subtle brushed metal effect.
 *
 * Executes entirely on the GPU:
 * - Computes normalized UV coordinates from fragCoord / resolution.
 * - Computes a predominantly horizontal brushed micro-grain texture using sinusoidal harmonics.
 * - Simulates a soft diagonal specular reflection band slowly sweeping across the surface.
 * - Modulates the specular reflection with the brushed grooves (anisotropic scattering).
 * - Blends into Lumio's dark palette (~#111317) without causing harsh highlights or color distortion.
 */
private const val METAL_SHADER_SRC = """
    uniform float2 resolution;
    uniform float time;
    uniform float intensity;

    half4 main(float2 fragCoord) {
        float2 uv = fragCoord / resolution;

        // 1. Base dark-metallic palette matching Lumio dark theme (~#111317)
        half3 baseColor = half3(0.067, 0.075, 0.090);

        // 2. Subtle vertical ambient grounding gradient
        baseColor += half3(0.012, 0.015, 0.018) * (1.0 - uv.y);

        // 3. Directional brushed texture: predominantly horizontal micro-grooves
        // Bounded coordinate wrapping ensures maximum floating-point precision on high-DPI screens
        float rawCoord = fragCoord.y + fragCoord.x * 0.04;
        float brushCoord = fract(rawCoord * 0.08) * 62.831853;
        float grain = sin(brushCoord * 1.8) * 0.35
                    + sin(brushCoord * 4.9 + 2.1) * 0.25
                    + sin(brushCoord * 11.3 + 4.5) * 0.2
                    + sin(brushCoord * 27.1 + 1.7) * 0.2;

        float brushedPattern = grain * 0.035 * intensity;

        // 4. Moving soft specular reflection band
        // Gently oscillates across the screen along a diagonal axis
        float lightCenter = 0.5 + 0.38 * sin(time * 0.18);
        float lightCoord = uv.x * 0.75 + uv.y * 0.25;
        float dist = abs(lightCoord - lightCenter);
        float light = smoothstep(0.40, 0.0, dist);
        float specular = light * light;

        // 5. Anisotropic reflection modulation: light scatters across the micro-grooves
        float reflection = specular * (0.85 + 0.15 * grain) * 0.065 * intensity;

        // 6. Combine base metallic color + subtle brushed micro-texture + soft specular sheen
        half3 finalColor = baseColor 
                         + half3(0.020, 0.025, 0.030) * brushedPattern 
                         + half3(0.060, 0.070, 0.085) * reflection;

        return half4(finalColor, 1.0);
    }
"""

/**
 * Isolated, reusable Jetpack Compose background component providing a subtle animated metal
 * surface using AGSL (Android Graphics Shading Language) on Android 13+ (API 33+) with a lightweight
 * static fallback on older Android versions.
 *
 * Performance and battery guarantees:
 * - Frame pacing is strictly capped at ~30 FPS (33ms interval) via non-blocking coroutine pacing.
 * - Time uniform updates are observed ONLY in the Draw phase (via [Modifier.drawWithCache]),
 *   ensuring ZERO recompositions of the parent HomeScreen or sibling UI components.
 * - Animation automatically freezes (0 frame updates) during:
 *   - Android Power Save Mode
 *   - Accessibility "Reduce Motion" / animation scale disabled
 *   - Lifecycle inactivity (screen paused, stopped, or backgrounded)
 *   - When [animationEnabled] is false
 * - When paused, a static metal frame remains visible instead of blanking out.
 */
@Composable
fun MetalShaderBackground(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    animationEnabled: Boolean = true,
    intensity: Float = 1.0f,
    quality: MetalShaderQuality = MetalShaderQuality.HIGH,
) {
    if (!enabled) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // 1. Detect Android Power Save Mode
    var isPowerSaveMode by remember {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        mutableStateOf(pm?.isPowerSaveMode ?: false)
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                isPowerSaveMode = pm?.isPowerSaveMode ?: false
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    // 2. Detect Android "Reduce Motion" / Animator Duration Scale = 0
    var isReduceMotion by remember {
        mutableStateOf(isReduceMotionActive(context))
    }

    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                isReduceMotion = isReduceMotionActive(context)
            }
        }
        try {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.contentResolver.unregisterContentObserver(observer)
            } catch (_: Exception) {
            }
        }
    }

    // 3. Detect Lifecycle state (only animate when RESUMED and active)
    var isLifecycleResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isLifecycleResumed = event.targetState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Consolidated condition for active animation
    val shouldAnimate = animationEnabled &&
        !isPowerSaveMode &&
        !isReduceMotion &&
        isLifecycleResumed &&
        quality != MetalShaderQuality.LOW

    val effectiveIntensity = when (quality) {
        MetalShaderQuality.HIGH -> intensity
        MetalShaderQuality.NORMAL -> intensity * 0.8f
        MetalShaderQuality.LOW -> 0f
    }

    // Android 13+ (API 33+) supports RuntimeShader and AGSL
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && quality != MetalShaderQuality.LOW) {
        MetalShaderAgslImpl(
            modifier = modifier,
            shouldAnimate = shouldAnimate,
            intensity = effectiveIntensity,
        )
    } else {
        MetalShaderFallback(
            modifier = modifier,
        )
    }
}

/**
 * Checks system animation reduction preferences across Android versions.
 */
private fun isReduceMotionActive(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= 34) {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        if (am?.isReduceMotionEnabled == true) {
            return true
        }
    }
    return try {
        val durationScale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
        durationScale == 0f
    } catch (_: Exception) {
        false
    }
}

// Oscillation period of sin(time * 0.18): 2*PI / 0.18 = 34.906585s
private const val TIME_PERIOD_SECONDS = 34.906585f

/**
 * Hardware-accelerated AGSL implementation isolated to Android 13+ (API 33+).
 *
 * Frame pacing is locked to ~30 FPS (33ms). State reads are confined strictly to the Draw phase
 * inside [Modifier.drawWithCache], isolating redraw to the hardware RenderNode without causing
 * Compose recompositions.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun MetalShaderAgslImpl(
    modifier: Modifier = Modifier,
    shouldAnimate: Boolean,
    intensity: Float,
) {
    val shader = remember { RuntimeShader(METAL_SHADER_SRC) }
    val brush = remember(shader) { ShaderBrush(shader) }
    val animTimeState = remember { mutableFloatStateOf(0f) }

    // ~30 FPS frame pacing ticker (approx 33.33ms interval)
    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = System.nanoTime()
        while (isActive) {
            delay(33L)
            val now = System.nanoTime()
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
            lastNanos = now
            val nextTime = animTimeState.floatValue + dt
            animTimeState.floatValue = if (nextTime >= TIME_PERIOD_SECONDS) nextTime - TIME_PERIOD_SECONDS else nextTime
        }
    }

    Spacer(
        modifier = modifier
            .drawWithCache {
                shader.setFloatUniform("resolution", size.width, size.height)
                onDrawBehind {
                    // Draw-phase only uniform binding: triggers GPU draw without Compose recomposition
                    shader.setFloatUniform("time", animTimeState.floatValue)
                    shader.setFloatUniform("intensity", intensity)
                    drawRect(brush = brush)
                }
            },
    )
}

/**
 * Lightweight static fallback for API < 33 (Android 6.0 - 12L) or [MetalShaderQuality.LOW].
 *
 * Uses Compose's built-in [Brush.linearGradient] to render a subtle dark metallic gradient.
 * Requires 0 continuous animation, 0 RuntimeShader instances, and 0 frame updates.
 */
@Composable
private fun MetalShaderFallback(
    modifier: Modifier = Modifier,
) {
    val fallbackBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF101216),
                Color(0xFF14171E),
                Color(0xFF181C24),
                Color(0xFF13161C),
                Color(0xFF101216),
            ),
            start = Offset(0f, 0f),
            end = Offset(800f, 1200f),
        )
    }
    Spacer(
        modifier = modifier
            .background(fallbackBrush),
    )
}
