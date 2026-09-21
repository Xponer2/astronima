---
name: AstroBlock Engineering Codex
colors:
  surface: '#131313'
  surface-dim: '#131313'
  surface-bright: '#393939'
  surface-container-lowest: '#0e0e0e'
  surface-container-low: '#1b1b1c'
  surface-container: '#202020'
  surface-container-high: '#2a2a2a'
  surface-container-highest: '#353535'
  on-surface: '#e5e2e1'
  on-surface-variant: '#b9cacb'
  inverse-surface: '#e5e2e1'
  inverse-on-surface: '#303030'
  outline: '#849495'
  outline-variant: '#3b494b'
  surface-tint: '#00dbe9'
  primary: '#dbfcff'
  on-primary: '#00363a'
  primary-container: '#00f0ff'
  on-primary-container: '#006970'
  inverse-primary: '#006970'
  secondary: '#ffcb8d'
  on-secondary: '#462a00'
  secondary-container: '#ffa504'
  on-secondary-container: '#684100'
  tertiary: '#f8f5f5'
  on-tertiary: '#303030'
  tertiary-container: '#dbd9d8'
  on-tertiary-container: '#5f5e5e'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#7df4ff'
  primary-fixed-dim: '#00dbe9'
  on-primary-fixed: '#002022'
  on-primary-fixed-variant: '#004f54'
  secondary-fixed: '#ffddb7'
  secondary-fixed-dim: '#ffb95c'
  on-secondary-fixed: '#2a1700'
  on-secondary-fixed-variant: '#653e00'
  tertiary-fixed: '#e4e2e1'
  tertiary-fixed-dim: '#c8c6c6'
  on-tertiary-fixed: '#1b1c1c'
  on-tertiary-fixed-variant: '#474747'
  background: '#131313'
  on-background: '#e5e2e1'
  surface-variant: '#353535'
typography:
  headline-lg:
    fontFamily: Space Mono
    fontSize: 32px
    fontWeight: '700'
    lineHeight: '1.2'
  headline-md:
    fontFamily: Space Mono
    fontSize: 24px
    fontWeight: '700'
    lineHeight: '1.2'
  body-lg:
    fontFamily: JetBrains Mono
    fontSize: 16px
    fontWeight: '400'
    lineHeight: '1.5'
  body-md:
    fontFamily: JetBrains Mono
    fontSize: 14px
    fontWeight: '400'
    lineHeight: '1.5'
  label-caps:
    fontFamily: JetBrains Mono
    fontSize: 12px
    fontWeight: '700'
    lineHeight: '1'
    letterSpacing: 1px
  mono-data:
    fontFamily: JetBrains Mono
    fontSize: 13px
    fontWeight: '500'
    lineHeight: '1'
spacing:
  pixel-unit: 4px
  gutter: 16px
  margin: 24px
  slot-size: 64px
---

## Brand & Style
This design system implements a "Blocky Sci-Fi" aesthetic, merging the structural charm of voxel-based sandboxes with the rigid utility of aerospace engineering software. The interface is intentionally low-fidelity in its geometry but high-fidelity in its data presentation.

The design movement is a hybrid of **Brutalism** and **Tactile Pixel-Art**. It rejects curves and organic shapes in favor of 90-degree angles and "stepped" borders that mimic the resolution of a pixel. The emotional response should be one of "rugged reliability"—tools that look like they were built to survive a digital vacuum.

## Colors
The palette is rooted in high-contrast utility. The core background uses a deep charcoal (#1E1E1E), while interactive panels utilize a lighter gray (#333333). 

The "Tactile Pixel" effect is achieved through a specific border logic: 
- **Light Source:** High-contrast 2px borders using `border_light_hex` on the Top and Left edges.
- **Shadow:** 2px borders using `border_dark_hex` on the Bottom and Right edges.

**Neon Cyan** is reserved strictly for active states, data streams, and "powered-on" components. **Warning Orange** is used exclusively for structural integrity alerts and critical energy failures.

## Typography
Typography follows a strict monospaced grid. **Space Mono** provides the "blocky" display personality required for headings, mirroring the chunky letterforms of a retro game UI. For technical documentation and dense CAD data, **JetBrains Mono** is utilized for its superior legibility and "developer-tool" feel.

All headings should be treated with uppercase styling to reinforce the authoritative, industrial nature of the codex.

## Layout & Spacing
The layout is governed by a **pixel-aligned grid**. All dimensions and offsets must be multiples of 4px. 

The primary layout structure consists of a fixed sidebar (160px - 240px) composed of "Inventory Slots" (64x64px squares) and a fluid main viewport for CAD rendering. 

**Grid Overlay:** The background should feature a subtle 32px repeating grid texture using `#252525` lines to aid in visual alignment and reinforce the "built on a grid" Minecraft philosophy.

## Elevation & Depth
Depth in this design system is conveyed through **Inset and Outset Bevels** rather than shadows.

- **Outset (Buttons, Tabs):** 2px Light border (Top/Left), 2px Dark border (Bottom/Right).
- **Inset (Input fields, Slots, Sunken Panels):** 2px Dark border (Top/Left), 2px Light border (Bottom/Right).

Avoid all soft blurs, gradients, and transparency. Every layer is 100% opaque to maintain the "solid block" feel. Stacked panels simply increase the contrast of their borders rather than casting shadows.

## Shapes
A "Radius Zero" policy is strictly enforced. There are no rounded corners in this design system. 

To create visual interest without curves, use "Chipped Corners" for decorative elements (a 4px x 4px square removed from the corner of a container) to mimic low-resolution diagonal lines.

## Components

### Buttons & Interactive Tabs
Buttons use the **Outset Bevel** style. On `:hover`, the background color lightens by 10%. On `:active`, the bevel flips to an **Inset** style and the entire content shifts 2px down and 2px right to simulate physical depression.

### Inventory Slots (Sidebar)
Used for tool selection and component browsing. These are 64px x 64px squares with a deep `#151515` background and an Inset bevel. Active slots are outlined with a 2px Neon Cyan glow (sharp, no blur).

### Input Fields
Technical data inputs use a dark, sunken background. Text is always Neon Cyan to signify it is "active data." The cursor is a solid block (`_`) rather than a thin line.

### Progress Bars (Oxygen/Energy)
Progress bars are "chunked." Instead of a smooth fill, the bar is divided into discrete vertical segments (voxels). As the value decreases, segments disappear entirely rather than shrinking smoothly.

### Pixel-Art Icons
All icons must be created on a 16x16 or 32x32 grid. Lines must be at least 2px thick. Use Neon Cyan for functional icons and Warning Orange for hazard icons.