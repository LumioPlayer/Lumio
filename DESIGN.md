# Lumio Design System

> **Status:** Foundational  
> **Platform:** Android / Jetpack Compose / Material 3  
> **Product:** Lumio — privacy-first local media player  
> **Design direction:** Cinematic discovery × powerful playback × technical transparency

---

## 1. Purpose

This document is the canonical visual and interaction design system for Lumio.

Every Lumio screen, component, interaction, animation, theme, and future feature should inherit from this system unless a documented product decision explicitly overrides it.

Lumio should feel:

- cinematic without pretending to be a streaming service
- powerful without becoming cluttered
- technical without becoming intimidating
- premium without becoming ornamental
- Android-native without looking generic

### Design equation

**Netflix cinematic presentation**
+
**MX Player interaction power**
+
**VLC technical transparency**
+
**Material 3 Android foundations**
=
**Lumio**

This is inspiration, not imitation. Lumio must have its own visual identity.

---

# 2. Product Design Principles

## 2.1 Media first

The user's media is the primary visual content.

Do not let navigation, decoration, settings, or metadata overpower the media itself.

## 2.2 Progressive disclosure

Show the simplest useful control first.

Advanced functionality should be available through secondary surfaces:

- bottom sheets
- side sheets
- contextual menus
- advanced settings
- diagnostics

A beginner should be able to play a video without understanding codecs, renderers, or decoder selection.

## 2.3 Cinematic, not streaming

Lumio can borrow the visual grammar of premium streaming applications:

- large hero artwork
- horizontal media rails
- poster cards
- cinematic gradients
- immersive player

But it must never invent streaming-service concepts that do not exist.

Never add:

- subscriptions
- profiles
- social feeds
- artificial recommendations
- trending content
- cloud libraries
- advertisements

Lumio presents the user's own media.

## 2.4 Power when needed

MX Player/VLC-level controls should exist, but they should not dominate the default experience.

Primary playback:

- play/pause
- seek
- previous/next
- audio
- subtitles

Advanced playback:

- speed
- decoder
- aspect ratio
- rotation
- equalizer
- audio delay
- subtitle delay
- diagnostics

## 2.5 Explain failures

Errors should answer:

1. What happened?
2. Why did it happen?
3. What can the user do now?

Never expose a generic "Playback failed" when the application knows more.

## 2.6 Local by default

The interface must reinforce that Lumio is local-first.

Privacy messaging should be clear but quiet.

Preferred language:

> Your media stays on your device unless you explicitly choose to share it.

Avoid privacy marketing banners throughout the application.

---

# 3. Visual Language

## 3.1 Overall aesthetic

Lumio uses a dark cinematic visual language as its signature.

Characteristics:

- deep backgrounds
- restrained surfaces
- large imagery
- soft elevation
- minimal borders
- high-quality typography
- subtle motion
- generous spacing
- selective accent color

The application should feel almost invisible while media is playing.

## 3.2 Visual density

### Home

Low-to-medium density.

Prioritize:

1. artwork
2. title
3. essential metadata
4. action

### Library

Medium density.

Users may browse many items, so information density can increase.

### Player

Low density while controls are hidden.

Medium density while controls are visible.

### Diagnostics / Media Info

High density is acceptable.

These are explicitly technical surfaces.

---

# 4. Color System

The color system is expressed through semantic roles rather than hard-coded colors.

## 4.1 Core semantic roles

```text
background
backgroundElevated
backgroundSubtle

surface
surfaceElevated
surfaceContainer
surfaceContainerHigh

textPrimary
textSecondary
textTertiary
textDisabled

accent
accentContainer
onAccent

success
warning
error
info

scrim
divider
focus
```

Components should consume semantic roles rather than directly referencing raw color values.

## 4.2 Dark theme

The default Lumio experience is dark.

Characteristics:

- background: near-black charcoal
- elevated surfaces: slightly lighter charcoal
- primary text: soft white
- secondary text: muted gray
- tertiary text: subdued gray
- accent: one restrained Lumio accent
- scrim: deep translucent black

