# warmap. — Android App (Kotlin + Jetpack Compose)

> ### [▶ Click Here to Try the Live Interactive Mobile Prototype](https://donigofurov.github.io/warmap/)
> *(Works directly in any desktop or mobile browser — swipe edges, hold-and-swipe Dashboard days to color, double-tap into Daily 30m increments, drag Month tasks onto time slots, and explore Weekly/Monthly/Yearly Statistics.)*

### Design History (Frozen Versions)
| Version | Status | Live Interactive Link | Source File |
| :--- | :--- | :--- | :--- |
| **Design v2** | Latest (Roman/Greek Parchment + Intro) | https://donigofurov.github.io/warmap/v2/ | [`design-prototype/warmap_design_v2.html`](design-prototype/warmap_design_v2.html) |
| **Design v1** | Frozen (Original) | https://donigofurov.github.io/warmap/v1/ | [`design-prototype/warmap_design_v1.html`](design-prototype/warmap_design_v1.html) |

Mobile-first **War Map** execution & annual planning app built in **Kotlin** and **Jetpack Compose**, inspired by the Sam Ovens & Charlie Morgan War Map + 30-minute daily increment workflow.

## Open & Preview the UI in Google Android Studio

1. Open **Android Studio** -> **File -> Open** (or **Get from VCS** with this GitHub repo URL) and select this project root.
2. Wait for Gradle Sync to finish.
3. Open [`app/src/main/java/com/warmap/app/ui/previews/WarMapDesignPreviews.kt`](app/src/main/java/com/warmap/app/ui/previews/WarMapDesignPreviews.kt) and switch to **Split** or **Design** view in the top-right editor bar to view all **8 live Compose `@Preview` screens** side-by-side:
   - **1. Dashboard (Dark)** & **2. Dashboard (Light)** — `Q1–Q4` grids (`1 Day = 1 Priority Color`), iPhone Photos hold-and-swipe multi-day range selection, inline `+ Add Task` custom color creator, and double-tap day -> `Daily`.
   - **3. Month (Full Grid)** & **4. Month (Tasks Drawer Peek)** — Sam Ovens' automatic solid Yellow `Today` highlight (only on `Month`), Spotify-style rounded swipeable Month bar with `‹ / ›` edge buttons, and 3-state (`Hidden / Peek / Fullscreen`) bottom sheet.
   - **5. Daily (`DEC 16 ★`)** — Charlie Morgan's `06:00–21:30` 30-minute increment paper, press-hold & drag Month task chips straight onto `30m` slots, contextual select-to-roll bar, and dead-centered tap-to-type numeric `FOCUS %`, `OUTPUT %`, and `MEAN %`.
   - **6. Left Slide-Over Panel** — Bespoke `warmap.` operator identity card (`AG` squircle monogram, Today's priority focus, `Day X/365` year progress bar) + tactile `Statistics` & `Settings` cards.
   - **7. Statistics** — Long-term `Weekly` · `Monthly` · `Yearly` interactive Canvas multi-line chart (`Mean`, `Focus`, `Output`).
   - **8. Settings** — Seasonal astronomical **Sunrise & Sunset `Auto` Appearance** (`Auto / Light / Dark`), editable `Priority Keys`, and **Pure On-Device Kotlin 2-Way Google Sheets Sync** (`0` LLM tokens, `$0/mo` backend).

## Reference Interactive HTML Prototype

The complete interactive HTML design spec is also included at [`design-prototype/warmap_true_design.html`](design-prototype/warmap_true_design.html).
