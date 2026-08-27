# Lumio — Requirements

> This document answers: *What are we building, for whom, and how do we know it's done?*
> Architecture and implementation live in sibling docs.

---

## 1. Vision

Lumio is a fast, private, powerful, extensible Android media player.

It should feel like:

- **VLC** in capability
- **MX Player** in usability
- **Modern Android** in design
- **A developer tool** in extensibility

We are not cloning VLC or MX Player. We're asking:
*"If we were building a serious Android media player today, without legacy constraints, what would we build?"*

## 2. Core principles

1. **Play everything possible.** Users never need to think about codecs, containers, MIME types, or hardware acceleration.
2. **Don't waste resources.** Be conscious of RAM, CPU, GPU, battery, startup time, background work, storage scanning.
3. **Local-first.** No account. No mandatory cloud. No telemetry by default. No uploads.
4. **Everything important is replaceable.** Playback engine, decoder, scanner, subtitle engine, metadata provider, UI, storage — none tightly coupled.
5. **Features earn their existence.** Every feature must make playback better, discovery easier, or control better.

## 3. Target users

**Primary — power users:** large libraries, TV shows, anime, unusual codecs, multi-audio, subtitles, network media.
**Secondary — normal users:** open a video, watch it, close it.
**Tertiary — developers:** open source, plugins, reproducible builds, diagnostics.

## 4. Competitive positioning

| Capability | MX Player | VLC | Lumio target |
|---|---|---|---|
| Local playback | Excellent | Excellent | Excellent |
| Codec coverage | Excellent | Exceptional | Exceptional |
| Subtitle support (esp. ASS/SSA) | Excellent | Excellent | Excellent |
| Network playback | Good | Excellent | Excellent |
| Android UX | Excellent | Functional | Modern + powerful |
| Hardware acceleration | Excellent | Good | Excellent |
| Gesture controls | Excellent | Basic | Excellent |
| Library management | Good | Good | Excellent |
| Open source | No | Yes | Yes |
| Privacy | Unknown | Strong | Privacy-first |
| Extensibility | Limited | Excellent | Excellent |
| Architecture | Closed | Mature | Modern / modular |

## 5. Functional requirements

### 5.1 Playback (P0)

Containers: MP4, MKV, WebM, MOV, AVI, MPEG-TS, MPEG-PS, 3GP, FLV (where decoder permits), OGG, M4V, common audio containers.

Controls: play, pause, seek, FF/RW, next/prev, playback speed (0.25×–3.0× + custom), repeat, shuffle, playlist, resume position.

### 5.2 Library (P0)

Home sections: Continue Watching, Videos, Movies, TV Shows, Folders, Favorites, Playlists.

Discovery: **MediaStore first**, SAF for user-picked folders. Never full filesystem crawl.
Scanning is incremental, cancellable, low-priority, battery-conscious, resumable.

### 5.3 Resume state (P0)

Persist per-item: playback position, playback speed, selected audio track, subtitle track, subtitle delay, video zoom mode.

### 5.4 Player UI (P0)

- Normal controls: play/pause, seek, prev/next, timeline, track access, settings.
- Gestures: left = brightness, right = volume, horizontal = seek, double tap = playback control, custom mapping possible.
- Advanced: audio track, subtitle, speed, decoder, aspect ratio, rotation, sleep timer, equalizer, playback mode.

### 5.5 Subtitles (P0 basic, P1 advanced)

Formats: SRT, ASS, SSA, VTT, WebVTT, embedded.
Controls: selection, font, size, color, background, outline, position, opacity, delay, encoding, external loading.
**ASS/SSA is a first-class priority** (positioning, styling, colors, outlines, animations preserved where possible).

### 5.6 Audio (P0)

Multi-track, language selection, channel info, audio delay, volume boost, normalization, equalizer, mono, L/R balance.

### 5.7 Hardware, HDR, aspect, rotation (P0)

HW accel modes: Automatic (default), Always HW, HW + fallback, SW.
HDR: HDR10, HDR10+, HLG, Dolby Vision where supported.
Aspect: Fit, Fill, Crop, 16:9, 4:3, Original, Custom.
Rotation: System, Portrait, Landscape, Reverse landscape, Sensor, Lock current.

### 5.8 Session (P0)

PiP preserving playback/position/audio/controls.
Background audio via Media3 MediaSession + PlaybackService.
Notification: prev, play/pause, next, seek, close, metadata.
Lock screen: title, artist, album, artwork, duration, position.

### 5.9 Network playback (P1)