Do not use pure white for every piece of text.

Do not use pure black for every surface.

## 4.3 True Black theme

True Black is an OLED-oriented theme.

Rules:

- primary background can be `#000000`
- elevated surfaces should remain visually distinguishable
- avoid losing hierarchy through excessive black-on-black surfaces
- artwork remains full-quality
- controls remain readable

## 4.4 Light theme

Light mode should preserve Lumio's identity.

Do not simply invert the dark theme.

Use:

- warm/cool neutral backgrounds
- subtle surface elevation
- dark primary text
- restrained accent
- soft dividers

## 4.5 Dynamic color

Material 3 dynamic colors may be used when:

- supported by the device
- enabled by the user
- no explicit Lumio theme override is active

Dynamic colors must not destroy media readability.

---

# 5. Typography

Use the Android system typography foundation and Material 3 type scale.

## 5.1 Hierarchy

### Hero title

Large, bold, cinematic.

Used only for prominent hero media.

### Screen title

Large / headline-level.

Examples:

- Home
- Library
- Favorites
- Settings

### Section title

Medium-large and semibold.

Examples:

- Continue Watching
- Recently Added
- Movies
- TV Shows

### Media title

Medium, semibold.

### Metadata

Small, muted.

Examples:

```text
4K · HEVC · HDR10
01:42:31
```

### Technical metadata

Compact and structured.

Prefer monospaced typography only for values where alignment or technical clarity benefits.

## 5.2 Rules

- Never encode meaning using font weight alone.
- Do not use excessive uppercase labels.
- Do not use decorative display fonts.
- Text containers must grow for large accessibility text.
- Use `sp`, never fixed text heights.

---

# 6. Spacing System

Use a consistent 4dp base grid.

Preferred spacing tokens:

```text
space4   = 4dp
space8   = 8dp
space12  = 12dp
space16  = 16dp
space20  = 20dp
space24  = 24dp
space32  = 32dp
space40  = 40dp
space48  = 48dp
space64  = 64dp
```

## 6.1 Default content padding

Phone:

```text
16dp horizontal
```

Large screens:

```text
24–32dp horizontal
```

Hero content can extend closer to screen edges.

## 6.2 Section spacing

Use:

```text
24–32dp
```

between major media sections.

Avoid excessive vertical whitespace between tightly related rails.

---

# 7. Shape System

Use restrained corner radii.

Preferred:

```text
small      = 8dp
medium     = 12dp
large      = 16dp
extraLarge = 20–24dp
```

## 7.1 Media cards

Default:

```text
12dp
```

Poster cards may use:

```text
12–16dp
```

## 7.2 Sheets

Use Material 3 large/extra-large shapes.

## 7.3 Buttons

Use Material 3 button shapes.

Do not round everything into pills.

Pills are reserved for:

- compact filters
- selected chips
- playback state badges
- temporary feedback

---

# 8. Elevation and Surfaces

Lumio should rely more on tonal elevation than shadows.

Preferred hierarchy:

```text
Background
    ↓
Surface
    ↓
Surface Elevated
    ↓
Modal / Sheet
```

Avoid visible borders around every card.

Use borders only when necessary for:

- accessibility
- selected state
- focus state
- technical distinction

---

# 9. Iconography

Use Material Symbols / Android-compatible icons.

Icon style:

- simple
- geometric
- recognizable
- consistent stroke weight
- no decorative icon packs

Examples:

```text
Search
Settings
Favorite
Playlist
Folder
Play
Pause
SkipNext
SkipPrevious
Volume
Brightness
Subtitles
Speed
AspectRatio
Rotate
Info
BugReport
MoreVert
```

Icons must always have semantic descriptions where actionable.

Never use an icon without an accessible content description unless it is purely decorative.

---

# 10. Navigation

## 10.1 Phone

Primary navigation:

```text
Home
Library
Playlists
Favorites
Settings
```

Use Material 3 bottom navigation.

The player is a fullscreen destination and temporarily removes normal navigation chrome.

## 10.2 Tablet / large screen

Use an adaptive navigation rail.

Navigation should remain visually lightweight.

