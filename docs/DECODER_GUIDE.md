# Lumio Decoder & Hardware Capability Guide

Lumio uses an intelligent capability probing and hardware/software decoder fallback pipeline.

---

## 🔍 Hardware Capability Probe

Upon initializing media playback, `DecoderCapabilityProbe` queries Android's `MediaCodecList` for:
- Video codecs (`video/avc`, `video/hevc`, `video/av01`, `video/x-vnd.on2.vp9`, `video/mp4v-es`)
- Maximum supported resolution (width × height)
- Maximum frame rate (e.g. 60fps, 120fps)
- HDR profiles (HDR10, HDR10+, HLG, Dolby Vision)

Hardware acceleration is identified using `MediaCodecInfo.isHardwareAccelerated` (API 29+) or prefix heuristics (`OMX.google.` / `c2.android.` indicating software implementations on older versions).

---

## 🔄 Fallback Pipeline

```text
[Load Media]
     │
     ▼
[Probe Codec & Resolution]
     │
     ├─► Supported by Hardware? ──► [Init Hardware MediaCodec]
     │                                        │
     │                                        ├─► Success ──► [Play]
     │                                        │
     │                                        └─► CodecException / Crash
     │                                                  │
     ▼                                                  ▼
[Fallback to Software Decoder] ◄────────────────────────┘
     │
     ├─► Success ──► [Play with SW Badge & Notification]
     │
     └─► Failure ──► [Emit ErrorRecoveryCard to User]
```

---

## ⚙️ User Decoder Preferences

Users can configure decoder behavior in **Settings → Decoder & Hardware**:
1. **Auto (Default):** Prefers hardware `MediaCodec`; automatically falls back to software on error.
2. **Force Hardware:** Restricts playback strictly to SoC hardware decoders; halts if unsupported.
3. **Force Software:** Uses CPU-based software rendering for maximum compatibility.
