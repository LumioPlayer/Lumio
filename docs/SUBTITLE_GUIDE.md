# Lumio Subtitle & libass Guide

Lumio provides comprehensive support for standard subtitles (SRT, VTT, WebVTT) and full styling parity for Advanced SubStation Alpha (ASS/SSA) anime subtitles.

---

## 📑 Supported Subtitle Formats

| Format | Extension | Rendering Engine | Styling Capabilities |
| :--- | :--- | :--- | :--- |
| **SubRip** | `.srt` | Jetpack Compose / Media3 | System font, size, color, background |
| **WebVTT** | `.vtt` | Jetpack Compose / Media3 | CSS styling, cue positioning, colors |
| **ASS / SSA** | `.ass`, `.ssa` | NDK `libass` (`native:libass`) | Full positioning, font attachments, karaoke, vector drawings |

---

## 🎨 libass NDK Architecture

In the `lumioExtended` distribution variant, `native:libass` compiles the open-source `libass` library via the Android NDK:

1. **Font Attachment Extraction:** Embedded fonts in Matroska (`.mkv`) files are extracted into private app cache and loaded into `libass` font memory.
2. **Real-time Surface Blitting:** Subtitle frames are rendered into transparent ARGB bitmaps and composited over the video surface at native display refresh rate.
3. **Encoding Fallback:** When non-UTF8 encodings are encountered, Lumio uses `UniversalDetector` / charset detection to prevent mojibake garbled characters.