## 10.3 Navigation rules

- Back always returns to the previous logical destination.
- Player entry must be immediate.
- Player exit must restore the previous browsing position.
- Do not reset library scroll state unnecessarily.
- Deep links must land directly on their target destination.

---

# 11. Home Design

Home is the primary discovery surface.

## 11.1 Structure

```text
Top App Bar
        ↓
Hero / Continue Watching
        ↓
Continue Watching
        ↓
Videos
        ↓
Movies
        ↓
TV Shows
        ↓
Folders
        ↓
Favorites
        ↓
Playlists
```

Empty sections collapse completely.

## 11.2 Hero

The hero is based on actual playback state.

Use:

- large 16:9 or cinematic artwork
- image scrim
- title
- useful metadata
- remaining time
- Resume action

Example:

```text
THE LORD OF THE RINGS

1h 42m remaining
4K · HEVC · HDR10

[ Resume ]   [ More ]
```

Do not fabricate recommendations.

## 11.3 Hero gradient

Use a multi-stop scrim only where required for text legibility.

The gradient should disappear naturally into the background.

Never cover the entire image with a heavy opaque overlay.

---

# 12. Media Card System

All media cards inherit from a common visual language.

## 12.1 Landscape card

Ratio:

```text
16:9
```

Contains:

- thumbnail
- optional progress indicator
- optional duration badge
- title
- secondary metadata

## 12.2 Poster card

Ratio approximately:

```text
2:3
```

Use for:

- movies
- TV series
- poster-oriented media

## 12.3 Episode card

Contains:

- thumbnail
- series title
- episode title
- season/episode
- duration
- progress

## 12.4 Folder card

Contains:

- visual folder representation
- folder title
- item count

Folder cards should belong visually to the media library.

## 12.5 Card interaction

Tap:

```text
play/open
```

Long press:

```text
contextual actions
```

Context actions may include:

- Play
- Add to playlist
- Favorite
- Rename
- Move
- Copy
- Share
- Open with
- Properties
- Remove from library

Do not display all actions on the card.

---

# 13. Media Rails

Rails use horizontal `LazyRow`.

Rules:

- consistent card widths within a rail
- predictable spacing
- strong section title
- no excessive decorative separators
- horizontal scrolling should feel natural
- do not force users through a carousel if all content is already visible on large screens

Cards should partially reveal the next item where useful to communicate horizontal scrollability.

---

# 14. Library

Library is more structured than Home.

## 14.1 Primary categories

```text
All Videos
Movies
TV Shows
Folders
Favorites
History
Playlists
```

## 14.2 Sorting

Supported sorting concepts:

```text
Recently added
Recently played
Name
Duration
Size
Most played
```

## 14.3 Layout

Default:

```text
cinematic grid
```

Alternative:

```text
compact list
```

The list view is useful for users with large libraries or when filenames/metadata matter more than artwork.

---

# 15. Folder Screens

Folder screens retain Lumio's media-first identity.

Header:

```text
Back
Folder name
More
```

Optional breadcrumb:

```text
Movies / Marvel / Avengers
```

Do not recreate a desktop file explorer.

File operations remain secondary.

---

# 16. Player Design

The player is the most interaction-sensitive surface in Lumio.

## 16.1 Layer architecture

The visual architecture mirrors the implementation:

```text
Video Surface
      ↓
Gesture Layer
      ↓
Compose Controls Overlay
```

Controls automatically hide after approximately 3 seconds of inactivity.

Tap toggles control visibility.

## 16.2 Player states

The player has three primary visual states:

### Hidden controls

Only video.

Minimal or no chrome.

### Controls visible

Show:

- top bar
- center controls
- bottom timeline
- advanced-control entry

### Advanced controls

Show side rail or sheet:

- Audio
- Subtitles
- Speed
- Decoder
- Aspect
- Rotation
- Sleep Timer
- Equalizer

---

# 17. Player Top Bar

Use a translucent scrim.

Left:

```text
Back
```

Center/left:

```text
Title
```

Right:

```text
Cast (future)
More
```

