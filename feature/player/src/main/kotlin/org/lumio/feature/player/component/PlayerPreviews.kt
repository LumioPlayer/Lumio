package org.lumio.feature.player.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.lumio.core.designsystem.theme.LumioTheme
import org.lumio.core.designsystem.theme.MultiDevicePreviews
import org.lumio.core.model.media.MediaItem
import org.lumio.core.platform.audio.EqualizerBandModel
import org.lumio.core.platform.audio.EqualizerState
import org.lumio.feature.player.PlayerUiState
import org.lumio.media.playback.api.PlaybackState
import org.lumio.media.playback.api.TracksState

val PreviewMockEqualizer = EqualizerState(
    isAvailable = true,
    isEnabled = true,
    currentPresetIndex = 0,
    presets = listOf("Normal", "Classical", "Dance", "Flat", "Folk"),
    bands = listOf(
        EqualizerBandModel(0, 60, "60 Hz", 400, "+4 dB"),
        EqualizerBandModel(1, 230, "230 Hz", 200, "+2 dB"),
        EqualizerBandModel(2, 910, "910 Hz", 0, "0 dB"),
        EqualizerBandModel(3, 3600, "3.6 kHz", -200, "-2 dB"),
        EqualizerBandModel(4, 14000, "14 kHz", 300, "+3 dB"),
    ),
    bassBoostStrength = 350,
    virtualizerStrength = 200,
    loudnessGainMb = 500,
    isDialogueClarityEnabled = true,
)

val PreviewMockPlayerUiState = PlayerUiState(
    mediaItem = MediaItem(
        id = "sample-1",
        title = "Lumio Cinematic Experience - Big Buck Bunny 4K HDR",
        durationMs = 180000L,
    ),
    playbackState = PlaybackState.Ready(isPlaying = true),
    isControlsVisible = true,
    currentPosition = 45.seconds,
    duration = 3.minutes,
    abRepeatStart = 15.seconds,
    abRepeatEnd = 75.seconds,
    playbackSpeed = 1.25f,
    tracksState = TracksState(selectedSubtitleTrackId = "sub1"),
    equalizerState = PreviewMockEqualizer,
)

@MultiDevicePreviews
@Preview(name = "Phone Portrait", device = "spec:width=412dp,height=915dp", showBackground = true)
@Composable
fun PlayerControlsPortraitPreview() {
    LumioTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0C)),
        ) {
            PlaybackControls(
                uiState = PreviewMockPlayerUiState,
                onBackClick = {},
                onTogglePlayPause = {},
                onSeekTo = {},
                onSeekBy = {},
                onPlayNext = {},
                onPlayPrevious = {},
                onToggleLock = {},
                onShowSheet = {},
                isPortrait = true,
            )
        }
    }
}

@MultiDevicePreviews
@Preview(name = "Phone Landscape", device = "spec:width=915dp,height=412dp", showBackground = true)
@Composable
fun PlayerControlsLandscapePreview() {
    LumioTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0C)),
        ) {
            PlaybackControls(
                uiState = PreviewMockPlayerUiState,
                onBackClick = {},
                onTogglePlayPause = {},
                onSeekTo = {},
                onSeekBy = {},
                onPlayNext = {},
                onPlayPrevious = {},
                onToggleLock = {},
                onShowSheet = {},
                isPortrait = false,
            )
        }
    }
}

@MultiDevicePreviews
@Preview(name = "Landscape Side Sheet", device = "spec:width=915dp,height=412dp", showBackground = true)
@Composable
fun PlayerControlsLandscapeSideSheetPreview() {
    LumioTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0C)),
        ) {
            EqualizerSheet(
                equalizerState = PreviewMockEqualizer,
                onToggleEnabled = {},
                onBandLevelChange = { _, _ -> },
                onSelectPreset = {},
                onReset = {},
                onDismiss = {},
                onToggleDialogueClarity = {},
            )
        }
    }
}

@MultiDevicePreviews
@Preview(name = "Tablet", device = "spec:width=1280dp,height=800dp", showBackground = true)
@Composable
fun PlayerControlsTabletPreview() {
    LumioTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0A0C)),
        ) {
            PlaybackControls(
                uiState = PreviewMockPlayerUiState,
                onBackClick = {},
                onTogglePlayPause = {},
                onSeekTo = {},
                onSeekBy = {},
                onPlayNext = {},
                onPlayPrevious = {},
                onToggleLock = {},
                onShowSheet = {},
                isPortrait = false,
            )
        }
    }
}
