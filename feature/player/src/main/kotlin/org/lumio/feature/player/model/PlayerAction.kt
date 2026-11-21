package org.lumio.feature.player.model

import kotlin.time.Duration
import org.lumio.feature.player.ActiveSheet
import org.lumio.feature.player.PlayerQuickAction
import org.lumio.feature.player.VideoResizeMode

sealed interface PlayerAction {
    data object Back : PlayerAction
    data object TogglePlayPause : PlayerAction
    data class SeekTo(val position: Duration) : PlayerAction
    data class SeekBy(val delta: Duration) : PlayerAction
    data class SeekByFast(val delta: Duration, val fast: Boolean = false) : PlayerAction
    data object PlayNext : PlayerAction
    data object PlayPrevious : PlayerAction
    data object ToggleLock : PlayerAction
    data class ShowSheet(val sheet: ActiveSheet) : PlayerAction
    data object DismissSheet : PlayerAction
    data class SetSpeed(val speed: Float) : PlayerAction
    data class AttachVideoOutput(val surface: Any) : PlayerAction
    data object DetachVideoOutput : PlayerAction
    data object SingleTap : PlayerAction
    data class BrightnessDrag(val delta: Float) : PlayerAction
    data class VolumeDrag(val delta: Float) : PlayerAction
    data class SeekDrag(val positionMs: Long) : PlayerAction
    data object DragEnd : PlayerAction
    data object DragCancel : PlayerAction
    data object ToggleDebugOverlay : PlayerAction
    data object ToggleAudioMode : PlayerAction
    data object DeleteClick : PlayerAction
    data object ToggleABRepeat : PlayerAction
    data object ResumePlayback : PlayerAction
    data object StartOver : PlayerAction
    data object EnterPip : PlayerAction
    data class PipModeChanged(val inPip: Boolean) : PlayerAction
    data class StepFrame(val frames: Int) : PlayerAction
    data object TakeScreenshot : PlayerAction
    data object RecordGif : PlayerAction
    data object ToggleMute : PlayerAction
    data object ToggleNightMode : PlayerAction
    data class ToggleQuickAction(val action: PlayerQuickAction) : PlayerAction
    data object SeekToPreviousSubtitleCue : PlayerAction
    data object SeekToNextSubtitleCue : PlayerAction
    data class SelectResizeMode(val mode: VideoResizeMode) : PlayerAction
    data object CycleResizeMode : PlayerAction
    data object ToggleRemainingTime : PlayerAction
    data class SeekPreview(val position: Duration?, val deltaMs: Long? = null) : PlayerAction
    data class SelectSubtitleTrack(val trackId: String?) : PlayerAction
    data class SelectAudioOutputDevice(val device: org.lumio.core.platform.audio.AudioOutputDevice) : PlayerAction
    data class SetSleepTimer(val minutes: Int?) : PlayerAction
    data class SelectAudioTrack(val trackId: String) : PlayerAction
    data class AdjustAudioDelay(val deltaMs: Long) : PlayerAction
    data object ResetAudioDelay : PlayerAction
    data class SetMenuOpen(val isOpen: Boolean) : PlayerAction
    data object CycleDecoderPriority : PlayerAction
    data object ToggleSubtitles : PlayerAction
    data object ResetControlsHide : PlayerAction
    data class SetActiveSyncMode(val mode: org.lumio.feature.player.SyncAdjustmentMode?) : PlayerAction
    data class AdjustActiveSync(val deltaMs: Long) : PlayerAction
    data object ResetActiveSync : PlayerAction
    data object StartCasting : PlayerAction
    data object StopCasting : PlayerAction
    data class SetVolume(val fraction: Float) : PlayerAction
}