Do not permanently display technical metadata here.

---

# 18. Player Center Controls

Primary:

```text
Previous
Play/Pause
Next
```

The play/pause control receives the strongest visual emphasis.

Controls should have minimum 48dp touch targets.

Use translucent surfaces rather than solid white buttons.

---

# 19. Seek Bar

Bottom controls contain:

```text
current position
timeline
duration
```

Example:

```text
00:42:17 ─────────────── 01:42:31
```

When scrubbing:

- show current seek position
- show thumbnail preview
- show time
- provide haptic feedback at meaningful thresholds

Thumbnail generation remains lazy and player-scoped.

---

# 20. Gesture System

Gesture visuals must provide immediate feedback.

## 20.1 Brightness

Left vertical drag:

```text
Brightness
███████░░░
```

## 20.2 Volume

Right vertical drag:

```text
Volume
████████░░
```

## 20.3 Seek

Horizontal drag:

```text
+00:15
```

or:

```text
-00:15
```

Include thumbnail preview where available.

## 20.4 Double tap

Left:

```text
rewind 10s
```

Right:

```text
forward 10s
```

Center:

```text
play/pause
```

## 20.5 Long press

Temporary:

```text
2×
```

Release returns to the previous speed.

## 20.6 Pinch

Controls:

```text
Fit
Fill
Crop
```

or custom zoom.

Gesture feedback should:

- appear immediately
- be centered or near the interaction zone
- animate quickly
- disappear automatically
- never permanently obstruct video

---

# 21. Bottom Sheets

Use Material 3 modal bottom sheets for secondary player controls.

Primary sheet types:

```text
Audio
Subtitles
Speed
Media Info
```

Sheets should:

- have clear titles
- expose selected state
- use large touch targets
- allow fast dismissal
- preserve playback state

Avoid nested sheets where possible.

---

# 22. Audio Sheet

Example:

```text
Audio

✓ English
  E-AC-3 · 5.1

  Japanese
  AAC · Stereo

────────────────

Audio delay
Volume boost
Equalizer
```

Selected track must be distinguishable through:

- icon
- typography
- container state

Never rely only on color.

---

# 23. Subtitle Sheet

Example:

```text
Subtitles

✓ Off

  English
  SRT

  English
  ASS

  Japanese
  ASS

────────────────

Subtitle settings
```

Advanced subtitle settings:

```text
Font
Size
Color
Background
Outline
Opacity
Position
Delay
Encoding
```

ASS/SSA is a first-class capability.

---

# 24. Speed Selector

Use a simple, scannable selection surface.

```text
0.25×   0.5×   0.75×
1.0×    1.25×  1.5×
1.75×   2.0×   2.5×
3.0×
```

Current selection is clearly highlighted.

Provide:

```text
Custom
```

for values such as:

```text
1.37×
```

---

# 25. Media Info

Media Info is intentionally denser than normal Lumio screens.

Structure:

```text
VIDEO

Container       Matroska
Codec           HEVC (Main 10)
Resolution      3840 × 2160
Frame rate      23.976 FPS
Bitrate         18.2 Mbps
HDR             HDR10

AUDIO

Codec           E-AC-3
Channels        5.1
Sample rate     48 kHz
Bitrate         640 kbps

SUBTITLES

English         ASS
Japanese        SRT
```

Use a consistent two-column key/value layout.

Technical values should be easy to scan and copy.

---

# 26. Diagnostics

Diagnostics is the expert-facing surface.

Example:

```text
Playback Diagnostics

Decoder
c2.qti.hevc.decoder

Hardware acceleration
Hardware

Video FPS
23.976

Rendered FPS
23.976

Dropped frames
3

Skipped frames
0

Buffer
2400 ms

Audio
E-AC-3 · 5.1 · 48 kHz
```

Actions:

```text
Copy diagnostics
Share diagnostics
```

Diagnostics should feel precise rather than alarming.

Never expose private file paths, filenames, or media content in diagnostic output unless the user explicitly chooses to share information that contains them.

---

# 27. Playback Errors

Errors use recovery-focused surfaces.

