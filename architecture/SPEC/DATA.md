# Lumio — Data

> Room schema, media discovery, thumbnails, migrations, preferences.

## 1. Storage layers

| Layer | Tech | Purpose |
|---|---|---|
| Relational media data | **Room** (target 2.8.4, kept current) | Media items, folders, playback state, playlists, history |
| Preferences | **DataStore (Proto)** | User settings, per-feature toggles |
| Secrets | **Android Keystore** via `EncryptedSharedPreferences` | SMB credentials, future accounts |
| Files | App-private storage + SAF-granted URIs | Thumbnails, subtitle sidecars, diagnostics dumps |

No SQLite handwritten. No SharedPreferences (except the Keystore-wrapped one).

## 2. Media discovery

```
      MediaStore  ─┐
                    ├──► MediaScanner ──► Metadata extraction ──► Room ──► Library UI
   SAF-granted   ─┘
```

- **MediaStore first.** Never a filesystem crawl. Never `READ_EXTERNAL_STORAGE` on API 30+.
- **SAF for user-selected folders** (NAS mount points, SD-card sub-trees).
- Scanner properties: **incremental · cancellable · low-priority · battery-conscious · resumable.**
- Runs via WorkManager on `NetworkType.NOT_REQUIRED` + `requiresBatteryNotLow = true`.

### File identity

A file is considered "same" iff `(uri, size, modifiedAt)` matches. Unchanged files are **never reprocessed** — this is the difference between a 30-second rescan and a 5-minute one.

## 3. Room schema

Entities:

- `MediaItem` — logical piece of content (episode, movie, video).
- `MediaFile` — physical file on disk / network. 1:1 with `MediaItem` today, 1:N later (e.g. same movie in multiple qualities).
- `Folder` — a container of items (filesystem folder or SAF tree).
- `PlaybackPosition` — resume state per MediaItem.
- `Subtitle` — sidecar subtitle files.
- `AudioTrack` / `VideoTrack` / `SubtitleTrack` — track metadata cached from probes.
- `Playlist` + `PlaylistEntry` — manual playlists.
- `Favorite`
- `WatchHistory` (bounded, e.g. last 500 entries)
- `Bookmark`
- `ScanLocation` — where the scanner has been told to look.

```kotlin
@Entity(tableName = "media_items", indices = [Index("uri", unique = true)])
data class MediaItem(
    @PrimaryKey val id: String,          // stable hash of (uri, size, modifiedAt)
    val uri: String,
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int?,
    val height: Int?,
    val container: String?,
    val videoCodec: String?,
    val audioCodec: String?,
    val hdrFormat: String?,
    val frameRate: Float?,
    val bitrate: Long?,
    val addedAt: Long,
    val modifiedAt: Long,
    val lastPlayedAt: Long?,
    val playCount: Int = 0,
    val folderId: String,
)

@Entity(tableName = "playback_positions")
data class PlaybackPosition(
    @PrimaryKey val mediaItemId: String,
    val positionMs: Long,
    val durationMs: Long,
    val playbackSpeed: Float = 1.0f,
    val audioTrackId: String?,
    val subtitleTrackId: String?,
    val subtitleDelayMs: Long = 0,
    val audioDelayMs: Long = 0,
    val zoomMode: String?,
    val updatedAt: Long,
)
```

🔧 **DEVIATION from PRD §13:** PRD merges `MediaItem` and file identity. This spec separates `MediaItem` (logical) from `MediaFile` (physical) from day one — costs nothing now, saves a painful migration when features like multi-quality land in Phase 3.

## 4. Metadata extraction

Extract on discovery, incrementally:

- Title · duration · size
- Resolution · codec · bitrate · FPS
- Audio tracks · subtitle tracks
- HDR format · rotation · container

Extractor uses `MediaMetadataRetriever` + Media3's `MetadataRetriever` for track lists. Failures are logged, item is still surfaced with graceful-degradation ("Unknown duration").

## 5. Continue Watching

A `MediaItem` is in Continue Watching iff:

```
lastPlayedAt within 90 days
AND positionMs between 5 % and 95 % of durationMs
```

Percentages are user-configurable in Advanced Settings.

## 6. Thumbnails

**Never** generate the full thumbnail timeline during library scanning. That's a battery bomb.

Flow:

```
Media discovered  →  metadata stored  →  thumbnail requested  →  generate  →  cache
```

- Small "poster" thumbnail: generated on first render of the library row.
- Timeline thumbnails (for scrub preview): generated **only when the player screen opens**, sparsely (~1 frame every 10 s), on `Dispatchers.Default`.
- **LRU disk cache**: fixed budget (default 200 MB, user-configurable), oldest evicted first.
- Loading: Coil, with a custom `Fetcher` that talks to our thumbnail cache.

## 7. Database migrations

- Every schema change ships with a Room migration + a Room `AutoMigrationSpec` where feasible.
- Migration tests run in CI on the current schema exported to `schemas/`.
- Never `fallbackToDestructiveMigration()` in release builds.

## 8. Preferences (DataStore)

Grouped protos per settings section:

```
PlaybackPrefs · VideoPrefs · AudioPrefs · SubtitlePrefs ·
GesturePrefs · LibraryPrefs · NetworkPrefs · AppearancePrefs ·
PrivacyPrefs · AdvancedPrefs
```

Every pref has a default. UI reads via `Flow<PrefsSnapshot>`.

## 9. Background maintenance (WorkManager)

Periodic jobs, all deferrable and battery-aware:

- **Library rescan** (daily, incremental)
- **Metadata backfill** (after schema changes)
- **Thumbnail cleanup** (LRU trim past budget)
- **History trim** (keep last N entries)
- **Diagnostic log rotation**

WorkManager is **never** used for real-time playback.

## 10. Privacy at the data layer

- No analytics table.
- No `deviceFingerprint` field anywhere.
- `WatchHistory` is bounded and user-clearable ("Clear history" in Privacy settings).
- Diagnostics dumps live in app-private storage until the user shares them; deleted after 7 days.

## 11. Backup / export

- `Playlists` can be exported as M3U or JSON.
- Full library state export/import behind an Advanced toggle (opt-in, produces a signed JSON — no auto-cloud).
- No auto-backup to Google Drive by default (`android:allowBackup="false"` unless user explicitly opts in via a future setting).
