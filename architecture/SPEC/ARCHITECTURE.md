# Lumio — Architecture

> How the code is shaped and why.

## 1. One-picture summary

```
                 ┌───────────────────────┐
                 │  Compose UI (Feature) │
                 └──────────┬────────────┘
                            │  StateFlow / events
                 ┌──────────▼────────────┐
                 │      ViewModel        │
                 └──────────┬────────────┘
                            │
                 ┌──────────▼────────────┐
                 │  PlaybackController   │  ← the app's own model of playback
                 └──────────┬────────────┘
                            │  PlaybackEngine interface
        ┌───────────────────┼───────────────────┐
        │                   │                   │
 ┌──────▼──────┐     ┌──────▼──────┐     ┌──────▼──────┐
 │ Media3      │     │ VLC (later) │     │ Mock (test) │
 │ Engine      │     │ Engine      │     │ Engine      │
 └─────────────┘     └─────────────┘     └─────────────┘
```

**The application layer never imports ExoPlayer.** If you `import androidx.media3.*` outside `:media:playback-media3`, CI fails.

## 2. Module graph

```
lumio/
├── app/                       # Application entrypoint, DI wiring, nav host
├── benchmark/                 # Macrobenchmark: startup, scroll, TTFF
├── core/
│   ├── common/                # Result, Dispatchers, extensions
│   ├── model/                 # Pure Kotlin domain types (no Android imports)
│   ├── coroutine/             # AppDispatchers, scopes
│   ├── logging/               # Logger abstraction (no Timber leak)
│   └── platform/              # Android-only glue (Context wrappers)
├── media/
│   ├── playback-api/          # PlaybackEngine interface + models
│   ├── playback-media3/       # Media3 implementation
│   ├── playback-vlc/          # (P2) libVLC implementation, stub-only in P0
│   ├── decoder-api/           # Capability probe interface
│   ├── metadata/              # Frame + tag extraction
│   ├── subtitles/             # Parser + renderer abstraction
│   └── network/               # MediaSourceProvider (HTTP/HLS/DASH/RTSP/SMB)
├── data/
│   ├── database/              # Room entities, DAOs, migrations
│   ├── datastore/             # DataStore preferences
│   ├── media-store/           # MediaStore + SAF scanner
│   └── repository/            # Bridges data ↔ domain
├── feature/
│   ├── library/               # Home, folders, sections
│   ├── player/                # Player screen, gestures, overlays
│   ├── playlists/
│   ├── favorites/
│   ├── history/
│   ├── settings/
│   └── diagnostics/
└── native/
    ├── ffmpeg/                # (P1) optional Media3 FFmpeg extension packaging
    └── vlc/                   # (P2) optional libVLC packaging
```

## 3. Dependency rule (enforced)

```
        Compose UI  ─────► Feature VM  ─────► Repository ─────► Data / Media
                              │                                     │
                              └──────────► core/model  ◄────────────┘
```

Rules:

- **UI → ViewModel → Repository → Data/Media.** No skipping, no reversing.
- **`core/model` is pure Kotlin.** No Android, no Media3, no Room imports. Ever.
- **Feature modules cannot depend on other feature modules.** They talk through repositories.
- **`media/playback-api` has zero implementation dependencies.** Only Kotlin + coroutines.