## File not found

```text
This file no longer exists.

[ Remove from library ]
```

## Unsupported format

```text
Lumio can't decode this format.

[ Try software decoder ]
[ View diagnostics ]
```

## Decoder failure

```text
The decoder stopped unexpectedly.

[ Retry ]
[ Try software decoder ]
[ Diagnostics ]
```

## Network failure

```text
Can't reach the source.

[ Retry ]
[ Check connection ]
```

## Permission denied

```text
Lumio needs access to this folder.

[ Grant access ]
```

## Unknown

```text
Something went wrong.

[ Retry ]
[ View diagnostics ]
[ Report ]
```

Error surfaces must use calm language.

Avoid:

- red screens
- giant warning icons
- technical stack traces
- blame-oriented language

---

# 28. Playlists

Playlist detail is collection-oriented.

Header:

```text
Playlist artwork
Playlist name
24 videos · 8h 42m

[ Play all ] [ Shuffle ]
```

Below:

Reorderable media list.

Actions remain contextual.

---

# 29. Favorites

Favorites should reuse the standard media grid.

Header:

```text
Favorites
```

No separate visual language is necessary.

---

# 30. History

History is bounded and privacy-conscious.

Group by:

```text
Today
Yesterday
Earlier
```

Each item:

- thumbnail
- title
- last played
- progress

Optional privacy message:

> Your watch history stays on this device.

Avoid surveillance-like visual treatment.

---

# 31. Settings Design

Settings use Material 3 conventions.

Categories:

```text
Playback
Video
Audio
Subtitles
Gestures
Library
Network
Appearance
Privacy
Advanced
Diagnostics
About
```

## 31.1 Basic settings

Use simple controls:

- switches
- sliders
- segmented selection
- radio selection
- dropdowns
- dialogs

## 31.2 Advanced settings

Technical settings should be visually grouped and clearly labeled.

Examples:

```text
Decoder priority
Auto / Force HW / Force SW

Video renderer
...

Audio renderer
...

Debug overlay
...

Dropped-frame logging
...

Network logging
...
```

Do not expose these controls on Home or the default Player overlay.

---

# 32. Empty States

Empty states should be calm and purposeful.

Example:

```text
No videos yet

Your library is waiting.

Add a folder or open a video to get started.

[ Add media folder ]
[ Open video ]
```

Use subtle abstract/cinematic imagery where appropriate.

Avoid childish illustrations.

Avoid excessive onboarding language.

---

# 33. First Run

Keep onboarding short.

## Screen 1

```text
Welcome to Lumio

Your private media player.

No account.
No tracking.
No cloud.
```

## Screen 2

```text
Choose your media

Allow Lumio to access the folders
containing your media.

[ Continue ]
```

Do not create a long onboarding carousel.

---

# 34. Privacy UX

Privacy should be understandable in one sentence.

Preferred:

> Your library, playback history, and diagnostics stay on your device unless you explicitly share them.

Privacy settings include:

```text
Clear watch history
Clear diagnostics
Opt-in crash reporting
```

Never create an analytics dashboard.

---

# 35. Motion System

Motion communicates state, not decoration.

## 35.1 Timing

Default UI transitions:

```text
100–200 ms
```

Player overlay transitions:

```text
<= 200 ms
```

Avoid slow transitions that interfere with playback.

## 35.2 Preferred motion

Use:

- fade
- subtle scale
- short slide
- crossfade
- progress interpolation

Avoid:

- bouncing
- excessive spring effects
- long cinematic transitions
- decorative parallax everywhere

## 35.3 Reduce Motion

When Android Reduce Motion is enabled:

- replace slides with fades
- minimize scale effects
- remove unnecessary movement

---

# 36. Haptics

Use mild haptic feedback for meaningful interactions:

- double-tap seek
- gesture threshold crossing
- temporary 2× speed activation
- selection of important playback states

Do not add haptics to every button.

---

# 37. Responsive Design

## Phone portrait

```text
Bottom navigation
2–3 card columns where appropriate
Large hero
Compact metadata
```

## Phone landscape

