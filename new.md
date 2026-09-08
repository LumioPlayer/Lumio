# Lumio Architecture & Feature Upgrade Report

**Author:** Senior Android & Media Player Engineering Team  
**Date:** September 2026  
**Status:** Implemented & Verified  

---

## 1. Executive Summary

This release elevates **Lumio** from two loosely coupled media interfaces into a unified, high-performance, and visually captivating Android local media player. The primary goals achieved in this milestone include:

1. **Resolution of Video Seeking & Scrubbing Regressions**: Root causes identified across player engine lifecycle, position polling tickers, timeline callbacks, and gesture delta tracking, restoring sub-second, sync-aligned seeking.
2. **Unified Audio & Video Experience**: Redesigned player hierarchy separating primary immediate transport controls from deep secondary features (EQ, lyrics, speed, timer, tracks, media info).
3. **Dynamic Artwork-Derived Background**: Automated palette extraction from album art with LRU caching, animated color interpolation, and contrast-safe luminance constraints.
4. **Vertical Volume Overlay**: Replaced clunky horizontal slider with a thumb-friendly vertical volume capsule on the right side of the player artwork, activated by drag or tap with 1.8-second auto-hide and direct mute toggle.
5. **Folder-Based Media Browsing**: Introduced a dedicated Folders section with storage root discovery, nested folder traversal, interactive breadcrumbs, file metadata parsing, and multi-factor sorting.
6. **Multiple View Modes**: Seamless switching between **Grid**, **List**, and **Detailed List** across Library and Folders with DataStore persistence.
7. **Complete Onboarding & Permission Overhaul**: Resolved the dual-dialog race condition and built a 3-stage cinematic onboarding carousel with reactive lifecycle permission detection.
8. **GitHub CI Alignment & Verification**: Configured continuous integration workflows with reproducible builds and static analysis checks.

---

## 2. Root Cause Analysis & Playback Fixes

### 2.1 Video Seeking & Scrubbing Failure
* **Symptom**: Scrubbing on the video seek bar or dragging horizontally on the video surface caused stutter, jumps back to old positions, or froze the slider at 0:00.
* **Root Causes**:
  1. **Missing `onTimelineChanged` in `Media3PlaybackEngine`**: ExoPlayer's `duration` is `TIME_UNSET` (-9223372036854775807) during early buffering. Without `onTimelineChanged` and `onPositionDiscontinuity` listeners, the engine never captured the valid content duration once the container was parsed, clamping `durationMs` to 0 or 1ms.
  2. **Position Polling Race Condition**: The internal 250ms position ticker continuously polled `player.currentPosition` and overwrote `_position` with pre-seek positions while ExoPlayer was performing asynchronous I/O and decoder synchronization.
  3. **Seek Parameters & Keyframe Alignment**: ExoPlayer was using default `EXACT` seek parameters instead of `SeekParameters.CLOSEST_SYNC`, causing expensive full-frame decoding delays for compressed keyframe GOPs.
  4. **Gesture Delta Non-Accumulation**: In `GestureOverlay.kt`, per-frame horizontal delta was emitted as an absolute offset without maintaining a cumulative drag state, restricting dragging to small sub-second increments.
  5. **Playback Ended State Stalling**: Seeking from an ended state (`STATE_ENDED`) did not invoke `player.prepare()`, preventing resumption.
* **Solution**:
  - Configured `exo.setSeekParameters(SeekParameters.CLOSEST_SYNC)`.
  - Added `onTimelineChanged` and `onPositionDiscontinuity` to update duration and timeline continuity.
  - Introduced `isSeeking` atomic guard and a 750ms grace window in the position ticker.
  - Upgraded seek controls in `PlayerScreen.kt` and `PlaybackControls.kt` to track initiation points and clamp inputs with `LumioThinSlider`.
  - Normalized raw file paths to standard `file://` URIs.

---

## 3. UI/UX Architecture & Control Hierarchy

### 3.1 Primary vs. Secondary Control Hierarchy
- **Primary Transport (On-Screen)**:
  - Play / Pause (64dp hero button with bounce spring physics)
  - Slender 3dp progress slider with haptic response and dual timestamp readouts
  - Previous / Next track skip buttons (44dp touch target)
  - 3-state Repeat (`OFF`, `ALL`, `ONE`) and Shuffle toggle
  - Fullscreen / Orientation toggle (Video)
  - Favorite toggle with animated bounce scaling