HTTP(S), HLS, DASH, RTSP via Media3. SMB browsing (Host/User/Pass/Domain, credentials in Keystore).
Optional future: FTP, SFTP.
Open URL intent auto-detects direct video / HLS / DASH / RTSP.

### 5.10 Playlists & bookmarks (P0 lists, P1 bookmarks)

Playlists: manual, automatic (Recently Played, Favorites, Unfinished, Most Played), folder playlists.
Ops: add, remove, reorder, shuffle, repeat, export, import.
Bookmarks: optional label, e.g. `00:42:17 — Important scene`.

### 5.11 Sleep timer (P0)

15 / 30 / 45 / 60 min, End of video, Custom.

### 5.12 Media info & diagnostics (P0 info, P1 diagnostics)

VLC-style info screen (container, codec, profile, resolution, FPS, bitrate, HDR, audio channels, subtitle tracks).

Developer diagnostics: decoder, HW/SW status, dropped/skipped frames, video FPS, rendered FPS, buffer, audio config, network stats.

**Copy diagnostics** produces a shareable `lumio-diagnostic.txt` — never contains private media content.

### 5.13 File ops (P0 minimal)

Rename, Delete, Move, Copy, Share, Open with, Properties. **Not a file manager.**

## 6. Non-functional requirements

### 6.1 Privacy (hard constraint)

Default: no telemetry, no account, no history upload, no fingerprinting, no remote scan, no analytics.
Crash reporting: opt-in only, off by default.

### 6.2 Permissions

Prefer MediaStore, SAF, user-selected folders, app-private storage. Avoid broad filesystem permissions.

### 6.3 Performance targets

| Metric | Target |
|---|---|
| Cold start | < 500 ms on reference modern HW |
| Warm start | < 200 ms |
| Local compatible video → first frame | < 300 ms |
| Scroll | 60 FPS min, 120 Hz where HW permits |
| Memory | No unbounded growth; per-device benchmark budgets |

### 6.4 Battery — avoid

Continuous scanning, unnecessary thumbnail generation, polling, excessive DB writes, unnecessary wake locks.

### 6.5 Accessibility

TalkBack, large text, high contrast, minimum touch targets, semantic controls, keyboard navigation, TV-remote navigation (future).

### 6.6 Platforms (P0 phone/tablet/foldable; P2 TV/ChromeOS)

Architecture must not preclude Android TV, ChromeOS, Automotive.

## 7. Priorities

**P0 — must ship in V1.0:** local playback, MediaStore, library, player, gestures, audio tracks, subtitles (basic), speed, resume, playlists, MediaSession, PiP, HW accel, dark mode, basic diagnostics.

**P1 — Phase 2/3:** network playback, SMB, advanced subtitles (ASS/SSA rich), equalizer, bookmarks, thumbnail seeking, advanced diagnostics, FFmpeg extension.

**P2 — later:** VLC backend, plugins, theme marketplace, Android TV, cloud, external metadata providers.

## 8. Non-goals

Lumio must **not** become a social network, streaming service, cloud storage, torrent client, full file manager, video editor, media downloader, recommendation engine, ad platform, or account-based ecosystem.

## 9. V1.0 Definition of Done

Lumio 1.0 ships when **all** of the following are true:

- [ ] Local playback is extremely reliable across the [device matrix](./PLAYBACK.md#device-matrix).
- [ ] Common formats work on all matrix devices.
- [ ] Cold start < 500 ms and TTFF < 300 ms on reference HW.
- [ ] Seeking feels instant on local files.
- [ ] Gestures are predictable and match the [gesture spec](./UI.md#gesture-engine).
- [ ] Subtitle rendering is excellent (SRT/ASS/SSA/VTT + embedded).
- [ ] Audio / video / subtitle track switching is reliable.
- [ ] Playback survives lifecycle changes (rotation, backgrounding, PiP).
- [ ] PiP works.
- [ ] Lock-screen and notification controls work.
- [ ] Library scanning is incremental and cancellable.
- [ ] Memory does not grow during long sessions.
- [ ] No mandatory account, no telemetry.
- [ ] All third-party licenses documented in `THIRD_PARTY_NOTICES.md`.
- [ ] Architecture is understandable to an external contributor within one afternoon.
- [ ] CI runs unit tests, integration tests, and static checks on every PR.
- [ ] `lumio-diagnostic.txt` makes bug reports actionable.

## 10. Killer differentiators

1. Universal playback architecture (Media3 + native + optional VLC)
2. Exceptional gesture control
3. Excellent subtitle handling — especially ASS/SSA
4. Diagnostics that explain *why* playback failed
5. Privacy — no account, no tracking, no nonsense
6. Open, understandable architecture
