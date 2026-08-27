# Contributing to Lumio

Thank you for your interest in contributing to **Lumio**! Lumio is an open-source, privacy-first, cinematic Android media player built with modern Android standards.

---

## 1. Guiding Principles

1. **Media First:** Clean, modern, cinematic experience that gets out of the way of the content.
2. **Local-First & Privacy:** Zero telemetry, no analytics, no accounts, and strictly redacted diagnostic logs.
3. **Architectural Purity:** Clean architecture, strict dependency boundaries ([ADR-002](./architecture/SPEC/DECISIONS.md#adr-002--enforced-dependency-direction-no-reverse-edges)), and pure Kotlin domain entities (`core/model`).
4. **Playback Isolation:** All playback operations go through `PlaybackEngine`. Never import `androidx.media3.*` outside `:media:playback-media3`.

---

## 2. Development Setup

### Prerequisites
- **JDK:** OpenJDK 17+
- **Android SDK:** Compile SDK 35, Min SDK 23
- **Build System:** Gradle 8.10+ / Android Studio Koala / Ladybug or later

### Building the Project
```bash
# Clone the repository
git clone https://github.com/lumio/lumio-android.git
cd lumio-android

# Run static analysis and lint
./gradlew lint detekt

# Run unit tests
./gradlew test

# Assemble debug APK
./gradlew assemblePlayDebug
```

---

## 3. Architecture & Module Structure

Lumio is divided into high-cohesion, decoupled modules:
- `app/`: Application entry point, navigation host, and dependency injection root.
- `core/`: Common domain models, coroutine dispatchers, logging, and platform wrappers.
- `core/designsystem/`: Jetpack Compose Material 3 tokens, themes, and base UI components.
- `media/playback-api/`: Pure Kotlin abstraction for media engines.
- `media/playback-media3/`: AndroidX Media3 / ExoPlayer implementation.
- `data/`: Room persistence, DataStore preferences, MediaStore scanner, and repositories.
- `feature/`: High-level Compose UI features (`feature:player`, `feature:library`, `feature:settings`, etc.).

---

## 4. Coding Standards

- **Kotlin:** 100% Kotlin with Coroutines & StateFlow/SharedFlow.
- **Compose:** Stateless Composables that accept state and emit event lambdas (`(Event) -> Unit`).
- **Dependency Rule:** `UI → Feature ViewModel → Repository → Data / Media`. Reverse dependencies are blocked in CI.
- **Accessibility:** Touch targets must be at least 48x48dp, and all actionable nodes require semantic TalkBack descriptions.

---

## 5. Pull Request Process

1. Fork the repo and create your branch from `main` (`feature/your-feature-name` or `fix/your-fix-name`).
2. If introducing an architectural change or PRD deviation, document it in `architecture/SPEC/DECISIONS.md` as an ADR.
3. Ensure all tests pass (`./gradlew test`) and no lint errors are introduced (`./gradlew lint detekt`).
4. Submit a Pull Request referencing relevant issues using the PR template.
