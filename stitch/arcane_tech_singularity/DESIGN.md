---
name: Arcane-Tech Singularity
colors:
  surface: '#131313'
  surface-dim: '#131313'
  surface-bright: '#393939'
  surface-container-lowest: '#0e0e0e'
  surface-container-low: '#1c1b1b'
  surface-container: '#201f1f'
  surface-container-high: '#2a2a2a'
  surface-container-highest: '#353534'
  on-surface: '#e5e2e1'
  on-surface-variant: '#bacac5'
  inverse-surface: '#e5e2e1'
  inverse-on-surface: '#313030'
  outline: '#859490'
  outline-variant: '#3c4a46'
  surface-tint: '#3cddc7'
  primary: '#57f1db'
  on-primary: '#003731'
  primary-container: '#2dd4bf'
  on-primary-container: '#00574d'
  inverse-primary: '#006b5f'
  secondary: '#ddb7ff'
  on-secondary: '#490080'
  secondary-container: '#6f00be'
  on-secondary-container: '#d6a9ff'
  tertiary: '#ffd574'
  on-tertiary: '#3f2e00'
  tertiary-container: '#edb60f'
  on-tertiary-container: '#624900'
  error: '#ffb4ab'
  on-error: '#690005'
  error-container: '#93000a'
  on-error-container: '#ffdad6'
  primary-fixed: '#62fae3'
  primary-fixed-dim: '#3cddc7'
  on-primary-fixed: '#00201c'
  on-primary-fixed-variant: '#005047'
  secondary-fixed: '#f0dbff'
  secondary-fixed-dim: '#ddb7ff'
  on-secondary-fixed: '#2c0051'
  on-secondary-fixed-variant: '#6900b3'
  tertiary-fixed: '#ffdf9a'
  tertiary-fixed-dim: '#f7be1d'
  on-tertiary-fixed: '#251a00'
  on-tertiary-fixed-variant: '#5a4300'
  background: '#131313'
  on-background: '#e5e2e1'
  surface-variant: '#353534'
  void-black: '#0E0E0E'
  ancient-gold: '#EAB308'
  arcane-purple: '#A855F7'
  ethereal-teal: '#2DD4BF'
  wood-brown: '#3D2B1F'
  parchment: '#D4C4A8'
typography:
  headline-lg:
    fontFamily: Epilogue
    fontSize: 40px
    fontWeight: '700'
    lineHeight: 48px
    letterSpacing: -0.02em
  headline-md:
    fontFamily: Epilogue
    fontSize: 28px
    fontWeight: '600'
    lineHeight: 36px
  lore-body:
    fontFamily: Epilogue
    fontSize: 18px
    fontWeight: '400'
    lineHeight: 28px
  data-mono:
    fontFamily: Space Mono
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  label-caps:
    fontFamily: JetBrains Mono
    fontSize: 12px
    fontWeight: '700'
    lineHeight: 16px
    letterSpacing: 0.1em
  headline-lg-mobile:
    fontFamily: Epilogue
    fontSize: 30px
    fontWeight: '700'
    lineHeight: 36px
spacing:
  unit: 4px
  gutter: 16px
  margin: 24px
  rune-grid: 32px
  frame-width: 12px
---

## Brand & Style
This design system represents the "Magic Update" for the space survival codex, a stylistic collision between cold aerospace engineering and ancient eldritch wisdom. It evolves the rugged, industrial "AstroBlock" aesthetic into a "Technomancy" movement. 

The visual narrative centers on **Arcane-Industrialism**: a blend of brutalist geometric utility and ornamental mysticism. The UI should evoke the feeling of a high-tech terminal being "re-written" by magical forces. Key characteristics include:
- **Digital Occultism:** Clean, monospaced data streams overlaid on organic, textured surfaces like aged parchment or dark wood.
- **Glowing Runes:** Standard UI lines are replaced by glowing, vector-precise geometric runes and constellation paths.
- **Tactile Relic:** Interfaces feel like physical objects—heavy wood-framed tablets containing shifting cosmic nebulae and "powered" by glowing teal and purple ley-lines.

