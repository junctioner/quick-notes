---
name: Serene Note Canvas
colors:
  surface: '#f9f9f7'
  surface-dim: '#dadad8'
  surface-bright: '#f9f9f7'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#f4f4f2'
  surface-container: '#eeeeec'
  surface-container-high: '#e8e8e6'
  surface-container-highest: '#e2e3e1'
  on-surface: '#1a1c1b'
  on-surface-variant: '#434750'
  inverse-surface: '#2f3130'
  inverse-on-surface: '#f1f1ef'
  outline: '#737781'
  outline-variant: '#c3c6d1'
  surface-tint: '#385e9a'
  primary: '#355c98'
  on-primary: '#ffffff'
  primary-container: '#4f75b2'
  on-primary-container: '#fefcff'
  inverse-primary: '#aac7ff'
  secondary: '#665e42'
  on-secondary: '#ffffff'
  secondary-container: '#ecdfbc'
  on-secondary-container: '#6b6246'
  tertiary: '#505f57'
  on-tertiary: '#ffffff'
  tertiary-container: '#68786f'
  on-tertiary-container: '#f5fff7'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#d6e3ff'
  primary-fixed-dim: '#aac7ff'
  on-primary-fixed: '#001b3e'
  on-primary-fixed-variant: '#1b4681'
  secondary-fixed: '#eee2bf'
  secondary-fixed-dim: '#d2c6a4'
  on-secondary-fixed: '#211b06'
  on-secondary-fixed-variant: '#4e462c'
  tertiary-fixed: '#d6e7dc'
  tertiary-fixed-dim: '#bacac0'
  on-tertiary-fixed: '#101e18'
  on-tertiary-fixed-variant: '#3b4a42'
  background: '#f9f9f7'
  on-background: '#1a1c1b'
  surface-variant: '#e2e3e1'
typography:
  headline-lg:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 32px
    fontWeight: '600'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-lg-mobile:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 26px
    fontWeight: '600'
    lineHeight: 34px
    letterSpacing: -0.01em
  headline-md:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 22px
    fontWeight: '600'
    lineHeight: 30px
  headline-sm:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 18px
    fontWeight: '600'
    lineHeight: 26px
  body-lg:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 17px
    fontWeight: '400'
    lineHeight: 26px
  body-md:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 15px
    fontWeight: '400'
    lineHeight: 24px
  body-sm:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
  label-md:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 12px
    fontWeight: '500'
    lineHeight: 16px
    letterSpacing: 0.02em
  label-sm:
    fontFamily: Noto Sans, PingFang SC, HarmonyOS Sans, system-ui, sans-serif
    fontSize: 11px
    fontWeight: '500'
    lineHeight: 14px
    letterSpacing: 0.03em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 0.75rem
  gutter-sm: 0.5rem
  margin: 1rem
  margin-lg: 1.5rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 1rem
  space-lg: 1.5rem
  space-xl: 2rem
---

## Brand & Style

This design system is tailored for an effortless, mindful Android note-taking experience that reduces cognitive friction. It fuses Google Keep's intuitive tactile accessibility with UpNote's quiet, focused editorial warmth.

### Emotional Target & Aesthetic
- **Atmosphere:** Warm, serene, clutter-free, and grounding. Writing should feel as organic as jotting thoughts on uncoated cream paper.
- **Design Philosophy:** Soft modernism. Heavy visual weight is discarded in favor of generous breathing room, muted pastel tags, and tactile micro-elevations.
- **Target Persona:** Mobile thinkers, daily visual organizers, journalers, and students who require immediate capture speed without interface distraction.

## Colors

The palette revolves around warm, paper-inspired neutrals paired with low-saturation pastel tints that differentiate note categories without visual alarm.

### Functional Palette
- **Canvas Base (`#FAFAF8`):** Off-white base layer that softens display glare during extended writing sessions.
- **Surface Crisp (`#FFFFFF`):** High-priority or default note card surface, providing subtle contrast against the off-white canvas.
- **Text & Emphasis:**
  - Primary Content: `#252525` (soft soot black, high contrast yet softer than `#000000`).
  - Muted Metadata & Timestamp: `#858585`.
  - Hairline Structural Borders: `#EEEEEC`.
- **Primary Interactive Accent (`#6489C8`):** Serene slate blue applied to the floating action button (FAB), active tab indicators, text selection handles, and active checkmarks.

### Contextual Pastel Note Surfaces
- **Warm Cream Yellow (`#FFF2CE`):** Ideas, quick tasks, daily highlights.
- **Soft Air Blue (`#E2F0FF`):** Deep work, references, reading extracts.
- **Mint Sage Green (`#E2F3E8`):** Health, mindfulness, personal finances.
- **Blush Pink (`#FCE8EB`):** Reminders, urgent personal notes, creative reflections.

## Typography

Typography prioritizes bilingual legibility (Simplified Chinese & Latin characters). The system relies on native Android and Chinese sans-serif engines (`PingFang SC`, `Noto Sans SC`, and `HarmonyOS Sans`) for native rendering fidelity.

