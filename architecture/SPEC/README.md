# Lumio — SPEC

> The single source of truth for what Lumio is, how it's built, and why.
> If it's not in this folder, it's not a promise.

## How to read this folder

Read top-to-bottom. Each file is ~1 coffee.

| # | File | Read when you want to know… |
|---|---|---|
| 1 | [REQUIREMENTS.md](./REQUIREMENTS.md) | **What** we're building, for whom, and what "done" means. |
| 2 | [ARCHITECTURE.md](./ARCHITECTURE.md) | **How** the codebase is shaped. Module graph, dependency rule, playback abstraction. |
| 3 | [PLAYBACK.md](./PLAYBACK.md) | Everything about decoders, engines, tracks, subtitles, HDR. |
| 4 | [DATA.md](./DATA.md) | Room schema, media scanning, thumbnails, migrations. |
| 5 | [UI.md](./UI.md) | Compose structure, gestures, state, navigation, theming, a11y. |
| 6 | [ROADMAP.md](./ROADMAP.md) | Phases, priorities (P0/P1/P2), V1.0 Definition of Done. |
| 7 | [DECISIONS.md](./DECISIONS.md) | Architecture Decision Records. Deviations from the PRD live here. |

## Guiding principle (posted above every keyboard)

> Don't build complexity because VLC has complexity.
> Build complexity only when the problem demands it.

## Non-goals (say no early)

Lumio is **not** a social network, streaming service, cloud, torrent client, file manager, editor, downloader, recommendation engine, ad platform, or account system.

It is a damn good media player.

## Contributing to the SPEC

- Change a `.md` in the same PR as the code that implements it.
- Any deviation from these docs needs a new ADR in `DECISIONS.md`.
- Prose is UPPERCASE-noun-free. No section headings shouting `PLAYBACK ENGINE`.
