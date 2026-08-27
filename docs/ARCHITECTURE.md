# Lumio Architecture Guide

This document outlines the architectural principles, module boundaries, and dependency flow rules governing Lumio.

---

## 🏛 Core Principles

1. **Unidirectional Data Flow (UDF):** State flows down; events flow up. ViewModels expose a single immutable `StateFlow<UiState>` per screen.
2. **Strict Module Isolation (ADR-002):** Modules depend strictly downward: `Feature → Repository → Database / MediaStore / Playback`. No feature may depend on another feature.
3. **Pure Kotlin Domain (ADR-002 & ADR-008):** `:core:model` is 100% pure Kotlin with zero Android framework or Room annotations.
4. **Engine Abstraction (ADR-001 & ADR-004):** ViewModels and UI only communicate with the `PlaybackEngine` interface (`:media:playback-api`). ExoPlayer (`androidx.media3.*`) is strictly contained within `:media:playback-media3`.
5. **Privacy First (ADR-010):** Zero telemetry, zero analytics, local-only database, and automatic SHA-256 redaction on exported diagnostics.

---

## 📦 Module Graph

```text
┌────────────────────────────────────────────────────────┐
│                        :app                            │
│  (Navigation Host, Application Scaffolding, App Theme) │
└──────┬──────────────────────────────────────────┬──────┘
       │                                          │
┌──────▼──────────────────────────┐    ┌──────────▼──────────────────────────┐
│        :feature:library         │    │           :feature:player           │
│ (Home, Rails, Grids, Folders)   │    │  (Gesture HUD, Controls, Overlays)  │
└──────┬──────────────────────────┘    └──────────┬──────────────────────────┘
       │                                          │
       │        ┌─────────────────────────────────┘
       │        │
┌──────▼────────▼─────────────────┐
│        :data:repository         │
│  (MediaRepository, UserDataRepo)│
└──────┬────────┬────────┬────────┘
       │        │        │
┌──────▼──┐ ┌───▼────┐ ┌─▼────────────────┐ ┌────────────────────────┐
│:database│ │:dstore │ │  :media-store    │ │ :media:playback-media3 │
│ (Room)  │ │ (Proto)│ │ (SAF & MediaStore│ │ (AndroidX ExoPlayer)   │
└─────────┘ └────────┘ └──────────────────┘ └───────────┬────────────┘
                                                        │
                                            ┌───────────▼────────────┐
                                            │  :media:playback-api   │
                                            │  (PlaybackEngine)      │
                                            └───────────┬────────────┘
                                                        │
                                            ┌───────────▼────────────┐
                                            │      :core:model       │
                                            │ (Pure Kotlin Entities) │
                                            └────────────────────────┘
```

---

## 🛡 Architectural Decision Records (ADRs)

- **ADR-001:** AndroidX Media3 as primary playback engine.
- **ADR-002:** Enforced dependency direction; no reverse edges.
- **ADR-003:** Optional native decoding extensions (FFmpeg / libass) configured as distribution flavors (`lumioPlay` vs `lumioExtended`).
- **ADR-004:** Split observable streams (`state`, `tracks`, `position`, `duration`, `bufferedPosition`, `errors`) on `PlaybackEngine`.
- **ADR-008:** Separation of logical `MediaItem` from physical `MediaFile`.
- **ADR-010:** Zero telemetry and redacted diagnostics.
- **ADR-011:** Type-safe Compose navigation routes via `kotlinx.serialization`.
- **ADR-012:** Single `MediaSessionService` for all background playback and notifications.
