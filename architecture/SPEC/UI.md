# Lumio — UI

> Compose structure, gestures, navigation, theming, accessibility.

## 1. Stack

- **Jetpack Compose** for all UI.
- **Material 3** as design system.
- **Navigation Compose** with **type-safe routes** (`kotlinx.serialization`-based).
- No XML layouts. No AppCompat views. No fragments (except where a library forces one — none currently).
- No third-party UI libs unless they earn it. Coil is the only current exception (image loading).

Versions pinned in `gradle/libs.versions.toml`.

## 2. Screen inventory

| Screen | Feature module | Purpose |
|---|---|---|
| Home | `feature:library` | Sections: Continue Watching, Videos, Movies, TV Shows, Folders, Favorites, Playlists |
| Folder | `feature:library` | Contents of a folder / SAF tree |
| Player | `feature:player` | Fullscreen playback + gestures + overlays |
| Playlist detail | `feature:playlists` | View / edit playlist |
| Favorites | `feature:favorites` | Favorited items |
| History | `feature:history` | Bounded watch history |
| Media info | `feature:player` | VLC-style tech info sheet |
| Diagnostics | `feature:diagnostics` | Playback diagnostics + copy button |
| Settings | `feature:settings` | Everything organized in [§10](#10-settings-organization) |

## 3. Home screen

Sections stack vertically as horizontally-scrollable `LazyRow`s.
Default order: Continue Watching · Videos · Movies · TV Shows · Folders · Favorites · Playlists.
Empty sections collapse to zero height.

## 4. Player screen

Three logical layers, drawn top-down:

1. **Video surface** (`AndroidView` wrapping the engine's video output).
2. **Gesture layer** (transparent `Modifier.pointerInput`, see [§5](#5-gesture-engine)).
3. **Controls overlay** (Compose, auto-hides after 3 s of inactivity, tap to toggle).

Overlay contents:

- Top bar: back, title, cast (future), more.
- Center: play/pause + prev/next (only during controls-visible).
- Bottom: seekbar, position/duration, timeline thumbnail preview.
- Right rail (long-press or side sheet): audio · subtitle · speed · decoder · aspect · rotation · sleep timer · equalizer.

## 5. Gesture engine

Gesture logic **must not** be scattered through Composables. It lives in a dedicated `GestureController`.

```kotlin
sealed interface GestureAction {
    data class Seek(val deltaMs: Long)         : GestureAction
    data class Volume(val delta: Float)        : GestureAction
    data class Brightness(val delta: Float)    : GestureAction
    data object TogglePlay                     : GestureAction
    data object DoubleTapLeft                  : GestureAction   // rewind
    data object DoubleTapRight                 : GestureAction   // fast-forward
    data class Zoom(val scale: Float)          : GestureAction
    data class Custom(val id: String)          : GestureAction
}

class GestureController(
    private val emit: (GestureAction) -> Unit,
    private val config: GestureConfig,
)
```

Defaults (all remappable in Settings → Gestures):

- **Left half vertical drag** → brightness.
- **Right half vertical drag** → volume.
- **Horizontal drag** → seek preview + commit on release.
- **Double-tap left** → rewind 10 s.
- **Double-tap right** → fast-forward 10 s.
- **Double-tap center** → play/pause.
- **Long-press** → temporary 2× playback speed while held.
- **Pinch** → zoom (cycles through Fit / Fill / Crop or free zoom in Custom aspect).

Gestures are unit-testable because `GestureController` is a plain Kotlin class fed synthetic events.

## 6. State

- One immutable `UiState` data class per screen (`PlayerUiState`, `LibraryUiState`, …).
- Exposed as `StateFlow<UiState>` from the ViewModel.
- No side-effects in Composables. All events go to the ViewModel via `(Event) -> Unit`.

## 7. Navigation

Type-safe routes with `kotlinx.serialization`:

```kotlin
@Serializable data object Home                            : Route
@Serializable data class  Player(val mediaItemId: String) : Route
@Serializable data class  Folder(val folderId: String)    : Route
@Serializable data class  Playlist(val playlistId: String): Route
@Serializable data object Settings                        : Route
```

Deep links: `lumio://player/<id>`, `content://…` (Open with), `http(s)://` (Open URL).

## 8. Theming

- **System · Light · Dark · Black** (true-black for OLED).
- **Material 3 dynamic colors** where the device supports it and the user hasn't overridden.
- Custom theming (community themes) is P2 — a `LumioTheme` `CompositionLocal` sets the whole app color scheme, so a plugin adding a theme is a one-file change.

## 9. Accessibility

- **TalkBack**: every actionable node has a semantic label.
- **Large text**: no fixed heights on text containers; use `sp` everywhere.
- **High contrast**: verified via Android's accessibility scanner in CI.
- **Minimum touch targets**: 48×48 dp, enforced by a custom lint rule.
- **Keyboard navigation**: focus order defined, `Modifier.focusable()` on all interactive nodes.
- **TV-remote navigation** deferred to Phase 5 but focus order is already correct.

## 10. Settings organization

```
Playback
  Playback speed defaults
  Resume behavior
  Sleep timer defaults

Video
  Aspect ratio default
  Rotation default
  Zoom mode default
  HDR handling

Audio
  Volume boost limit
  Audio delay default
  Equalizer
  Normalization

Subtitles
  Style (font, size, color, background, outline, opacity, position)
  Default encoding
  External subtitle discovery rules

Gestures
  Remap actions
  Sensitivity
  Enable/disable per gesture

Library
  Scan locations
  Auto-scan schedule
  Continue Watching thresholds
  Include/exclude folders

Network
  Buffer duration
  Timeout
  SMB accounts
  Certificate handling

Appearance
  Theme (System/Light/Dark/Black)
  Dynamic colors
  App icon (P2)

Privacy
  Clear watch history
  Clear diagnostics
  Opt-in crash reporting

Advanced
  Decoder priority (Auto/Force HW/Force SW)
  Buffer duration
  Audio renderer
  Video renderer
  Debug overlay
  Dropped-frame logging
  Network logging
  Experimental features

Diagnostics
  Enable playback diagnostics overlay
  Copy diagnostics
  Share diagnostics

About
  Version
  Third-party notices
  Licenses
  GitHub link
```

Risky/experimental settings live under **Advanced** or a hidden **Developer** submenu (unlocked by tapping the version 7 times, because tradition).

## 11. Media info sheet

Modal bottom sheet from Player → more → Media info.

```
VIDEO
  Container      Matroska
  Codec          HEVC (Main 10)
  Resolution     3840 × 2160
  Frame rate     23.976 FPS
  Bitrate        18.2 Mbps
  HDR            HDR10

AUDIO
  Codec          E-AC-3
  Channels       5.1
  Sample rate    48 kHz
  Bitrate        640 kbps

SUBTITLES
  English        ASS
  Japanese       SRT
```

## 12. Error surfaces

Errors from `PlaybackError` are rendered as full-screen recovery cards with 1–3 actions:

- **FileNotFound** → "This file no longer exists." · Remove from library
- **UnsupportedFormat** → "Lumio can't decode this format." · Try SW decoder · View diagnostics
- **DecoderFailure** → "The decoder crashed. We restarted playback." · Retry · Try SW decoder · Diagnostics
- **NetworkFailure** → "Can't reach the source." · Retry · Check connection
- **PermissionDenied** → "Lumio needs access to this folder." · Grant access
- **Unknown** → "Something went wrong." · Retry · View diagnostics · Report

## 13. Motion & feedback

- All overlay animations `<= 200 ms`. Anything longer feels laggy in a media player.
- Haptic feedback (mild) on: double-tap seek, gesture threshold cross, speed-2×-hold.
- Reduce Motion honored: fades replace slides.

## 14. Multi-window / foldable

- Player supports Android multi-window layout.
- Foldables: preserve playback across posture change; on inner-display expand, extend controls without pausing.
