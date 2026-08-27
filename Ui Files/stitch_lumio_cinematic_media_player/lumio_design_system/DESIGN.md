---
name: Lumio Design System
colors:
  surface: '#10131a'
  surface-dim: '#10131a'
  surface-bright: '#363941'
  surface-container-lowest: '#0b0e15'
  surface-container-low: '#181c23'
  surface-container: '#1d2027'
  surface-container-high: '#272a31'
  surface-container-highest: '#32353c'
  on-surface: '#e0e2ec'
  on-surface-variant: '#c1c6d6'
  inverse-surface: '#e0e2ec'
  inverse-on-surface: '#2d3038'
  outline: '#8b919f'
  outline-variant: '#414754'
  surface-tint: '#acc7ff'
  primary: '#acc7ff'
  on-primary: '#002f67'
  primary-container: '#468fff'
  on-primary-container: '#00285a'
  inverse-primary: '#005cbd'
  secondary: '#c8c6c5'
  on-secondary: '#313030'
  secondary-container: '#474746'
  on-secondary-container: '#b7b5b4'
  tertiary: '#ffb784'
  on-tertiary: '#502500'
  tertiary-container: '#df7306'
  on-tertiary-container: '#451f00'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#d7e2ff'
  primary-fixed-dim: '#acc7ff'
  on-primary-fixed: '#001a40'
  on-primary-fixed-variant: '#004591'
  secondary-fixed: '#e5e2e1'
  secondary-fixed-dim: '#c8c6c5'
  on-secondary-fixed: '#1c1b1b'
  on-secondary-fixed-variant: '#474746'
  tertiary-fixed: '#ffdcc6'
  tertiary-fixed-dim: '#ffb784'
  on-tertiary-fixed: '#301400'
  on-tertiary-fixed-variant: '#713700'
  background: '#10131a'
  on-background: '#e0e2ec'
  surface-variant: '#32353c'
typography:
  display-lg:
    fontFamily: Inter
    fontSize: 44px
    fontWeight: '700'
    lineHeight: 52px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Inter
    fontSize: 32px
    fontWeight: '600'
    lineHeight: 40px
  headline-md:
    fontFamily: Inter
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
  title-lg:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: '500'
    lineHeight: 28px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  label-sm:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
    letterSpacing: 0.05em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  margin-mobile: 16px
  margin-tablet: 24px
  gutter: 12px
  touch-target-min: 48px
  rail-padding-bottom: 32px
---

## Brand & Style

The design system is engineered for **Lumio**, a high-performance local media player that prioritizes speed, privacy, and technical excellence. The brand personality is **Immersive, Precise, and Cinematic**, moving away from the cluttered layouts of streaming services to focus on the user's personal library.

The visual style follows a **Corporate / Modern** approach with a cinematic twist. It leverages deep levels of dark-mode surfaces to create a "theater-dark" environment where content is the sole protagonist. The aesthetic is strictly utilitarian yet premium, using high-quality typography and intentional whitespace to evoke the feeling of a professional post-production suite. No social features or algorithm-driven patterns are present; the interface remains a quiet, powerful tool for the media purist.

## Colors

The palette is optimized for low-light environments and OLED displays. 

- **Primary (Lumio Blue):** Used sparingly for interactive highlights, progress tracking, and active navigation states. It provides a technical "glow" against the dark backdrop.
- **Backgrounds:** The default state uses a near-black (#0C0C0C) to maintain depth without losing detail in the shadows. A "True Black" mode (#000000) is supported for maximum power efficiency and infinite contrast on compatible screens.
- **Surfaces:** Charcoal (#1A1A1A) is used for containers, cards, and bottom sheets to create a clear visual hierarchy through tonal separation.
- **Status & Feedback:** Functional colors for success, warning, and error follow standard Material 3 specifications but are desaturated to maintain the cinematic mood.

## Typography

This design system uses a systematic sans-serif stack focused on extreme legibility. 

- **Hero Titles:** Use `display-lg` with tight letter spacing for a cinematic, impactful presence on landing screens and movie details.
- **Section Headers:** `headline-md` provides clear structural breaks between content rails.
- **Metadata:** All secondary information (file size, resolution, duration) must use `label-sm` in muted gray (#888888) to ensure the primary title remains the focal point.
- **Responsive Scaling:** On mobile devices, `display-lg` should scale down to `headline-lg` (32px) to prevent awkward line breaks while maintaining the bold visual weight.

## Layout & Spacing

The layout follows a fluid grid logic based on Material 3 principles, optimized for media-heavy interfaces.

- **Content Rails:** Media is organized in horizontal scrolling rails with a 12px gutter. Each rail should have 32px of bottom padding to separate categories.
- **Safe Areas:** A minimum 16px side margin is maintained on mobile, expanding to 24px on tablets. 
- **Touch Targets:** All interactive elements, including playback controls and list items, must adhere to a minimum 48x48dp hit area to ensure ease of use during mobile operation.
- **Edge-to-Edge:** Visual assets, especially in the fullscreen player and detail views, should bleed behind the status bar and navigation bar using translucent overlays for a fully immersive feel.

## Elevation & Depth

Hierarchy is achieved through **Tonal Layering** rather than traditional shadows. This ensures the dark theme remains crisp and avoids "muddy" gray blurs.

- **Level 0 (Background):** #0C0C0C - The base canvas.
- **Level 1 (Cards/Rails):** #1A1A1A - Subtle lift for interactive content containers.
- **Level 2 (Dialogs/Bottom Sheets):** #242424 - High-contrast surfaces for modal interactions.
- **Overlays:** Fullscreen player controls use a 40% black gradient overlay at the top and bottom of the screen to ensure white iconography remains legible over varied video content.
- **Blur:** Backdrop blurs (15px - 20px radius) are used exclusively on navigation bars and bottom sheets to maintain context of the media behind the UI.

## Shapes

The design system utilizes a **Rounded** (8px) corner strategy to balance technical precision with modern mobile aesthetics.

- **Media Cards:** 8px (0.5rem) radius for poster and 16:9 thumbnails.
- **Buttons & Inputs:** 8px radius to maintain a consistent language across the UI.
- **Large Containers:** Bottom sheets and expanded card views use a 16px (1rem) top radius to soften the transition from the screen edges.
- **Indicators:** Progress bars and active state pills use fully rounded (pill-shaped) caps to differentiate them from structural containers.

## Components

- **Media Cards:** Supported in 16:9 (Episodes/Videos) and 2:3 (Movies) aspect ratios. They feature "Ghost" metadata overlays that appear only on focus or as a small sub-label.
- **Buttons:** Primary buttons use a solid 'Lumio Blue' fill with white text. Secondary buttons use an outlined style with #1A1A1A borders.
- **Fullscreen Player:** A technical interface featuring a thin, 2px progress bar. Iconography is minimal (24dp) and centered on playback logic.
- **Technical Bottom Sheets:** Used for file metadata, codec info, and subtitle selection. They feature high-density lists with `body-md` text and `label-sm` secondary info.
- **Chips:** Used for genre tags or file formats (4K, HDR, HEVC). These are non-intrusive, using a #1A1A1A background and muted gray text.
- **Lists:** High-density vertical lists for file browsing, featuring 40dp folder/file icons and right-aligned chevron or "more" actions.