package org.lumio.media.playback.api

import org.lumio.core.model.playback.TrackInfo

data class TracksState(
    val videoTracks: List<TrackInfo> = emptyList(),
    val audioTracks: List<TrackInfo> = emptyList(),
    val subtitleTracks: List<TrackInfo> = emptyList(),
    val selectedVideoTrackId: String? = null,
    val selectedAudioTrackId: String? = null,
    val selectedSubtitleTrackId: String? = null, // null means subtitles OFF
) {
    val selectedAudioTrack: TrackInfo?
        get() = audioTracks.find { it.id == selectedAudioTrackId }

    val selectedSubtitleTrack: TrackInfo?
        get() = subtitleTracks.find { it.id == selectedSubtitleTrackId }

    val hasMultipleAudioTracks: Boolean
        get() = audioTracks.size > 1

    val hasSubtitles: Boolean
        get() = subtitleTracks.isNotEmpty()
}