## Colors
The palette bridges the gap between deep space and magical energy. The core background is **Void Black**, providing a high-contrast canvas for vibrant magical data points. 

- **Primary (Ethereal Teal):** Used for standard "magical technology" states, active circuits, and benign data streams.
- **Secondary (Arcane Purple):** Reserved for deep lore, mystical node graphs, and high-level ethereal energy readings.
- **Tertiary (Ancient Gold):** Applied exclusively to critical warnings, "forbidden" knowledge, and decorative runic highlights on wood frames.
- **Surface Neutrals:** Deep charcoal and wood-toned browns are used for structural framing to ground the floating neon elements in a physical reality.

## Typography
The typography system uses a sharp contrast between **Epilogue** (for mystical narrative and headlines) and **Space Mono/JetBrains Mono** (for technical survival data).

- **Epilogue** is the "Lore" typeface. In its heavier weights, it feels contemporary and bold; in lighter, italicized body weights, it takes on an editorial, mystical quality.
- **Space Mono** serves as the "Technical" typeface, used for item statistics, coordinates, and engineering logs. It should always be perfectly aligned to the grid.
- All labels and metadata should use uppercase **JetBrains Mono** to maintain a sense of institutional, aerospace authority amidst the chaos of the arcane.

## Layout & Spacing
The layout follows a **Hybrid Grid** model. While structural components (buttons, sidebars) adhere to a strict 4px/8px industrial grid, the internal "canvas" areas utilize a "Ritual Alignment" system.

- **Fixed Framing:** Use thick, 12px wood-textured borders with runic carvings for primary modal containers and the main codex viewport.
- **Constellation Grid:** Replace standard background grid lines with faint, low-opacity (10%) constellation maps or interlocking ritual circles that align with interactive nodes.
- **Responsive Reflow:** On mobile, the thick decorative frames are reduced to thin 4px gold borders to maximize screen real estate, while maintaining the primary/secondary color accents.

## Elevation & Depth
Hierarchy is established through **Tonal Layering** and **Glowing Overlays** rather than traditional soft shadows.

- **Background Layers:** Dark, textured "void" backgrounds sit at the lowest level.
- **Arcane Panels:** Specific panels use a "Parchment" or "Deep Nebula" texture, framed by physical wood borders.
- **Luminescent Depth:** Active magical elements (buttons, nodes) use a "Backdrop Blur" effect with a tinted outer glow in Teal or Purple. This creates the illusion of light-emitting data floating just above a physical surface.
- **Shadows:** If shadows are used, they are sharp, "hard" shadows (100% opacity, 2px offset) to maintain the brutalist industrial feel.

## Shapes
The design system enforces a **Sharp/Angled** geometry. All containers and buttons have 0px roundedness to maintain the "AstroBlock" industrial feel.

To introduce the "Magic" element, use **Chipped or Inverted Corners**. For example, a rectangular button may have its corners "cut" at a 45-degree angle (2px - 4px chamfer) to resemble a carved rune-stone or a precision-cut energy crystal. Frames should feature ornate corner-caps with engraved circular runes.

## Components

### Arcane Buttons
Buttons are solid Void Black with a 2px sharp border. The border glows with a **Primary Teal** inner shadow. On hover, the border changes to **Secondary Purple** and a faint runic symbol appears behind the text.

### Node Graphs (Magic Maps)
The primary navigational tool for the codex. Circular icons (representing items or spells) are connected by thin, glowing "ley-lines." Lines use the **Secondary Purple** for locked paths and **Primary Teal** for unlocked paths.

### Lore Cards
Cards utilize a "Parchment" background texture (#D4C4A8) with dark text. The frame is a heavy wood texture with **Ancient Gold** runic inlays at the corners. Lore text is displayed in *Epilogue Italic*.

### Input Fields
Technical inputs remain "AstroBlock" style: sharp corners, dark background, and a Teal block cursor (`█`). The field's label is always in gold **JetBrains Mono** to indicate it is a critical system interaction.

### Ritual Progress Bars
Instead of a smooth fill, progress is tracked by a series of illuminating runes. As a process completes, runes light up sequentially from left to right in **Primary Teal**.