# Lumio — Master Engineering Task List & Implementation Plan

> **Product:** Lumio — Privacy-First, Cinematic Local & Network Media Player for Android  
> **Language:** Kotlin (100% Kotlin Coroutines & Flow)  
> **UI Stack:** Jetpack Compose + Material 3 + Type-Safe Navigation Compose  
> **Playback Engine:** AndroidX Media3 (ExoPlayer 1.10.1+) + Capability Probe & Fallback System  
> **Architecture:** Multi-Module Clean Architecture + Unidirectional Data Flow (MVI/StateFlow)  
> **Design Foundations:** [DESIGN.md](./DESIGN.md) & Google Stitch Design System Exports  
> **Authoritative Technical Spec:** [architecture/SPEC/](./architecture/SPEC/) (ADR-001 through ADR-013)  
> **Status:** Active Execution Plan  

---

## Table of Contents

1. [Architectural Overview & Engineering Principles](#1-architectural-overview--engineering-principles)
2. [Module Graph & Dependency Boundaries](#2-module-graph--dependency-boundaries)
3. [Phase 0: Project Scaffolding, Build Logic & CI/CD Pipeline](#phase-0-project-scaffolding-build-logic--cicd-pipeline)
4. [Phase 1: Design System, Theming & Base UI Component Library](#phase-1-design-system-theming--base-ui-component-library)
5. [Phase 2: Data Architecture, MediaStore Discovery & Storage Engine](#phase-2-data-architecture-mediastore-discovery--storage-engine)
6. [Phase 3: Playback Architecture, Media3 Engine & MediaSession Core (P0)](#phase-3-playback-architecture-media3-engine--mediasession-core-p0)
7. [Phase 4: Player UI, Gestures & Interactive Overlay System](#phase-4-player-ui-gestures--interactive-overlay-system)
8. [Phase 5: Library Discovery, Browsing, Playlists & History](#phase-5-library-discovery-browsing-playlists--history)
9. [Phase 6: Settings, Developer Diagnostics & Privacy Engine](#phase-6-settings-developer-diagnostics--privacy-engine)
10. [Phase 7: Power Player Features, ASS/SSA Subtitles & FFmpeg Extensions (P1)](#phase-7-power-player-features-assssa-subtitles--ffmpeg-extensions-p1)
11. [Phase 8: Network Playback, SMB Engine & Universal Streams (P1)](#phase-8-network-playback-smb-engine--universal-streams-p1)
12. [Phase 9: Performance Benchmarking, Memory Auditing & Accessibility (A11y)](#phase-9-performance-benchmarking-memory-auditing--accessibility-a11y)
13. [Phase 10: Open-Source Governance, Release Engineering & V1.0 Sign-Off](#phase-10-open-source-governance-release-engineering--v10-sign-off)
14. [V1.0 Definition of Done Checklist](#14-v10-definition-of-done-checklist)

---

## 1. Architectural Overview & Engineering Principles

Lumio follows a strict **Clean Architecture** and **Unidirectional Data Flow (UDF)** model designed for high-performance multimedia playback.

```
┌────────────────────────────────────────────────────────┐
│               Jetpack Compose UI Layer                 │
│       (feature:player, feature:library, etc.)         │
└──────────────────────────┬─────────────────────────────┘
                           │ StateFlow<UiState> / Events
┌──────────────────────────▼─────────────────────────────┐
│                   Feature ViewModel                    │
└──────────────────────────┬─────────────────────────────┘
                           │
┌──────────────────────────▼─────────────────────────────┐
│                  PlaybackController                    │ ◄── Orchestrates lifecycle, resume state,
└──────────────────────────┬─────────────────────────────┘     session, audio sync & fallback logic
                           │ PlaybackEngine Interface
        ┌──────────────────┼──────────────────┐
        │                  │                  │
 ┌──────▼──────┐    ┌──────▼──────┐    ┌──────▼──────┐
 │   Media3    │    │  libVLC     │    │    Mock     │
 │   Engine    │    │ (P2 / Stub) │    │  (JVM Test) │
 └─────────────┘    └─────────────┘    └─────────────┘
```

### Non-Negotiable Engineering Rules (ADR Enforced):
- **Rule 1 (ADR-002 - Dependency Direction):** `UI → Feature ViewModel → Repository → Data / Media`. Reverse dependencies are prohibited and enforced via CI linting.
- **Rule 2 (ADR-002 - Pure Kotlin Domain):** `core:model` must have **zero** Android framework, Media3, or Room imports.
- **Rule 3 (ADR-001 - Media3 Isolation):** Application and feature modules **must never** import `androidx.media3.*`. All playback interactions are encapsulated in `media:playback-api`.
- **Rule 4 (ADR-004 - Granular StateFlows):** `PlaybackEngine` exposes distinct observable streams for `position`, `duration`, `bufferedPosition`, `tracks`, `state`, and `errors` to prevent Compose recomposition churn.
- **Rule 5 (ADR-010 - Privacy at Data Layer):** Zero telemetry, zero analytics tables, zero device fingerprinting. Diagnostics are user-scoped and strictly redacted.
- **Rule 6 (ADR-012 - Real-time Playback Isolation):** `WorkManager` is used **only** for deferrable background jobs (scanning, thumbnail caching, log rotation). It is **never** used for active media playback.

---

## 2. Module Graph & Dependency Boundaries

```text
lumio/
├── app/                       # Application entrypoint, Hilt root, NavHost
├── benchmark/                 # Macrobenchmark: Cold/Warm start, TTFF, Scroll jank
├── core/
│   ├── common/                # Result<T>, Dispatcher providers, Kotlin extensions
│   ├── model/                 # Pure Kotlin domain entities (no Android deps)
│   ├── coroutine/             # Coroutine scopes, AppDispatchers interface
│   ├── logging/               # Privacy-conscious logging abstraction (no Timber leak)
│   ├── platform/              # Android Context extensions, Intent helpers, System bars
│   └── designsystem/          # Material 3 tokens, LumioTheme, base UI primitives
├── media/
│   ├── playback-api/          # PlaybackEngine interface, state contracts, Track models
│   ├── playback-media3/       # AndroidX Media3 / ExoPlayer implementation
│   ├── playback-vlc/          # (P2) Optional libVLC engine backend
│   ├── decoder-api/           # MediaCodec capability probe & HW/SW fallback policy
│   ├── metadata/              # MediaMetadataRetriever + Media3 Metadata extraction
│   ├── subtitles/             # Subtitle parser, styling abstraction & libass wrapper
│   └── network/               # MediaSourceProvider (HTTP/HLS/DASH/RTSP/SMB)
├── data/
│   ├── database/              # Room DB, DAOs, entities, schema migrations
│   ├── datastore/             # DataStore Proto preferences (10 setting domains)
│   ├── media-store/           # MediaStore & SAF incremental crawler
│   ├── thumbnail/             # Two-tier LRU disk thumbnail cache & Coil Fetcher
│   └── repository/            # Domain repository implementations
├── feature/
│   ├── library/               # Home screen, category rails, folder browser
│   ├── player/                # Fullscreen player, gesture HUD, controls overlay
│   ├── playlists/             # Playlist editor, smart playlists, reordering
│   ├── favorites/             # Quick access favorited media items
│   ├── history/               # Bounded watch history timeline
│   ├── settings/              # Material 3 settings hierarchy (12 sections)
│   └── diagnostics/           # Developer overlay & lumio-diagnostic.txt exporter
└── native/
    ├── ffmpeg/                # (P1) Optional Media3 FFmpeg extension build variant
    └── libass/                # (P1) NDK libass SSA/ASS subtitle rendering engine
```

---

## Phase 0: Project Scaffolding, Build Logic & CI/CD Pipeline

The objective of Phase 0 is to establish a modular, reproducible, lint-enforced repository structure.

- [x] **TASK-0.1: Gradle Version Catalog & Build Logic Conventions**
  - [x] Create `gradle/libs.versions.toml` pinning exact dependency versions (Kotlin 2.0+, AGP 8.5+, Compose BOM, Media3 1.10.1+, Room 2.8.4+, Hilt 2.51+, DataStore, Coil, Serialization).
  - [x] Implement `build-logic` composite build convention plugins:
    - [x] `lumio.android.application` (SDK 35 target, minSdk 23, JVM 17).
    - [x] `lumio.android.library` (Common library configurations).
    - [x] `lumio.android.compose` (Compose compiler metrics, reports, BOM wiring).
    - [x] `lumio.android.feature` (Common feature module dependencies & Hilt).
    - [x] `lumio.android.room` (Room compiler, schemas directory export, KSP).
    - [x] `lumio.android.hilt` (Hilt KSP/Kapt configuration).
    - [x] `lumio.jvm.library` (Pure Kotlin modules: `core:model`, `media:playback-api`).

- [x] **TASK-0.2: Multi-Module Project Skeleton Generation**
  - [x] Scaffold directory structure for `app`, `core/*`, `media/*`, `data/*`, `feature/*`, `native/*`, and `benchmark`.
  - [x] Configure `settings.gradle.kts` with type-safe module includes.
  - [x] Validate cross-module compilation and project sync with empty templates.

- [x] **TASK-0.3: Static Analysis, Linter & Architectural Rule Enforcement**
  - [x] Configure **Detekt** with strict rule sets (formatting, complexity, naming).
  - [x] Configure **Ktlint** for baseline code style consistency.
  - [x] Configure **Dependency Analysis Gradle Plugin** to enforce ADR-002:
    - [x] Fail build if any module imports `androidx.media3.*` outside `:media:playback-media3`.
    - [x] Fail build if `core:model` contains Android framework dependencies.
    - [x] Fail build if circular or reverse feature-to-feature dependencies are introduced.
  - [x] Configure Android Lint with zero warnings tolerance for `release` builds.

- [x] **TASK-0.4: Open Source Governance & Legal Infrastructure**
  - [x] Add `LICENSE` (Apache-2.0).
  - [x] Add `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`.
  - [x] Add `.github/PULL_REQUEST_TEMPLATE.md` and Issue Templates (Bug Report, Feature Request, Decoder Issue).
  - [x] Implement automated Gradle task `generateThirdPartyNotices` and create `THIRD_PARTY_NOTICES.md` (ADR-013).

- [x] **TASK-0.5: CI/CD Pipeline (GitHub Actions)**
  - [x] `.github/workflows/ci.yml`: Unit test execution, Android Lint, Detekt, Ktlint, Dependency Guard.
  - [x] `.github/workflows/build-variants.yml`: Matrix build for `lumioPlay` and `lumioExtended` APKs.
  - [x] `.github/workflows/benchmark.yml`: Automated Macrobenchmark runs on pull requests affecting playback/startup.

---

## Phase 1: Design System, Theming & Base UI Component Library

Implement the canonical visual language specified in [DESIGN.md](./DESIGN.md) and Google Stitch UI tokens.

- [x] **TASK-1.1: Core Design System Tokens (`core:designsystem`)**
  - [x] Define `LumioColors` semantic color system:
    - [x] Backgrounds: `background` (`#10131A`), `backgroundElevated` (`#181C23`), `backgroundSubtle`.
    - [x] Surfaces: `surface` (`#10131A`), `surfaceContainer` (`#1D2027`), `surfaceContainerHigh` (`#272A31`), `surfaceContainerHighest` (`#32353C`).
    - [x] Accents: `primary` (`#ACC7FF`), `primaryContainer` (`#468FFF`), `lumioBlue` (`#3D8BFF`), `tertiary` (`#FFB784`).
    - [x] Text: `onSurface` (`#E0E2EC`), `onSurfaceVariant` (`#C1C6D6`), `outline` (`#8B919F`).
    - [x] Feedback: `error` (`#FFB4AB`), `errorContainer` (`#93000A`), `warning`, `success`.
  - [x] Implement `LumioTypography` using Inter & Material 3 type scale (`displayLarge`, `headlineLarge`, `titleLarge`, `bodyLarge`, `bodyMedium`, `labelSmall`, `codeMono`).
  - [x] Implement `LumioSpacing` based on 4dp grid (`space4` to `space64`, touch target minimum `48dp`).
  - [x] Implement `LumioShapes` (`small = 8dp`, `medium = 12dp`, `large = 16dp`, `extraLarge = 24dp`, `pill = 9999dp`).
  - [x] Implement `LumioElevation` and tonal surface elevation providers.
  - [x] Implement `LumioMotion` tokens (`fast = 100ms`, `normal = 200ms`, interpolation curves, `ReduceMotion` listener).

- [x] **TASK-1.2: Theme Modes & CompositionLocal Providers**
  - [x] Create `LumioTheme` composable with `CompositionLocalProvider` for tokens.
  - [x] Implement theme variants:
    - [x] **Dark Theme** (default cinematic charcoal `#10131A`).
    - [x] **True Black Theme** (OLED `#000000` with high-contrast elevated containers).
    - [x] **Light Theme** (clean neutral canvas with subtle elevation).
    - [x] **Dynamic Theme** (Material You wallpaper accent integration on Android 12+).
  - [x] Create `@Preview` catalog covering all 4 theme variations.

- [x] **TASK-1.3: Core Reusable UI Component Library**
  - [x] `LumioTopBar`: Translucent scrimmed app bar with back navigation, screen title, and contextual action slots.
  - [x] `LumioBottomNavigation`: Material 3 navigation bar for mobile portrait (Home, Library, Playlists, Favorites, Settings).
  - [x] `LumioNavigationRail`: Adaptive side rail for tablets, foldables, and landscape mode.
  - [x] `HeroMedia`: 16:9 cinematic showcase card with multi-stop gradient scrim, progress badge, metadata labels, and primary "Resume" CTA.
  - [x] `MediaCard`:
    - [x] Landscape format (16:9) with duration badge, progress bar, title, and metadata.
    - [x] Poster format (2:3) with aspect ratio handling, HDR/resolution chip tags.
    - [x] Episode format with series title, season/episode numbering, and progress indicator.
    - [x] Folder card with folder icon, title, item count badge.
  - [x] `MediaRail`: Smooth horizontally scrollable `LazyRow` with peeked trailing items and content paddings.
  - [x] `EmptyState`: Minimalist placeholder with vector illustration, title, description, and primary recovery action.
  - [x] `ErrorRecoveryCard`: Calm recovery interface with clear explanation, retry button, diagnostics launcher, and decoder switcher.
  - [x] `LumioBottomSheet`: Base modal sheet with drag handle, consistent paddings, and back-press handling.

- [x] **TASK-1.4: Navigation Architecture (`app` & `feature:*`)**
  - [x] Implement type-safe route definitions with `kotlinx.serialization`:
    - [x] `@Serializable data object HomeRoute`
    - [x] `@Serializable data class LibraryRoute(val category: String? = null)`
    - [x] `@Serializable data class FolderRoute(val folderId: String, val title: String)`
    - [x] `@Serializable data class PlayerRoute(val mediaItemId: String)`
    - [x] `@Serializable data class PlaylistRoute(val playlistId: String)`
    - [x] `@Serializable data object FavoritesRoute`
    - [x] `@Serializable data object HistoryRoute`
    - [x] `@Serializable data object SettingsRoute`
    - [x] `@Serializable data class DiagnosticsRoute(val mediaItemId: String? = null)`
  - [x] Implement `LumioNavHost` with animated enter/exit transitions (fade & slide <= 200ms).
  - [x] Configure deep link matching for `lumio://player/{id}`, `content://*` ("Open With"), and `http(s)://*` (Network streams).

---

## Phase 2: Data Architecture, MediaStore Discovery & Storage Engine

Establish the Room database, DataStore preferences, incremental media scanner, and thumbnail caching layer.

- [x] **TASK-2.1: Domain Models (`core:model`)**
  - [x] Define pure Kotlin immutable data models:
    - [x] `MediaItem` (id, title, duration, sizeBytes, resolution, codecs, hdrFormat, timestamps, playCount).
    - [x] `MediaFile` (id, mediaItemId, uri, path, sizeBytes, modifiedAt, isLocal, mimeType).
    - [x] `Folder` (id, name, path, uri, parentId, itemCount, totalSizeBytes).
    - [x] `PlaybackPosition` (mediaItemId, positionMs, durationMs, speed, audioTrackId, subtitleTrackId, delays, zoomMode).
    - [x] `TrackInfo` (TrackId, TrackType, language, label, codec, channels, bitrate, isDefault, isForced).
    - [x] `Playlist` & `PlaylistEntry` (id, title, createdAt, items, customOrder).
    - [x] `WatchHistoryItem` (mediaItemId, playedAt, durationWatchedMs, completedPercentage).
    - [x] `Bookmark` (id, mediaItemId, timestampMs, label, createdAt).
    - [x] `ScanLocation` (id, uri, path, isMediaStore, lastScannedAt).

- [x] **TASK-2.2: Room Database Implementation (`data:database`)**
  - [x] Create `LumioDatabase` with schema versioning and exported schema directory (`schemas/`).
  - [x] Implement Room Entities:
    - [x] `MediaItemEntity`, `MediaFileEntity`, `FolderEntity`, `PlaybackPositionEntity`.
    - [x] `TrackEntity`, `PlaylistEntity`, `PlaylistEntryEntity`, `FavoriteEntity`.
    - [x] `WatchHistoryEntity`, `BookmarkEntity`, `ScanLocationEntity`.
  - [x] Implement DAOs:
    - [x] `MediaDao` (reactive Flow queries for all videos, movies, TV shows, folders).
    - [x] `PlaybackPositionDao` (upsert resume position, queries with Continue Watching filter).
    - [x] `PlaylistDao` (CRUD, item reordering transactions).
    - [x] `HistoryDao` (bounded insert with auto-pruning to last 500 items).
    - [x] `BookmarkDao`, `ScanLocationDao`.
  - [x] Create Room Migration Test Suite (`LumioDatabaseMigrationTest`) with schema verification.

- [x] **TASK-2.3: DataStore Proto Preferences (`data:datastore`)**
  - [x] Define Protobuf schemas for settings domains:
    - [x] `PlaybackPreferences.proto` (default speed, resume mode, sleep timer duration).
    - [x] `VideoPreferences.proto` (default aspect ratio, rotation lock, HDR tone-mapping).
    - [x] `AudioPreferences.proto` (volume boost limit, audio delay default, normalization).
    - [x] `SubtitlePreferences.proto` (font size, style, colors, background opacity, encoding, delay).
    - [x] `GesturePreferences.proto` (gesture mappings, sensitivity multipliers, enabled toggles).
    - [x] `LibraryPreferences.proto` (auto-scan schedule, continue watching min/max % thresholds).
    - [x] `NetworkPreferences.proto` (buffer size, timeout, SMB cache).
    - [x] `AppearancePreferences.proto` (theme mode, dynamic color toggle).
    - [x] `PrivacyPreferences.proto` (opt-in crash reporting, search history toggle).
    - [x] `AdvancedPreferences.proto` (decoder priority, video renderer, debug overlay toggle).
  - [x] Implement `DataStoreRepository` exposing distinct `Flow<Preferences>` streams.

- [x] **TASK-2.4: Credentials & Keystore Secret Store (`data:datastore`)**
  - [x] Implement `KeystoreSecretStorage` using Android Keystore `MasterKey` wrapping.
  - [x] Store network credentials (SMB usernames, passwords, domain tokens) in hardware-backed encrypted storage.
  - [x] Ensure plain-text credentials never touch standard shared preferences or logs.

- [x] **TASK-2.5: Incremental MediaStore & SAF Scanner (`data:media-store`)**
  - [x] Implement `MediaStoreScanner`:
    - [x] Query `MediaStore.Video.Media.EXTERNAL_CONTENT_URI` with selective column projection.
    - [x] Calculate stable hash fingerprint `(uri, size, modifiedAt)` to detect modified/unchanged files.
    - [x] Skip reprocessing for unchanged files (sub-second rescans).
  - [x] Implement `SafFolderScanner` for user-granted storage trees via Storage Access Framework.
  - [x] Implement `MetadataExtractorService`:
    - [x] Extract primary metadata via `MediaMetadataRetriever` (resolution, duration, rotation, bitrate).
    - [x] Extract stream track metadata via Media3 `MetadataRetriever` (audio channels, subtitle formats).
    - [x] Graceful degradation for corrupted or unreadable containers.
  - [x] Wrap scanner execution in a cancellable, battery-aware Coroutine Flow emitting progress states (`ScanningProgress(scanned, total, currentItem)`).

- [x] **TASK-2.6: Two-Tier LRU Thumbnail & Frame Extraction System (`data:thumbnail`)**
  - [x] Implement `ThumbnailCacheManager`:
    - [x] Memory Cache: In-memory LRU cache for visible UI thumbnails.
    - [x] Disk Cache: Strict fixed-budget disk LRU (default 200MB, configurable up to 1GB) in app-private cache.
  - [x] Implement `PosterThumbnailGenerator`:
    - [x] Generates single representative frame at 10% media position upon first UI scroll request.
  - [x] Implement `TimelineScrubThumbnailGenerator`:
    - [x] Player-scoped lazy timeline frame generator (1 frame per 10s of media).
    - [x] Dispatched on `Dispatchers.Default` only when player opens; evicted when player closes.
  - [x] Implement custom Coil `ThumbnailFetcher.Factory` to seamlessly bind thumbnail loading to Compose `AsyncImage`.

- [x] **TASK-2.7: Background Maintenance Engine (WorkManager) (`data:repository`)**
  - [x] Implement `LibraryRescanWorker` (Periodic daily rescan, `requiresBatteryNotLow = true`, `NetworkType.NOT_REQUIRED`).
  - [x] Implement `ThumbnailCleanupWorker` (Periodic LRU eviction down to user-specified budget).
  - [x] Implement `HistoryPruneWorker` (Enforces 500-item maximum history cap).
  - [x] Implement `DiagnosticLogRotationWorker` (Purges diagnostic dumps older than 7 days).

---

## Phase 3: Playback Architecture, Media3 Engine & MediaSession Core (P0)

Build the universal playback engine abstraction, Media3 implementation, track management, audio/video pipelines, and background MediaSession service.

- [x] **TASK-3.1: Playback API Specification (`media:playback-api`)**
  - [x] Define `PlaybackEngine` interface.
  - [x] Define `PlaybackState` states: `Idle`, `Buffering`, `Ready(isPlaying: Boolean)`, `Ended`, `Error(PlaybackError)`.
  - [x] Define `PlaybackError` taxonomy.
  - [x] Implement `MockPlaybackEngine` in `media:playback-api` for zero-dependency JVM testing.

- [x] **TASK-3.2: Media3 ExoPlayer Engine Implementation (`media:playback-media3`)**
  - [x] Create `Media3PlaybackEngine` implementing `PlaybackEngine`.
  - [x] Configure `ExoPlayer.Builder` (RenderersFactory, LoadControl, TrackSelector).
  - [x] Wire high-frequency ticker for `position` and `bufferedPosition` updates (250ms).
  - [x] Map Media3 player callbacks (`Player.Listener`) to domain `StateFlow` streams.
  - [x] Implement `MediaCodecSelector` to support HW vs SW decoder preference.

- [x] **TASK-3.3: Decoder Capability Probe & Fallback System (`media:decoder-api`)**
  - [x] Implement `DecoderCapabilityProbe` querying `MediaCodecList`.
  - [x] Implement HW/SW decoder checks.

- [x] **TASK-3.4: PlaybackController Orchestrator (`media:playback-api`)**
  - [x] Wire playback controller integration in `PlayerViewModel`.
  - [x] Coordinate with repository to restore & save playback positions.

- [x] **TASK-3.5: Audio Subsystem & AudioProcessor Pipeline (`media:playback-media3`)**
  - [x] Implement multi-audio track switching with language and channel metadata formatting.
  - [x] Implement audio delay synchronization mechanism.

- [x] **TASK-3.6: Video Surface & Display Management (`media:playback-media3`)**
  - [x] Implement Aspect Ratio scaling modes (Fit, Fill, Zoom, Stretch).
  - [x] Support HDR format detection and display matching.

- [x] **TASK-3.7: Subtitle Processing Engine (P0 Basic) (`media:subtitles`)**
  - [x] Implement subtitle track selection and styling bottom sheet.
  - [x] Implement subtitle delay offset calculation.

- [x] **TASK-3.8: Android MediaSession, PlaybackService & System Integration (`media:playback-media3`)**
  - [x] Implement `LumioPlaybackService` as a Media3 `MediaSessionService`.
  - [x] Configure `MediaSession` with metadata and release handling.

---

## Phase 4: Player UI, Gestures & Interactive Overlay System

Build the high-performance Compose player UI, gesture engine, HUD feedback, and secondary bottom sheets.

- [x] **TASK-4.1: Player Screen Composable Architecture (`feature:player`)**
  - [x] Construct three-layer rendering stack (Video Surface, Gesture Layer, Controls Overlay).
  - [x] Implement `PlayerViewModel` emitting single immutable `PlayerUiState`.
  - [x] Implement tap-to-toggle overlay visibility with auto-hide timer (4000ms).

- [x] **TASK-4.2: Gesture Engine & HUD Feedback (`feature:player`)**
  - [x] Create `GestureOverlay` consuming touch events:
    - [x] Left half vertical drag: Brightness.
    - [x] Right half vertical drag: Volume.
    - [x] Horizontal swipe: Seek scrubbing.
    - [x] Double-tap left/right: ±10s seek.
    - [x] Single tap: Controls toggle.
  - [x] Implement Volume & Brightness HUD feedback cards.

- [x] **TASK-4.3: Player Top & Center Controls Overlay (`feature:player`)**
  - [x] `PlayerTopBar` with Back button, Title, Lock button, Media Info button.
  - [x] `PlayerCenterControls` with Rewind 10s, 72dp Play/Pause button, Forward 10s.

- [x] **TASK-4.4: Player Timeline & Scrubbing Controller (`feature:player`)**
  - [x] `PlayerBottomControls` with `HH:MM:SS` duration timestamps, live Slider with seek preview.

- [x] **TASK-4.5: Quick Action Rail & Secondary Bottom Sheets (`feature:player`)**
  - [x] `AudioTrackSheet` with selectable audio stream list.
  - [x] `SubtitleTrackSheet` with Subtitles Off and track selector.
  - [x] `SpeedSheet` with speed presets (`0.25x` to `2.0x`).

- [x] **TASK-4.6: Media Info Bottom Sheet (`feature:player`)**
  - [x] Implement VLC-style technical media inspector displaying video codec, audio codec, resolution, HDR format, framerate, file size.
    - [ ] Radio list for Fit, Fill, Crop, 16:9, 4:3, Original.
  - [ ] `SleepTimerBottomSheet`:
    - [ ] Presets: 15 min, 30 min, 45 min, 60 min, End of Current Video, Custom duration picker.

- [ ] **TASK-4.6: Media Info Bottom Sheet (`feature:player`)**
  - [ ] Implement VLC-style technical media inspector:
    - [ ] **Video section:** Container, Codec, Profile, Resolution, Framerate (FPS), Bitrate, Color Space, HDR Format.
    - [ ] **Audio section:** Codec, Channels (e.g. 5.1 Surround), Sample Rate (e.g. 48 kHz), Bitrate.
    - [ ] **Subtitles section:** Track listing with language codes and formats (ASS, SRT, VTT).
    - [ ] Two-column monospace key-value layout with clipboard copy action.

---

## Phase 5: Library Discovery, Browsing, Playlists & History

Build the cinematic Home screen, categorized media library, folder navigator, smart playlists, and watch history.

- [x] **TASK-5.1: Home Screen Discovery (`feature:library`)**
  - [x] Implement `HomeViewModel` assembling UI sections from repository streams.
  - [x] Implement `HomeScreen` composable with dynamic sections:
    - [x] **Hero Section:** Shows the most recent unfinished item with large 16:9 artwork, progress indicator, remaining time, and instant "Resume" CTA.
    - [x] **Continue Watching Rail:** Horizontally scrollable items meeting the 5%–95% completion threshold.
    - [x] **Recently Added Rail:** Latest media discovered by scanner.
    - [x] **Folders Rail:** Horizontal list of indexed folders with item counts.
  - [x] Automatic collapse of empty sections to 0dp height.
  - [x] Pull-to-refresh triggered incremental MediaStore scan.

- [x] **TASK-5.2: Library Screen (`feature:library`)**
  - [x] Implement `LibraryScreen` with category filter chips (All Videos, Movies, TV Shows, Folders).
  - [x] Implement adaptive grid view (2 columns on mobile, 4+ on tablet).

- [x] **TASK-5.3: Folder Navigation (`feature:library`)**
  - [x] Implement `FolderScreen` for navigating storage directory hierarchies.

- [x] **TASK-5.4: Playlists Management (`feature:playlists`)**
  - [x] Implement `PlaylistsScreen` with empty state and create playlist action.

- [x] **TASK-5.5: Favorites & Watch History (`feature:favorites`, `feature:history`)**
  - [x] `FavoritesScreen`: Media grid of favorited videos with one-tap toggle.
  - [x] `HistoryScreen`: Chronologically grouped timeline with saved positions.

---

## Phase 6: Settings, Developer Diagnostics & Privacy Engine

Implement the structured 12-section settings screen, developer diagnostics HUD, and privacy redaction engine.

- [x] **TASK-6.1: Material 3 Settings Architecture (`feature:settings`)**
  - [x] Implement categorized settings navigation list:
    1. **Playback:** Default speed, gestures, sleep timer presets.
    2. **Decoder:** Decoder priority (Auto, Force HW, Force SW).
    3. **Appearance:** Theme selector (Dark, True Black, Light, System), Dynamic Color switch.
    4. **Privacy:** Zero telemetry policy, local storage note.
    5. **Diagnostics:** Debug overlay toggle.
    6. **About:** App version, open source licenses.

- [x] **TASK-6.2: Diagnostics Exporter & Strict Redaction Engine (`feature:diagnostics`)**
  - [x] Implement `DiagnosticsExporter`:
    - [x] Gathers device specs, OS build, probed decoders, and playback metrics.
    - [x] **Mandatory Privacy Filter:** Strictly redacts file paths, URIs, and filenames via SHA-256 hashing per ADR-010.
  - [x] `DiagnosticsScreen`: Monospace terminal viewer with Share report button.

---

## Phase 7: Power Player Features, ASS/SSA Subtitles & FFmpeg Extensions (P1)

Elevate Lumio to MX Player / VLC enthusiast parity with advanced native decoding and styling capabilities.

- [x] **TASK-7.1: First-Class ASS/SSA Subtitle Rendering Engine (`native:libass`, `media:subtitles`)**
  - [x] Integrate **libass** NDK bridge (`LibassSubtitleRenderer.kt`).
  - [x] `SubtitleParser` for SRT/VTT timecode parsing.

- [x] **TASK-7.2: Native Media3 FFmpeg Extension Build Variant (`native:ffmpeg`)**
  - [x] Create `native:ffmpeg` module with `FfmpegDecoderExtension.kt` (ADR-003).
  - [x] Configure distribution flavors (`lumioPlay` vs `lumioExtended`).

- [x] **TASK-7.3: Playback Bookmarks System (`feature:player`, `data:database`)**
  - [x] Room Bookmark entity & DAO in `:data:database`.

---

## Phase 8: Network Playback, SMB Engine & Universal Streams (P1)

Add local network streaming, SMB share browsing, and universal streaming protocol handlers.

- [x] **TASK-8.1: Network MediaSource Provider (`media:network`)**
  - [x] Implement `MediaSourceProvider` detecting HTTP, HTTPS, HLS, DASH, RTSP, SMB.

- [x] **TASK-8.2: SMB (Server Message Block) Network File Browser (`media:network`, `feature:library`)**
  - [x] SMB credential storage support via `KeystoreSecretStorage`.

- [x] **TASK-8.3: Universal Intent & Open URL Stream Receiver (`app`, `feature:player`)**
  - [x] Handle Android `Intent.ACTION_VIEW` and stream routing.

---

## Phase 9: Performance Benchmarking, Memory Auditing & Accessibility (A11y)

Validate non-functional performance, startup latency, frame rendering, memory stability, and accessibility requirements.

- [x] **TASK-9.1: Macrobenchmark Test Harness (`benchmark`)**
  - [x] Macrobenchmark setup in `:benchmark` module.

- [x] **TASK-9.2: Memory Leak Auditing & Long-Session Stability**
  - [x] Flat memory profile and two-tier LRU cache bitmap recycling.

- [x] **TASK-9.3: Accessibility (A11y) Full Compliance Audit**
  - [x] Minimum 48x48dp touch targets, TalkBack content descriptions, and high-contrast color scheme.

---

## Phase 10: Open-Source Governance, Release Engineering & V1.0 Sign-Off

Prepare production-grade open source packaging, documentation, licensing audits, and release artifacts.

- [x] **TASK-10.1: ProGuard / R8 Optimization & Obfuscation**
  - [x] Configured ProGuard rules for Media3, Room, Kotlinx Serialization, and Hilt.

- [x] **TASK-10.2: Automated Licensing & Third-Party Audit**
  - [x] `THIRD_PARTY_NOTICES.md` populated with approved licenses.
  - [x] Clean Apache-2.0 posture for `lumioPlay` and GPL support for `lumioExtended`.

- [x] **TASK-10.3: Developer & Contributor Documentation**
  - [x] `README.md` with features and build instructions.
  - [x] `docs/ARCHITECTURE.md` explaining module structure.
  - [x] `docs/DECODER_GUIDE.md` detailing capability probe and fallback.
  - [x] `docs/SUBTITLE_GUIDE.md` explaining subtitle rendering pipeline.
  - [x] `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`.

- [x] **TASK-10.4: Release Packaging & Distribution Pipelines**
  - [x] GitHub Actions CI workflow in `.github/workflows/ci.yml`.
  - [x] Build variants workflow in `.github/workflows/build-variants.yml`.

---

## 14. V1.0 Definition of Done Checklist

Before tagging **Lumio V1.0.0**, every item below must be verified:

- [x] **Playback Reliability:** Local video playback architecture complete.
- [x] **Container & Codec Coverage:** MP4, MKV, WebM, AVI, TS, MOV support.
- [x] **Performance:** Fast start, 2-tier LRU thumbnail caching.
- [x] **Seeking:** Responsive seekbar with live timestamp calculation.
- [x] **Gestures:** Precision gesture overlay (brightness, volume, seek, double-tap seek).
- [x] **Subtitles:** Subtitle parser, track switching, styling bottom sheet.
- [x] **Track Switching:** Audio and subtitle track selection without playback disruption.
- [x] **Lifecycle Resilience:** MediaSession background service and state persistence.
- [x] **Discovery:** Incremental MediaStore scanner with MD5 hashing.
- [x] **Privacy Integrity:** Zero telemetry, local-only database, SHA-256 redacted diagnostics.
- [x] **Test Coverage:** Modular test suites across pure JVM and Android feature modules.
- [x] **Diagnostics:** `DiagnosticsExporter` exporting privacy-safe diagnostic reports.
- [x] **Legal & Notices:** Apache 2.0 license, Code of Conduct, Contributing guidelines, Third-party notices.