```text
Immersive player
Expanded media grid
Reduced vertical chrome
```

## Tablet

```text
Navigation rail
3–5 media columns
Larger hero
More visible metadata
```

## Foldables

On posture changes:

- preserve playback
- preserve navigation state
- adapt layout without unnecessary recreation
- expand controls on the larger display

## Large screens

Use additional width for:

- more cards per row
- wider media information
- two-pane settings where useful

Never shrink cards simply to fit more content.

---

# 38. Accessibility

Accessibility is a design requirement, not a later QA task.

Minimum:

```text
48 × 48dp
```

for interactive targets.

Support:

- TalkBack
- large text
- high contrast
- keyboard navigation
- focus states

## Semantic labels

Every actionable control must have a meaningful semantic label.

Bad:

```text
Button
```

Good:

```text
Resume The Lord of the Rings
```

Bad:

```text
Icon
```

Good:

```text
Open subtitles
```

## Focus

Focus states must remain visible in:

- keyboard navigation
- accessibility navigation
- future TV/remote support

---

# 39. Component Architecture

Create reusable Compose components around semantic roles.

Recommended components:

```text
LumioTopBar
LumioBottomNavigation
LumioNavigationRail

HeroMedia
MediaRail
MediaCard
PosterCard
EpisodeCard
FolderCard
ContinueWatchingCard

PlaybackControls
PlaybackSeekBar
PlaybackOverlay
GestureFeedback

AudioTrackSheet
SubtitleSheet
SpeedSheet
MediaInfoSheet

SettingsSection
SettingsRow
SettingsToggle
SettingsSelector
SettingsSlider

DiagnosticRow
MediaInfoRow

ErrorRecoveryCard
EmptyState
ContextMenu
```

Components should not own business logic.

UI events flow outward.

---

# 40. State and UI Responsibilities

The design system assumes the architecture:

```text
UI
 ↓
Feature ViewModel
 ↓
Repository
 ↓
Data / Media
```

Each screen receives immutable UI state.

Composables:

- render state
- emit events
- do not own business decisions
- do not perform repository operations
- do not contain playback policy

Example:

```text
PlayerScreen(
    state = playerUiState,
    onEvent = viewModel::onEvent
)
```

---

# 41. Player Design and Playback Architecture

The visual system must respect the playback architecture.

Primary engine:

```text
Media3 / ExoPlayer
```

Fallback:

```text
Hardware
→ Media3 software
→ optional FFmpeg
→ optional VLC
→ meaningful error
```

The UI should never assume that a particular decoder is always available.

Therefore decoder state must be represented explicitly when relevant:

```text
Hardware
Software
Unavailable
Fallback active
```

---

# 42. Metadata Hierarchy

Metadata is shown according to importance.

## Level 1 — user-facing

```text
Title
Duration
Progress
```

## Level 2 — useful technical

```text
4K
1080p
HDR
HEVC
5.1
```

## Level 3 — expert

```text
Container
Codec profile
Bitrate
Renderer
Decoder
Buffer
FPS
Dropped frames
```

Level 3 belongs primarily in Media Info and Diagnostics.

---

# 43. Content States

Every major screen should visually account for:

```text
Loading
Loaded
Empty
Error
Refreshing
Unavailable
```

Loading should use restrained placeholders.

Avoid large spinners where skeleton/content placeholders communicate progress better.

---

# 44. Performance Rules

The visual system must not encourage expensive UI behavior.

## Thumbnails

Do not generate full timeline thumbnails during library scanning.

Use:

```text
Library item
→ poster requested
→ generate/cache
```

For playback:

```text
Player opened
→ timeline thumbnails generated lazily
→ cache
```

Use the existing LRU thumbnail cache.

## Compose

Avoid unnecessary recomposition.

Player position is high-frequency state and should not cause unrelated UI to recompose.

---

# 45. Privacy and Data Boundaries

The design must never require an analytics model.

Do not create UI for:

- tracking dashboards
- device fingerprints
- user behavior profiles

Watch history is:

- bounded
- user-clearable
- local

Diagnostics are:

