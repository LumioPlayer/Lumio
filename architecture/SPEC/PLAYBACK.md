# Lumio — Playback

> Decoders, engines, tracks, subtitles, HDR, network, diagnostics.

## 1. Engine strategy

Primary engine: **AndroidX Media3 / ExoPlayer**, target **1.10.1** at project init, bumped on a schedule.

Only pull the modules you use:

- `media3-exoplayer`
- `media3-ui` (minimal — most UI is our own Compose)
- `media3-session`
- `media3-common`
- `media3-datasource`
- `media3-extractor`
- `media3-exoplayer-hls`
- `media3-exoplayer-dash`
- `media3-exoplayer-rtsp`
- `media3-exoplayer-ffmpeg` (optional module, P1)

Optional secondary engine: **libVLC** (P2), same `PlaybackEngine` interface.

## 2. Decoder fallback

```
                        Media
                          │
                    Capability probe
                          │
                ┌─────────┴─────────┐
                │                   │
           Hardware              Software
           decoder               decoder
                │                   │
                └─────────┬─────────┘
                          │
                       Playback
```

Fallback priority:

1. Hardware decoder
2. Media3 software decoder
3. Optional native decoder (FFmpeg extension, if bundled)
4. Alternative playback backend (VLC engine, if enabled — P2)
5. **Meaningful error message** telling the user *exactly* why

The fallback is driven by `PlaybackController` observing `PlaybackError` from the engine, not by the engine itself. Keeps engines dumb, controller smart.

## 3. Capability model

```kotlin
data class MediaCapability(
    val container: Container,
    val videoCodec: VideoCodec?,
    val audioCodec: AudioCodec?,
    val hardware: Boolean,
    val software: Boolean,
    val hdr: Boolean,
    val maxResolution: Resolution?,
)
```

Populated by a **capability probe** on first play. Cached per (device model, codec). On failure the user sees:

```
Unable to decode this video

H.265 10-bit
3840 × 2160
Hardware decoder unavailable

[ Try software decoding ]   [ Diagnostics ]
```

## 4. FFmpeg policy

FFmpeg is **optional**, not blindly bundled.

- Ships as a separate `native/ffmpeg` Gradle module and a separate build variant.
- Provides SW decoding for Vorbis, Opus, FLAC, ALAC, MP3, AAC, AC-3, E-AC-3, DTS, TrueHD (audio) and video codecs where the extension supports them.
- **Licensing must be audited per build.** FFmpeg mixes LGPL and (optionally) GPL components. Track which flags are compiled in.
- The Play Store build may or may not include FFmpeg — decision recorded in an ADR.

🔧 **DEVIATION from PRD §9:** PRD leaves FFmpeg loosely optional. This spec makes it a hard **separate build variant** so the base APK stays small, license-clean, and Play-Store-safe.

## 5. Tracks

```kotlin
data class TracksState(
    val video: List<TrackInfo>,
    val audio: List<TrackInfo>,
    val subtitle: List<TrackInfo>,
    val selectedVideo: TrackId?,
    val selectedAudio: TrackId?,
    val selectedSubtitle: TrackId?,   // null = off
)

data class TrackInfo(
    val id: TrackId,
    val language: String?,
    val label: String?,
    val codec: String?,
    val channels: Int?,          // audio
    val resolution: Resolution?, // video
    val isForced: Boolean = false,
    val isDefault: Boolean = false,
)
```

## 6. Subtitles

### 6.1 Formats

SRT, ASS, SSA, VTT, WebVTT, plus embedded subtitles surfaced by the container extractor.

### 6.2 Rendering

Subtitle rendering is an **abstracted component** so it can be swapped later without touching the player screen:

```kotlin
interface SubtitleRenderer {
    fun render(cue: SubtitleCue, canvas: SubtitleCanvas)
}
```

Initial impl: Media3's text renderer for SRT/VTT + a dedicated ASS/SSA renderer (libass wrapper is the leading candidate — see [DECISIONS.md](./DECISIONS.md#adr-005)).

### 6.3 ASS / SSA — first class

Preserve, where possible: positioning, styling, colors, outlines, animations. Track parity with Aegisub-produced files is the target quality bar.

### 6.4 Controls

Selection, font, size, color, background, outline, position, opacity, encoding detection, delay (`±100 ms` snap, arbitrary via keyboard), external file loading via SAF.

## 7. Audio

- Multi-track with per-language labels.
- Channel info surfaced in Media Info.
- Audio delay (`±10 ms` steps).
- Volume boost (up to 200 % via Android `LoudnessEnhancer`).
- Loudness normalization (opt-in).
- Equalizer & bass boost via Android `Equalizer` / `BassBoost` behind:

```kotlin
interface AudioProcessor { /* configure(), release() */ }
```

Impls: Android APIs (P0), custom DSP (later, only if actually needed), native DSP (P2 — never before P2).