Enforced via Gradle module rules and a CI dependency-graph lint (see [DECISIONS.md#adr-002](./DECISIONS.md)).

## 4. Playback abstraction

The whole app hangs off this interface. Everything else is an implementation detail.

```kotlin
interface PlaybackEngine {
    val state: StateFlow<PlaybackState>
    val tracks: StateFlow<TracksState>
    val position: StateFlow<Duration>
    val duration: StateFlow<Duration>
    val bufferedPosition: StateFlow<Duration>
    val errors: SharedFlow<PlaybackError>

    suspend fun load(media: MediaSource)
    fun play()
    fun pause()
    fun seekTo(position: Duration)

    fun setSpeed(speed: Float)
    fun selectAudioTrack(id: TrackId)
    fun selectSubtitleTrack(id: TrackId?)   // null = off
    fun setSubtitleDelay(delay: Duration)
    fun setAudioDelay(delay: Duration)

    fun release()
}
```

Implementations live in dedicated modules. Swap by DI binding.

🔧 **DEVIATION from PRD §7:** PRD sketch returned only `state` as a Flow. Real-world player UIs need position/duration/buffer/tracks/errors as first-class observable streams — pushing them through one big `PlaybackState` breaks recomposition granularity in Compose. This split lets each Composable subscribe only to what it renders. See [DECISIONS.md#adr-004](./DECISIONS.md).

## 5. The `PlaybackController`

The ViewModel talks to `PlaybackController`, not to a `PlaybackEngine` directly. The controller:

- Owns engine lifecycle (create, release, retry on failure).
- Merges engine state with app-level state (resume position, saved subtitle delay, sleep timer).
- Coordinates with `MediaSession` for background/PiP.
- Applies decoder-fallback policy (see [PLAYBACK.md](./PLAYBACK.md#decoder-fallback)).
- Is testable with a `MockPlaybackEngine`.

```kotlin
class PlaybackController @Inject constructor(
    private val engineFactory: PlaybackEngineFactory,
    private val resumeStore: ResumeStore,
    private val session: MediaSessionHolder,
    private val diagnostics: DiagnosticsRecorder,
)
```

## 6. Background playback

```
UI  →  PlayerViewModel  →  PlaybackController  →  MediaSession  →  PlaybackService  →  PlaybackEngine
```

- `PlaybackService` is a Media3 `MediaSessionService`. It is the only Android `Service`.
- The service is bound while UI is foreground; runs foreground during background audio playback and PiP.
- Notification actions: prev / play-pause / next / seek / close, plus metadata + artwork.

## 7. State management

- Kotlin Coroutines + Flow / StateFlow / SharedFlow only.
- No Rx, no MVI framework, no Redux clone.
- `PlayerUiState` is a single immutable data class per screen.

```kotlin
data class PlayerUiState(
    val playbackState: PlaybackState,
    val position: Duration,
    val duration: Duration,
    val isPlaying: Boolean,
    val bufferedPosition: Duration,
    val tracks: TracksState,
    val overlay: Overlay = Overlay.None,
)
```

## 8. Error handling

```kotlin
sealed interface PlaybackError {
    data object FileNotFound     : PlaybackError
    data object UnsupportedFormat: PlaybackError
    data object DecoderFailure   : PlaybackError
    data object NetworkFailure   : PlaybackError
    data object PermissionDenied : PlaybackError
    data class  Unknown(val cause: Throwable) : PlaybackError
}
```

The UI layer translates these into human sentences. Never surface raw Exoplayer exceptions to users.

Recovery screen offers: Retry · Software decoder · Try other engine (P2) · View diagnostics.

## 9. Dependency injection

Hilt. One module per Gradle module that provides something.

🔧 **DEVIATION note:** PRD didn't specify DI. Hilt because (a) Google-supported, (b) compile-time, (c) trivial for Compose ViewModels. Alternative considered: Koin — rejected for lack of compile-time safety at this scale.

## 10. Threading

- All I/O on `Dispatchers.IO`.
- All CPU-bound work (metadata, subtitle parsing) on `Dispatchers.Default`.
- Playback engine callbacks are **not** trusted to be main-thread — always re-dispatch.
- WorkManager only for background maintenance (scan, thumbs, cleanup). Never for real-time playback.

## 11. Kotlin engineering rules

Prefer:

- Composition over inheritance
- Interfaces over concrete deps (only where a second impl is actually plausible)
- Immutable state
- Small modules
- Platform APIs over libraries

Don't create `IThing` / `Thing` / `ThingImpl` / `ThingFactory` / `ThingProvider` / `ThingManager` / `ThingCoordinator` unless the problem actually needs them. The lazy sensei says: *"one file, one job, no title inflation."*

## 12. Build stack

Pinned in `gradle/libs.versions.toml`. Never scattered across modules.

- Kotlin (latest stable)
- Android Gradle Plugin (latest stable)
- JDK 17+
- Jetpack Compose + Material 3
- Media3 (initial target 1.10.1, kept current)
- Room (initial target 2.8.4, kept current)
- Navigation Compose (type-safe routes)
- WorkManager
- kotlinx.serialization
- Coil (image loading)
- Hilt (DI)

`minSdk 23`, `targetSdk` and `compileSdk` = latest stable, bumped on a schedule.

## 13. Testing pyramid

- **Unit** (fast, JVM): repositories, scanner, metadata parsing, playback state reducer, gesture logic, playlist logic, subtitle timing, settings.
- **Integration** (Robolectric / instrumented lite): MediaStore → DB, DB → library, library → player, player → session.
- **UI** (Compose test): screens with fake VMs.
- **E2E** (instrumented): playback of the [test corpus](./PLAYBACK.md#test-corpus) on the device matrix.
- **Benchmark** (macrobenchmark): cold start, scroll, TTFF.

Coverage isn't a KPI. Meaningful tests are.

## 14. Repository layout on GitHub

```
.github/
├── workflows/
├── ISSUE_TEMPLATE/
├── PULL_REQUEST_TEMPLATE.md
└── CODEOWNERS
docs/                # High-level product/marketing docs
SPEC/                # ← THIS FOLDER — the technical source of truth
app/  core/  data/  media/  feature/  native/  benchmark/
LICENSE  README.md  CONTRIBUTING.md  CODE_OF_CONDUCT.md  SECURITY.md  THIRD_PARTY_NOTICES.md
```

## 15. Licensing

- Application code: **Apache-2.0**.
- Native multimedia components: audited per-component. FFmpeg ships in an **optional** module because of LGPL/GPL configuration risk. Do **not** blanket-declare the repo Apache-2.0 without auditing bundled binaries.
- `THIRD_PARTY_NOTICES.md` generated by a Gradle task; CI verifies it's up to date.
