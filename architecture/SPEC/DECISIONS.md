# Lumio — Architecture Decision Records

> Every non-obvious choice, with the reasoning. Deviations from the PRD live here so future contributors can see the trail.
>
> Format: **ADR-NNN — Title.** *Status · Date · Context · Decision · Consequences.*

---

## ADR-001 — Media3 as the primary playback engine

- **Status:** Accepted.
- **Context:** Two credible choices: Media3/ExoPlayer or libVLC. Both cover the codec matrix.
- **Decision:** Media3 as primary. libVLC as optional secondary, gated behind the `PlaybackEngine` abstraction.
- **Reasons:**
  - Media3 is the first-party Google-supported path, with best hardware decoder integration on Android.
  - Media3 owns `MediaSession`, PiP integration, and cast integration — trying to build these on top of libVLC re-invents Google infrastructure.
  - libVLC brings LGPL/GPL licensing complexity into the base APK.
- **Consequences:** Codec gaps handled by an optional Media3 FFmpeg extension build variant (ADR-003), with libVLC as an escape hatch (ADR-007).

---

## ADR-002 — Enforced dependency direction, no reverse edges

- **Status:** Accepted.
- **Context:** Modular Android projects rot fast when a "utils" module starts importing feature code.
- **Decision:** Dependencies flow strictly `UI → Feature VM → Repository → Data/Media`. Feature modules cannot depend on other feature modules. `core/model` is pure Kotlin.
- **Enforcement:** Gradle module rules + a CI job that fails on reverse edges (using `com.autonomousapps.dependency-analysis` or similar).
- **Consequences:** Refactors stay cheap. Occasional duplication in feature modules is acceptable — that's the price of decoupling.

---

## ADR-003 — FFmpeg as an optional build variant, not always bundled

- **Status:** Accepted. **Deviation from PRD §9** (which leaves it loosely optional).
- **Context:** FFmpeg mixes LGPL and (optionally) GPL components; naive bundling contaminates license posture and adds ~10–20 MB to the APK.
- **Decision:** FFmpeg lives in its own `native/ffmpeg` module and its own build variant (e.g. `lumioFdroid` includes it; `lumioPlay` may not). License audit is required per variant.
- **Consequences:** Two distributable variants to test in CI. Users get a clear "extended codec support" build vs. the lean Play Store build.

---

## ADR-004 — Split observable state on `PlaybackEngine`

- **Status:** Accepted. **Deviation from PRD §7.**
- **Context:** PRD sketch exposed one `StateFlow<PlaybackState>`. In practice, position ticks 4× per second; grouping it with tracks/duration/buffer forces every Composable subscriber to recompose on every position tick.
- **Decision:** Expose `state`, `position`, `duration`, `bufferedPosition`, `tracks`, `errors` as separate flows.
- **Consequences:** Slightly wider interface. Massively cleaner Compose subscription semantics. Trivially wrappable back into a mega-state if we ever want that.

---

## ADR-005 — libass for ASS/SSA rendering

- **Status:** Proposed.
- **Context:** ASS/SSA is a first-class requirement. Media3's built-in text renderer handles SRT/VTT well but is limited for advanced ASS features (positioning, animations).
- **Decision:** Wrap libass behind our `SubtitleRenderer` interface. Ship it in the same variant as FFmpeg (both are native, both benefit from the same NDK toolchain).
- **Alternatives considered:** Roll our own ASS renderer (too much work, no incremental users). Ignore ASS advanced features (unacceptable given P0/P1 priorities).
- **Consequences:** Adds an NDK dependency and a licensing check (libass is ISC — clean). Rendering fidelity approaches VLC-quality.

---

## ADR-006 — Hilt for DI

- **Status:** Accepted.
- **Context:** PRD didn't specify DI.
- **Decision:** Hilt.
- **Reasons:**
  - Compile-time safe, Google-supported, first-class Compose ViewModel integration.
  - Team familiarity is a non-issue given the level we're pitching at.
- **Alternatives considered:** Koin (rejected: runtime resolution errors at scale); manual DI (rejected: multi-module wiring boilerplate).
- **Consequences:** Kapt / KSP required. Small build-time cost.

---

## ADR-007 — libVLC as escape hatch, not default

- **Status:** Accepted.
- **Context:** VLC engine can play a handful of edge-case containers Media3 can't. But bundling libVLC by default is heavy and license-risky.
- **Decision:** Ship libVLC only in the extended build variant, only when a real, reproducible playback gap is documented against the test corpus (§16 in PLAYBACK.md).
- **Consequences:** Deferred until Phase 3. Interface is ready in P0 so retrofitting is trivial.

---

## ADR-008 — Separate `MediaItem` (logical) from `MediaFile` (physical)

- **Status:** Accepted. **Deviation from PRD §13.**
- **Context:** PRD's `MediaItem` bundles URI, size, and codec info. That's fine until a user has the same movie in 1080p and 4K, or a folder-scan re-imports the same file from a different SAF tree.
- **Decision:** Two entities. `MediaItem` is logical (title, duration, HDR profile). `MediaFile` is physical (uri, size, modifiedAt). 1:1 today, 1:N later.
- **Consequences:** Slightly more schema up front. Saves a very painful migration when multi-quality lands.

---

## ADR-009 — No custom DSP before Android's `Equalizer` proves inadequate

- **Status:** Accepted. **Deviation from PRD §23.**
- **Context:** PRD contemplates a custom DSP path from the start. Lazy sensei rule kicks in.
- **Decision:** P0 equalizer = Android `Equalizer` + `BassBoost` + `LoudnessEnhancer` behind an `AudioProcessor` interface. Custom DSP only if we have measurable user complaints the platform API can't resolve.
- **Consequences:** Ship faster. Interface allows swapping later without app-layer changes.

---

## ADR-010 — No analytics table, no `deviceFingerprint` field

- **Status:** Accepted.
- **Context:** Privacy is a hard product constraint, not a marketing angle.
- **Decision:** The data layer physically does not model analytics or fingerprints. A future "opt-in anonymous crash report" is a separate module gated behind an explicit user toggle.
- **Consequences:** No accidental data collection possible. Even a hostile PR would have to add a new schema.

---

## ADR-011 — Type-safe Navigation Compose routes

- **Status:** Accepted.
- **Context:** String-based routes are error-prone and untestable.
- **Decision:** Use Navigation Compose type-safe routes (`kotlinx.serialization`). Every route is a `@Serializable` data class.
- **Consequences:** Refactors ripple naturally through the compiler.

---

## ADR-012 — WorkManager is never used for real-time playback

- **Status:** Accepted.
- **Context:** WorkManager is deferrable — wrong tool for the frame-accurate world.
- **Decision:** WorkManager only for library scan, thumbnail cleanup, history trim, diagnostic rotation. Playback lives in a dedicated `MediaSessionService`.
- **Consequences:** Explicit rule reviewed in code review.

---

## ADR-013 — App is Apache-2.0, native components audited separately

- **Status:** Accepted.
- **Context:** Blanket-licensing an entire repo that bundles LGPL/GPL native code is a legal footgun.
- **Decision:** Apache-2.0 for application code. Each native component (FFmpeg, libVLC, libass) audited per build variant; `THIRD_PARTY_NOTICES.md` is CI-verified.
- **Consequences:** The `lumioPlay` variant may exclude components that would force GPL propagation.

---

## Template for new ADRs

```
## ADR-NNN — Short title

- **Status:** Proposed / Accepted / Superseded by ADR-XYZ
- **Context:** What forces the decision.
- **Decision:** What we chose.
- **Alternatives considered:** What we rejected and why.
- **Consequences:** Positive and negative.
```