🔧 **DEVIATION from PRD §23:** PRD lists a full custom DSP path as an option. The lazy sensei rule kicks in: no custom DSP until Android's `Equalizer` is proven inadequate for measurable user complaints.

## 8. Hardware acceleration

User-facing setting:

- **Automatic** (default)
- **Always hardware**
- **Hardware + fallback**
- **Software**

Under the hood: `MediaCodec` capability query + graceful fallback wired through `PlaybackController`.

## 9. HDR

Support where device, display, and decoder permit:

- HDR10
- HDR10+
- HLG
- Dolby Vision (where the device supports it)

Media Info surfaces: HDR format · resolution · frame rate · codec · profile.

## 10. Aspect & rotation

Aspect: Fit · Fill · Crop · 16:9 · 4:3 · Original · Custom (pinch to zoom).
Rotation: System · Portrait · Landscape · Reverse Landscape · Sensor · Lock current.

## 11. Seeking

- Normal seek: seekbar.
- Fine seek: long-press on seekbar → per-frame arrows.
- Frame stepping: only where decoder + container support it. **Never claim frame-accurate seek when it isn't.**
- Thumbnail preview while scrubbing (see [DATA.md](./DATA.md#thumbnails)).

## 12. Playback speed

Presets: `0.25 · 0.5 · 0.75 · 1.0 · 1.25 · 1.5 · 1.75 · 2.0 · 2.5 · 3.0`.
Custom: arbitrary float (e.g. `1.37`).

## 13. Network playback

### 13.1 Protocols

- HTTP / HTTPS
- HLS
- DASH
- RTSP
- SMB (via `jcifs-ng` or `smbj` — decided in ADR)
- (P2) FTP / SFTP

### 13.2 Source abstraction

```kotlin
interface MediaSourceProvider {
    fun canHandle(uri: Uri): Boolean
    suspend fun resolve(uri: Uri): ResolvedMedia
}
```

Each protocol is its own implementation. Never reinvent an HTTP or DASH stack — those live inside Media3.

### 13.3 SMB

- Fields: Host, Username, Password, Domain.
- **Credentials never stored plaintext.** Encrypted at rest via Android Keystore-backed `EncryptedSharedPreferences` (or `MasterKey`-wrapped DataStore).
- Browse shares → mount virtual folder → hand URIs to `PlaybackController`.

### 13.4 Open URL intent

Handles `VIEW` on http(s) / rtsp / content:// / file://. Auto-detects direct video, HLS, DASH, RTSP.

## 14. PiP & background

- PiP preserves playback, position, audio, and control set.
- Background audio via `MediaSessionService`.
- Lock-screen surfaces title, artist, album, artwork, duration, position.

## 15. Diagnostics

### 15.1 Developer overlay

Toggle from Settings → Diagnostics. Shows:

- Decoder name + HW/SW status
- Dropped / skipped frames
- Video FPS · rendered FPS
- Buffer level (ms + %)
- Audio configuration
- Network stats (bandwidth, buffer health)

### 15.2 `lumio-diagnostic.txt`

One button: **Copy playback diagnostics**. Produces:

```
Lumio          : 1.0.0 (release)
Android        : 14 (SDK 34)
Device         : Pixel 8 Pro (Google)
Media3         : 1.10.1
Container      : Matroska
Video codec    : HEVC Main 10
Audio codec    : E-AC-3
Resolution     : 3840 × 2160
Decoder        : c2.qti.hevc.decoder (hardware)
HW status      : ok
Dropped frames : 3 / 24170
Buffer         : 2400 ms
Network        : n/a
```

**Never** includes file paths, filenames, thumbnails, or media content. Enforced by a redaction unit test.

## 16. Test corpus

Kept in `test-media/` (LFS or external CDN, not committed as blobs). Representative of:

- H.264 · H.265 · AV1 · VP9 · MPEG-2
- AAC · AC-3 · E-AC-3 · DTS · FLAC · Opus · Vorbis · TrueHD
- HDR10 · HDR10+ · Dolby Vision
- 4K · 60 FPS · 120 FPS · VFR · interlaced
- Deliberately corrupted files
- Huge (>10 GB) files

## 17. Device matrix

Minimum test devices for release:

- Pixel (current + 2 gens back)
- Samsung (S-series + A-series)
- Xiaomi
- OnePlus
- Motorola
- Android emulator (x86_64, latest API + minSdk API)
- One low-end, one mid, one high-end

Because Android decoding is dominated by vendor MediaCodec quirks, this matrix is **mandatory** for release.

## 18. Performance & benchmarks

Macrobenchmark harness in `benchmark/`:

- Startup benchmark (cold / warm)
- Library scroll benchmark
- Database benchmark
- Thumbnail benchmark
- Media scan benchmark

Playback metrics recorded in dogfooding:

- TTFF (open → first rendered frame)
- Dropped frames
- Decoder init time
- Seek latency
- Buffering events / duration
- CPU usage
