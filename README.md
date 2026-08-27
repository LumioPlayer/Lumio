# Lumio

<div align="center">
  <h3>Cinematic Discovery × Powerful Playback × Technical Transparency</h3>
  <p>A modern, privacy-first, extensible Android media player built for power users.</p>
</div>

---

## 📽 Overview

**Lumio** is a native Android media player designed without legacy constraints. It combines the visual elegance of modern streaming interfaces with the format versatility of VLC and the gesture-driven control of MX Player.

- **100% Local & Private:** No accounts, no cloud sync, no tracking, and zero telemetry.
- **Engineered with Media3:** AndroidX Media3 (ExoPlayer) core engine with intelligent hardware/software decoder fallback.
- **Modern Android Stack:** 100% Kotlin, Jetpack Compose, Material 3, Coroutines, StateFlow, Room, and Hilt.
- **First-Class Subtitles:** Support for SRT, VTT, WebVTT, and full styling parity for ASS/SSA anime subtitles.
- **Transparent Diagnostics:** Built-in playback diagnostics with private data redaction.

---

## 📐 Architecture & Module Structure

Lumio strictly enforces Clean Architecture and unidirectional data flow.

```text
┌────────────────────────────────────────────────────────┐
│               Jetpack Compose UI Layer                 │
│         (feature:player, feature:library, etc.)        │
└──────────────────────────┬─────────────────────────────┘
                           │ StateFlow<UiState> / Events
┌──────────────────────────▼─────────────────────────────┐
│                   Feature ViewModel                    │
└──────────────────────────┬─────────────────────────────┘
                           │
┌──────────────────────────▼─────────────────────────────┐
│                  PlaybackController                    │
└──────────────────────────┬─────────────────────────────┘
                           │ PlaybackEngine Interface
        ┌──────────────────┼──────────────────┐
        │                  │                  │
 ┌──────▼──────┐    ┌──────▼──────┐    ┌──────▼──────┐
 │   Media3    │    │  libVLC     │    │    Mock     │
 │   Engine    │    │ (P2 / Stub) │    │  (JVM Test) │
 └─────────────┘    └─────────────┘    └─────────────┘
```

### Module Boundaries
- `:app`: Application entry point and navigation host.
- `:core:*`: Model, common utilities, dispatchers, platform glue, and `core:designsystem`.
- `:media:*`: `playback-api`, `playback-media3`, `decoder-api`, `metadata`, `subtitles`, `network`.
- `:data:*`: `database` (Room), `datastore`, `media-store`, `thumbnail`, `repository`.
- `:feature:*`: `library`, `player`, `playlists`, `favorites`, `history`, `settings`, `diagnostics`.
- `:native:*`: Optional NDK extensions (`native:ffmpeg`, `native:libass`).
- `:benchmark`: Macrobenchmark suite for startup and scroll frame metrics.

---

## 🛠 Building & Contributing

### Requirements
- JDK 17+
- Android SDK 35 (minSdk 23)

```bash
# Build the project
./gradlew assemblePlayDebug

# Run unit tests
./gradlew test

# Run code style & static analysis
./gradlew detekt lintPlayDebug
```

For guidelines on coding standards, pull requests, and architecture decision records (ADRs), see [CONTRIBUTING.md](./CONTRIBUTING.md) and [architecture/SPEC/](./architecture/SPEC/).

---

## 📄 License

Lumio is distributed under the **Apache License 2.0**. See [LICENSE](./LICENSE) and [THIRD_PARTY_NOTICES.md](./THIRD_PARTY_NOTICES.md) for details.
