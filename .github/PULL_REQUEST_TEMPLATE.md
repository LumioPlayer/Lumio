## Description
<!-- Briefly describe what this PR changes, adds, or fixes. -->

## Linked Issues
<!-- Reference issues: Closes #123, Fixes #456 -->

## Type of Change
- [ ] Bug fix (non-breaking change which fixes an issue)
- [ ] New feature (non-breaking change which adds functionality)
- [ ] Architecture / Refactoring (structural improvements without behavioral change)
- [ ] Performance optimization
- [ ] Documentation update

## Architectural Conformance Checklist
- [ ] Dependency rules preserved: `UI → Feature ViewModel → Repository → Data / Media`
- [ ] No `androidx.media3.*` imports outside `:media:playback-media3`
- [ ] `core/model` remains pure Kotlin (zero Android / Room dependencies)
- [ ] No telemetry / tracking added
- [ ] All new UI components follow [DESIGN.md](./DESIGN.md) (Material 3 tokens, 48dp touch targets)
- [ ] Tests added/updated for new behavior
- [ ] All unit tests pass locally (`./gradlew test`)
