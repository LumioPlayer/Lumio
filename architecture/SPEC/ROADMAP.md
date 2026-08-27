# Lumio — Roadmap

> Phases, priorities, Definition of Done. Ship narrow, ship well.

## Phase 0 — Foundation

- Project scaffold + Gradle module skeleton
- CI (build · unit · lint · dependency checks)
- `gradle/libs.versions.toml` version catalog
- Licensing scaffolding + `THIRD_PARTY_NOTICES.md` generation
- Media3 integration + `PlaybackEngine` interface
- Compose + Material 3 shell
- Room + DataStore wiring
- Dependency-rule lint

**Exit:** empty app builds, runs, and a `Media3PlaybackEngine` plays a bundled MP4 through the abstraction.

## Phase 1 — MVP

Everything a normal person needs to open a video:

- Local video playback
- MediaStore-based discovery
- Folder view
- Player screen (controls + gestures)
- Seek + playback speed
- Subtitle basics (SRT, VTT, embedded)
- Audio track switching
- Resume position
- Orientation handling
- Picture-in-Picture
- MediaSession + lock screen + notification
- Dark / light themes (+ true black)
- Basic diagnostics overlay

**Goal:** A genuinely excellent local video player.

## Phase 2 — Power Player

Everything MX Player users miss:

- Advanced subtitle support (ASS / SSA rendering)
- Bookmarks (with optional labels)
- Audio delay + subtitle delay controls
- Equalizer
- Playback diagnostics + `lumio-diagnostic.txt`
- Playback statistics
- Playlists (manual + automatic)
- Thumbnail scrub preview
- HDR info surface
- Advanced decoder settings
- Optional FFmpeg extension build variant

**Goal:** Better than MX Player for power users.

## Phase 3 — VLC Territory

Network media:

- SMB
- HTTP / HTTPS
- RTSP
- HLS
- DASH
- Network authentication + Keystore-backed credentials
- Network browsing UI
- Additional decoder extensions
- Optional VLC engine (stub in P2, real in P3 if warranted)

**Goal:** VLC-like media flexibility.

## Phase 4 — Open Source Platform

- Plugin API (decoders, subtitle providers, metadata providers, network providers, UI extensions)
- Developer docs + reference plugins
- Contribution system
- External decoder modules
- Community themes / extension API

**Goal:** Something other developers can build on.

## Phase 5 — Platform Expansion

Only after the core Android experience is excellent:

- Android TV (Leanback + focus-first navigation)
- ChromeOS
- Automotive (Media3 → Android Auto media browser)
- Tablet-optimized layouts
- Foldables

## Priorities

**P0** (must ship in V1.0)
Local playback · MediaStore · library · player · gestures · audio tracks · subtitles (basic) · playback speed · resume · playlists · MediaSession · PiP · hardware acceleration · dark mode · basic diagnostics.

**P1** (Phase 2 / 3)
Network playback · SMB · advanced subtitles · equalizer · bookmarks · thumbnail seeking · advanced diagnostics · FFmpeg extension.

**P2** (later)
VLC backend · plugins · theme marketplace · Android TV · cloud integrations · external metadata providers.

## V1.0 Definition of Done

Duplicated here so it's next to the roadmap. Authoritative copy lives in [REQUIREMENTS.md §9](./REQUIREMENTS.md#9-v10-definition-of-done).

- [ ] Local playback is extremely reliable across the device matrix.
- [ ] Common formats work on all matrix devices.
- [ ] Cold start < 500 ms and TTFF < 300 ms on reference hardware.
- [ ] Seeking feels instant on local files.
- [ ] Gestures are predictable and match the gesture spec.
- [ ] Subtitle rendering is excellent.
- [ ] Audio / video / subtitle track switching is reliable.
- [ ] Playback survives lifecycle changes.
- [ ] PiP works.
- [ ] Lock-screen and notification controls work.
- [ ] Library scanning is incremental and cancellable.
- [ ] Memory does not grow during long sessions.
- [ ] No mandatory account, no telemetry.
- [ ] All third-party licenses documented.
- [ ] Architecture is understandable to an external contributor within an afternoon.
- [ ] CI runs tests + static checks on every PR.
- [ ] `lumio-diagnostic.txt` makes bug reports useful.

## North star

> VLC's freedom, MX Player's usability, and Android's modern engineering — without the bloat.

> Don't compete by adding more buttons. Compete by making every operation faster, smarter, and more reliable.