- **Scale Rationale:** Line heights are deliberately relaxed (1.5x–1.6x for body text) to ease long-form reading on mobile viewports.
- **Weight Restraint:** Limit weights to 400 (regular reading), 500 (chips and metadata), and 600 (headers and card titles). Avoid heavy 700+ weights to preserve the airy, delicate posture.

## Layout & Spacing

The layout is optimized for single-thumb mobile ergonomics with smooth transition into dual-column staggered grids.

### Grid & Viewport Transitions
- **Compact Mobile (<600dp):** Fluid staggered masonry or single-column feed. Margin defaults to `margin` (`1rem` / `16px`), and card separation gutter uses `gutter` (`0.75rem` / `12px`).
- **Foldables & Tablets (>=600dp):** Dynamic 2 to 3-column masonry with outer canvas margin extending to `margin-lg` (`1.5rem` / `24px`).

### Vertical Rhythm & Edge Insets
- **Bottom Navigation / Action Bar Safe Area:** Minimum bottom clearance of `4.5rem` (72px) to accommodate the floating action bar and system navigation pill.
- **Card Interior Padding:** Uses `space-md` (`16px`) for standard cards; checklists expand horizontally with `space-sm` icon margins to maximize entry area.

## Elevation & Depth

Visual hierarchy relies on low-contrast surface tints and ultra-soft, warm-tinted ambient shadows rather than harsh drop-shadows.

### Elevation Levels
- **Level 0 (Canvas):** `#FAFAF8` base canvas. Completely flat.
- **Level 1 (Resting Note Cards):** Base `#FFFFFF` or pastel tints with a faint hairline border (`1px solid #EEEEEC`) combined with an ambient blur:
  - `box-shadow: 0 2px 8px -2px rgba(37, 37, 37, 0.04), 0 1px 3px rgba(37, 37, 37, 0.02)`.
- **Level 2 (Active Drag / Search Dock / Floating Modal):**
  - `box-shadow: 0 8px 24px -4px rgba(100, 137, 200, 0.12), 0 2px 6px -1px rgba(37, 37, 37, 0.04)`.
- **Level 3 (Primary Action Button / Bottom Sheet):**
  - Slate blue accent FAB elevated with `0 6px 16px 0 rgba(100, 137, 200, 0.35)`.

## Shapes

The design system adopts a welcoming, organic corner treatment aligned with modern Material 3 fluid surfaces.

- **Note Cards & Modal Surfaces:** `rounded-lg` (`1rem` / `16px`) for compact cards, scaling to `rounded-xl` (`1.5rem` / `24px`) for full-view modal sheets and expanded editor panels.
- **Search Header Bar:** Fully pill-shaped (`rounded-full` / `9999px`) to create an approachable search and filter field.
- **Action Buttons & Chips:** `0.5rem` to `0.75rem` for tags; fully circular for single-action icon buttons and FABs.

## Components

### 1. Note Card
- **Structure:** Dynamic vertical card with title (`headline-sm`, `#252525`), optional snippet or checklist lines (`body-md`, `#252525`), and a footer containing tags and timestamp (`label-sm`, `#858585`).
- **Surfaces:** Defaults to `#FFFFFF`. Users can toggle among the 4 pastel options. Border is always a hairline `1px solid #EEEEEC` for white cards, while pastel cards eliminate the border for a pure color-block appearance.
- **Corner Radius:** `16px`. Padding is `16px`.

### 2. Search & Command Bar
- **Style:** Pill-shaped (`9999px`) floating container atop the note list.
- **Background:** `#FFFFFF` with Level 1 elevation.
- **Left Icon:** Thin line navigation/menu icon (`#858585`).
- **Placeholder:** "搜索笔记与标签..." in `#858585`.
- **Right Profile / View Switcher:** Subtle icon toggle between 1-column list and 2-column masonry.

### 3. Floating Action Button (FAB)
- **Position:** Bottom-right, `16px` above navigation safe area.
- **Visuals:** `56px × 56px`, pill/circle radius, filled with `#6489C8`.
- **Icon:** Pure white (`#FFFFFF`) thin-line 2px stroke plus icon.
- **Interaction:** Scales down slightly (`scale(0.94)`) on touch with Level 3 elevation.

### 4. Checklist & Task Items
- **Checkbox:** `20px × 20px`, `6px` corner radius.
- **States:**
  - Unchecked: `1.5px solid #858585` on transparent background.
  - Checked: `#6489C8` fill with a white check glyph; task text transitions to `#858585` with a strikethrough.

### 5. Category Chips & Tag Selectors
- **Geometry:** Height of `32px`, corner radius `16px`, padding `0 12px`.
- **Resting:** `#FFFFFF` background, `1px solid #EEEEEC`, text `#858585`.
- **Selected:** `#E2F0FF` background, borderless, text `#6489C8` with weight `500`.

### 6. Editor Bottom Utility Bar
- **Context:** Bottom-anchored inside note detail view.
- **Background:** `#FAFAF8` with a subtle top border `#EEEEEC`.
- **Tools:** Color palette picker, checklist converter, audio note, image attachment, and character count indicator formatted in `label-sm`.