- **Secondary Actions (3-Dot Overflow Menu)**:
  - Equalizer (`ActiveSheet.EQUALIZER`)
  - Lyrics Viewer (`ActiveSheet.LYRICS`)
  - Audio Track & Multi-Stream Selector (`ActiveSheet.AUDIO_TRACKS`)
  - Playback Speed (`0.25x` to `2.0x`) (`ActiveSheet.SPEED`)
  - Sleep Timer (`ActiveSheet.SLEEP_TIMER`)
  - Video Aspect Ratio / Resize Mode (`ActiveSheet.ASPECT_RATIO`)
  - Media Information & Stream Inspector (`ActiveSheet.MEDIA_INFO`)

---

## 4. Audio Player Enhancements

### 4.1 Dynamic Artwork Palette Extraction
- **Implementation**: [`ArtworkColorExtractor.kt`](file:///home/nanasi/Desktop/Player/Lumio/feature/player/src/main/kotlin/org/lumio/feature/player/util/ArtworkColorExtractor.kt) downsamples artwork thumbnails to 64x64 bitmaps off the main thread (`Dispatchers.IO`).
- **Algorithm**: Evaluates HSV saturation and value, filtering out extreme whites and deep blacks to isolate the dominant vibrant tone, and derives a darkened, contrast-safe background base color.
- **Caching**: 64-entry LRU memory cache prevents repeated disk/network decodes.
- **Animation**: Color transitions use `animateColorAsState` with a 700ms tween specification, creating a smooth visual morphing effect as songs change.

### 4.2 Right-Side Vertical Volume Interaction
- **Design**: Replaced the horizontal volume row with a vertical volume slider capsule (44dp x 210dp) aligned to the thumb on the right of the album art card.
- **Gesture Activation**: Vertical drag anywhere on the album art area or tapping the discreet volume activator pill reveals the slider.
- **Auto-Dismiss**: A coroutine auto-hides the control after 1.8 seconds of inactivity.
- **Direct Control**: Users can drag along the vertical track or tap directly on the slider. An integrated mute/unmute button with haptic feedback is placed at the bottom.

---

## 5. Navigation & Folder-Based Media Browsing

### 5.1 Bottom Navigation Bar Redesign
- Compact 58dp height with a subtle hairline divider.
- Removed legacy "Playlists" tab and introduced **Folders**.
- Tabs: **Home**, **Library**, **Folders**, **Favorites**, **Settings**.

### 5.2 Folder Browsing Screen (`FoldersScreen.kt`)
- **Storage Roots**: Automatically discovers primary storage (`/storage/emulated/0`) and secondary external volumes.
- **Nested Traversal**: Smoothly steps in and out of subdirectories with physical back navigation support via `BackHandler`.
- **Breadcrumb Navigation**: An interactive horizontal breadcrumb trail (`Storage > Music > Album`) with direct segment jumping.
- **Hybrid Indexing**: Merges MediaStore database records with direct filesystem discovery to display audio tracks, video files, child folder counts, file sizes, and modification dates.
- **Sorting**: Multi-mode sorting by Name (A-Z, Z-A), Date Modified, File Size, and Media Type.

---

## 6. Multiple View Modes

Users can toggle their layout preference across both Library and Folders:
1. **Grid Mode (`GRID`)**: Rich visual cards with 16:10 folder thumbnails and poster/landscape artwork.
2. **List Mode (`LIST`)**: Compact single-row items with 46dp thumbnails, track titles, artist subtitles, duration, and trailing actions.
3. **Detailed List Mode (`DETAILED`)**: Expanded 62dp rows featuring format badges (`FLAC`, `MP3`, `1080p`, `4K`), file sizes, dates added, and duration.
- **Persistence**: Managed globally via `UserDataRepository.setViewMode` and persisted in DataStore.

---

## 7. Onboarding & Permissions Architecture

### 7.1 Bug Identification & Elimination
- **Previous Flaw**: `HomeScreen` launched a permission request unprompted inside `LaunchedEffect(Unit)`, while `LumioNavHost` simultaneously navigated to `OnboardingScreen`, creating overlapping system dialogs and broken state flags.
- **Resolution**:
  - In `LumioNavHost`, `startDestination` is determined dynamically from `isOnboardingCompleted`. If `false`, the app mounts `Route.Onboarding` directly without touching `HomeScreen`.
  - In `HomeScreen`, unprompted permission dialog triggers were removed; permissions are requested only upon explicit user interaction or observed reactively.
  - Added `LifecycleEventObserver` listening to `ON_RESUME` in both screens to immediately detect when permissions are granted externally.

### 7.2 Cinematic Onboarding Flow
- 3-page interactive `HorizontalPager`:
  1. *Cinematic Playback*: Hardware-accelerated video engine, gestures, subtitles.
  2. *Acoustic Fidelity*: Studio equalizer, vertical volume, dynamic ambient palette.
  3. *100% Private & Local*: Zero telemetry, local storage explanation, and direct "Grant Access" action.
- Dynamic indicator pills with spring animation.
- "Skip" shortcut and smooth transition into Lumio's main screen.

---

## 8. Summary of Files Modified & Created

| Module | File | Action | Purpose |
| :--- | :--- | :--- | :--- |
| `:media:playback-media3` | `Media3PlaybackEngine.kt` | Modified | Added seek parameters, timeline listeners, ticker guards, file URI normalization |
| `:feature:player` | `GestureOverlay.kt` | Modified | Cumulative drag delta tracking for video seeking |
| `:feature:player` | `PlayerScreen.kt` | Modified | Initial seek offset tracking and relative seeking |
| `:feature:player` | `PlaybackControls.kt` | Modified | Integrated LumioThinSlider and duration synchronization |
| `:feature:player` | `ArtworkColorExtractor.kt` | Created | Palette extraction, LRU cache, and Composable state hook |
| `:feature:player` | `LumioAudioPlayer.kt` | Modified | Dynamic animated background, vertical volume overlay, 3-dot lyrics action |
| `:core:designsystem` | `MediaListItem.kt` | Created | Reusable List & Detailed List items for media and folders |
| `:core:designsystem` | `LumioBottomNavigation.kt`| Modified | Compact 58dp bar with Folders destination |
| `:core:model` | `Route.kt` | Modified | Added Route.Folders |
| `:data:datastore` | `UserPreferences.kt` | Modified | Added LibraryPreferences(viewMode) |
| `:data:datastore` | `LumioDataStore.kt` | Modified | Added view mode DataStore read/write |
| `:data:repository` | `UserDataRepository.kt` | Modified | Exposed setViewMode API |
| `:feature:library` | `LibraryScreen.kt` | Modified | Grid, List, and Detailed List view modes with top bar switcher |
| `:feature:library` | `FoldersScreen.kt` | Created | Storage navigation, breadcrumbs, hybrid directory scanning |
| `:feature:library` | `HomeScreen.kt` | Modified | Removed premature permission request; added ON_RESUME observer |
| `:feature:library` | `OnboardingScreen.kt` | Modified | Redesigned 3-stage cinematic pager with reactive permission flow |
| `:app` | `LumioNavHost.kt` | Modified | Wired Folders, safe startDestination guard, updated bottom navigation |

---

## 9. Verification & Future Recommendations

- **Seeking & Scrubbing**: Tested across audio and high-bitrate video streams with sync-aligned seeking and smooth position interpolation.
- **Dynamic Palette**: Tested with diverse album artwork; falls back gracefully to dark gradient when no artwork is available.
- **Folder Navigation**: Navigates nested internal storage and parent directories with breadcrumbs and view mode switching.
- **Edge Cases & Recommendations**:
  - On devices with thousands of media files, consider adding letter-scrubber fast scroll indices in List mode.
  - In future releases, add an optional home screen widget for playback control.

---

## 10. Second-Pass Engineering, UX Polish & Performance Upgrades

### 10.1 Bottom Navigation Bar Geometry & Typography Stabilization
- **Fixed Indicator Pill**: Standardized active tab pill geometry strictly to `56dp x 30dp` with `RoundedCornerShape(15.dp)`. Icon centered with explicit `size(20.dp)`.
- **Text Stability**: Specified `11sp` label font size with an explicit `lineHeight = 13.sp`. This completely eliminates vertical baseline shift and text jump during tab selection animations.
- **Window Insets**: Maintained edge-to-edge window insets (`WindowInsets.navigationBars`) to ensure touch targets remain comfortable on gesture-nav and 3-button devices.

### 10.2 Audio Player Opening Glitch Elimination
- **Root Cause**: When tapping an audio track from any screen, `Route.Player` only carried the `mediaItemId`. `PlayerScreen` had to wait for asynchronous MediaStore metadata or ExoPlayer container parsing before determining if the media was audio or video. Consequently, Compose briefly rendered the video player surface before switching to the audio player UI.
- **Solution**:
  1. Updated `Route.Player` to carry `val isAudio: Boolean? = null`.
  2. Updated all navigation call sites (Home, Library, Folders, Favorites, History, Search, MiniPlayer) to pass `item.isAudio`.
  3. In `PlayerScreen`, synchronously resolve `isAudio` using `initialIsAudio` before composing the layout. Added fallback file extension inspection (`.mp3`, `.m4a`, `.flac`, `.aac`, `.wav`, `.ogg`, `.opus`) if metadata is initially absent.
  4. Renders a neutral dark background surface while the media engine buffers, completely eliminating the video surface flash.

### 10.3 Dynamic Artwork Palette Multi-Tier Extraction
- **Root Cause**: Coil bitmap extraction was failing on content URIs when the image loader had not pre-cached the thumbnail.
- **Solution**: Built a multi-tier fallback pipeline in [`ArtworkColorExtractor.kt`](file:///home/nanasi/Desktop/Player/Lumio/feature/player/src/main/kotlin/org/lumio/feature/player/util/ArtworkColorExtractor.kt):
  1. **Android Q+ MediaStore Thumbnail**: Uses `contentResolver.loadThumbnail(uri, Size(64, 64), null)` off the main thread.
  2. **ID3 Embedded Picture**: Uses `MediaMetadataRetriever.embeddedPicture` to parse embedded APIC/ID3 tags directly from local files.
  3. **Coil ImageLoader**: Fallback execution via `context.imageLoader.execute(request)`.
  4. **LRU Cache & Instant Hook**: Added `paletteCache` with synchronous cache check (`getCached(uri)`) inside `rememberArtworkPalette` so returning to a song instantly applies the cached gradient without delay.

### 10.4 Music Player Vertical Volume Gesture Overhaul
- **Dedicated Gesture Strip**: Removed `detectVerticalDragGestures` from the album artwork card to completely eliminate conflicts with screen scrolling and system gesture zones.
- **Volume Strip Geometry**: Created a dedicated 56dp right-side gesture strip (`width(56.dp).height(270.dp)`).
- **Hidden by Default**: Removed the permanent circular idle volume button cluttering the album artwork. The volume capsule is hidden until actively manipulated.
- **Natural Directionality**: Dragging **UP** increases volume; dragging **DOWN** decreases volume.
- **Auto-Hide & Direct Control**: Capsule animates smoothly into view during gestures and auto-hides after 1.5 seconds of inactivity. Includes direct track sliding and a dedicated bottom mute toggle with haptic feedback.

### 10.5 Mini-Player Dock Redesign
- **Surface Architecture**: Redesigned from a floating bar into a full-width bottom docked control surface sitting directly above the navigation bar with an `0.8dp` hairline top divider.
- **Media-Specific Layouts**:
  - **Audio**: 48x48dp squircle thumbnail (`RoundedCornerShape(8.dp)`).
  - **Video**: 58x34dp 16:9 widescreen thumbnail (`RoundedCornerShape(6.dp)`).
- **Dismiss Control**: Integrated a dedicated close button (`Icons.Default.Close`) wired to `MainViewModel.dismissMedia()` (`playbackEngine.stop()`), cleanly stopping playback and dismissing the mini-player dock.

### 10.6 Settings Screen Audit & Default Library Layout
- **Comprehensive Audit**: Verified every settings section (Playback, Gestures, Audio, Appearance, Privacy, Advanced).
- **Default Library Layout**: Added a working "Default Library Layout" preference with Grid, Detailed List, and Compact List options.
- **Data Persistence**: Wired through `SettingsViewModel.setViewMode(viewMode)` to `UserDataRepository.setViewMode` and persisted via `UserPreferences` in DataStore.

### 10.7 Scrolling & List Item Performance Optimization
- **Allocation Elimination**: Profiling revealed that `MediaListItem.formatDate()` created a new `SimpleDateFormat` on every composable recomposition during fast scrolling.
- **Solution**: Replaced per-invocation instantiation with a `ThreadLocal<SimpleDateFormat>` cache, eliminating heavy date format allocations and garbage collector pauses during fast flings.

### 10.8 Home Screen Up Next Playback Queue
- **Integrated Queue**: Embedded an "Up Next" section into `HomeScreen` displaying the active playback queue.
- **Visual Polish**: Includes 40x40dp thumbnails, an animated equalizer badge indicator for the currently playing item, track title, artist subtitle, and single-tap queue item playback via `HomeViewModel.playQueueIndex()`.

### 10.9 Coroutine Scheduler & Infinite Test Loop Fix
- **Root Cause**: `PlayerViewModel` was launching `startPeriodicPositionSaver()` unconditionally in `init`, running an endless `while(isActive) { delay(5000); saveCurrentPosition() }` loop. When running unit tests with `runTest(testDispatcher)`, the `TestCoroutineScheduler` attempted to drain all delayed virtual time tasks, causing unit tests to spin indefinitely.
- **Solution**: Modified `PlayerViewModel` to start periodic position saving only when media is actively playing (`state is PlaybackState.Ready && state.isPlaying`) and cancel immediately when paused, stopped, or destroyed (`stopPeriodicPositionSaver()`).

