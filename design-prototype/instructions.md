# War Map — Next Intro & App Interface Design Instructions (Design v3+)

> **Scope:** Guidelines for the next intro and app interface design (**Design v3+**). Keep frozen **Design v1** (`docs/v1/`) and **Design v2** (`docs/v2/`) intact.

# UI/UX & Visual Design Guidelines: Mixed-Media Documentary Collage

## Core Aesthetic
Design the war map app using a **mixed-media documentary collage** aesthetic (inspired by editorial cartography, archival war dossiers, and 2.5D parallax documentaries). Avoid sterile, modern flat vector UI, neon sci-fi colors, and standard rounded glassmorphism cards. Everything should look tactile, printed, stamped, and physically layered on a war-room table.

## 1. Color Palette
- **Parchment / Landmass:** `#EAE3D2` (primary light surface / map land)
- **Aged Paper / Dossier Card:** `#F4EFE2` (secondary surface for panels/modals)
- **Desaturated Slate Ocean:** `#5A6E7A` (map water / dark contrast areas)
- **Ink / Charcoal:** `#1E1D1A` (primary typography, borders, hand-drawn lines)
- **Sepia Muted:** `#6B5E4C` (secondary text, grid lines, metadata)
- **Tactical Red / Stamp:** `#A8322D` (hostile fronts, X marks, wax stamps, urgent badges)
- **Highlighter Yellow:** `#F4D03F` (dates, key location callouts, active highlights; apply at ~70% opacity with multiply blend)

## 2. Typography
- **Display / Theater Headlines:** Classic editorial serif (`Playfair Display` or `Merriweather`), bold or italic for historical gravitas.
- **Metadata / Dates / Logs:** Typewriter monospace (`Special Elite` or `Courier Prime`) for coordinates, timestamps, casualty counts, and stamped labels.
- **Body Copy:** Clean readable serif or slightly textured sans-serif with generous line height.

## 3. Textures & Surface Treatment
- **Global Paper Grain Overlay:** Maintain a non-interactive (`pointer-events: none`) full-screen subtle noise/paper-grain texture layered over the map and UI with a multiply blend mode so vector shapes appear printed on paper.
- **Vignette:** Apply a soft, dark-sepia radial vignette around the viewport edges to draw focus to the active map theater.
- **Edges & Shadows:** Replace standard smooth drop shadows with tight, slightly offset contact shadows (`2px–4px`, dark charcoal at 20–30% opacity) so cards and cutouts feel like physical paper resting on top of the map.
- **Torn / Cutout Borders:** Where appropriate for dossier panels or photo cards, use jagged/torn-paper masks, subtle border rotations (`-1deg` to `1deg`), and masking-tape accents at the corners.

## 4. Map & Tactical Annotations
- **Cartography:** Style the base map with muted parchment land, slate-blue water, subtle lat/long grid lines, and crisp dark coastlines.
- **Hand-Drawn Paths & Arrows:** Render troop movements, supply lines, and frontlines as slightly roughened/jittered ink paths rather than rigid geometric lines. Animate new routes drawing onto the map sequentially (stroke reveal).
- **Markers & Callouts:** Use stamped circles, bold hand-drawn `X` marks, and pinned archival photo cutouts instead of default map pins.
- **Highlighter Swipes:** Highlight key dates, city names, or active filters with an animated horizontal yellow marker swipe behind the text.

## 5. Components & Interaction
- **Dossier Cards (Modals/Drawers):** Present battle details, timelines, and unit info as index-card dossiers with halftone/grayscale historical imagery, stamped status badges (`CONTESTED`, `CAPTURED`, `ACTIVE`), and ruled-line or grid-paper backgrounds.
- **Motion & Depth:** Use deliberate, slightly stepped or eased documentary-style camera pans. Combine map zoom/tilt with subtle parallax movement on floating photo cutouts and UI labels so the map feels 2.5D.
- **Do Not:** Use neon glows, pure `#FFFFFF` or `#000000`, pill-shaped modern SaaS buttons, or default OS alert modals.