- app-private
- user-shareable
- rotated
- temporary

---

# 46. Design Tokens for Implementation

Define a centralized design token layer.

Suggested structure:

```text
LumioTheme
LumioColors
LumioTypography
LumioSpacing
LumioShapes
LumioDimensions
LumioMotion
LumioElevation
```

Example semantic API:

```kotlin
LumioTheme.colors.background
LumioTheme.colors.surface
LumioTheme.colors.textPrimary
LumioTheme.colors.textSecondary
LumioTheme.colors.accent

LumioTheme.spacing.md
LumioTheme.spacing.lg

LumioTheme.shapes.mediaCard
LumioTheme.shapes.sheet

LumioTheme.motion.fast
LumioTheme.motion.normal
```

Avoid scattered constants such as:

```kotlin
Color(...)
16.dp
12.dp
200.ms
```

when those values represent design-system decisions.

---

# 47. Theme Modes

Supported modes:

```text
System
Light
Dark
Black
```

Theme selection should immediately update the application.

Community/custom themes are a future extension.

The design system should therefore keep the color layer replaceable.

---

# 48. Design Do / Don't

## Do

- make media visually dominant
- use cinematic artwork
- keep controls discoverable
- hide advanced complexity until needed
- use Material 3 foundations
- provide strong accessibility
- use meaningful errors
- preserve playback state
- maintain visual consistency across screens
- make technical information precise

## Don't

- copy Netflix directly
- copy MX Player directly
- copy VLC directly
- turn Home into a file browser
- add fake recommendations
- add ads
- add accounts
- add unnecessary borders
- expose every player control at once
- use animation for decoration alone
- sacrifice performance for visual effects

---

# 49. Screen-to-System Mapping

| Screen | Primary design emphasis |
|---|---|
| Home | Cinematic discovery |
| Library | Structured browsing |
| Folder | Local organization |
| Player | Immersive playback |
| Audio | Fast track switching |
| Subtitles | Precision and accessibility |
| Speed | Quick selection |
| Media Info | Technical transparency |
| Diagnostics | Expert visibility |
| Playlist | Collection management |
| Favorites | Fast retrieval |
| History | Privacy-conscious recall |
| Settings | Progressive disclosure |
| Errors | Recovery and explanation |
| Empty states | Clear next action |

---

# 50. Design Quality Gate

A Lumio screen is ready only when it satisfies all of the following:

### Visual

- [ ] Uses Lumio semantic colors
- [ ] Uses Lumio typography hierarchy
- [ ] Uses the spacing grid
- [ ] Uses approved shapes
- [ ] Has consistent iconography
- [ ] Does not visually imitate another application

### Interaction

- [ ] Primary action is obvious
- [ ] Advanced actions are progressively disclosed
- [ ] Touch targets are at least 48dp
- [ ] Loading/empty/error states exist
- [ ] Back behavior is logical

### Accessibility

- [ ] TalkBack labels exist
- [ ] Large text does not clip
- [ ] Focus states are visible
- [ ] Color is not the only state indicator

### Architecture

- [ ] Composable only renders state
- [ ] Events flow to ViewModel
- [ ] No business logic in UI
- [ ] No feature-to-feature dependency is introduced

### Performance

- [ ] No unnecessary recomposition
- [ ] Images are lazy-loaded
- [ ] Timeline thumbnails are player-scoped
- [ ] Animations are <= 200ms where applicable

---

# 51. Design North Star

Every design decision should pass this test:

> **Does this make the user's media easier to discover, easier to control, or easier to understand?**

If yes, keep it.

If it adds complexity without improving one of those three outcomes, remove it.

Lumio should feel like a player that gets out of the way until the user needs its power.

---

# 52. Final Product Identity

Lumio is not:

> Netflix for local files.

Lumio is:

> **A premium local media experience built with the clarity of modern streaming interfaces and the power of a professional media player.**

The visual personality should remain:

**Cinematic.  
Minimal.  
Fast.  
Powerful.  
Private.  
Android-native.**

And the core promise remains:

> **Your media. Your device. Your player.**
