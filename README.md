# War Map — Annual Execution & Daily Timeblocking App

**War Map** turns the 12-month Google Sheets War Map + 30-minute daily increment workflow into a fast, native mobile app (**iOS & Android** via Kotlin Multiplatform + Compose Multiplatform) and a **Web PWA** — with **real-time 2-way Google Sheets sync**.

---

## What's Inside

- **Dashboard (`Q1–Q4`):** View an entire 3-month quarter on one screen, swipe vertically across all 4 quarters (`I–IV`), tap or long-press-drag to color-code days with your priority keys, and tap outside the tray to dismiss.
- **Month View:** Full-month bird's-eye task grid, swipe vertically between months (`JAN–DEC`), tap any day for its frosted task & objectives sheet, or swipe the top bar left/right.
- **Daily View:** `06:00–21:30` 30-minute increment log, drag Month tasks directly onto time slots, roll incomplete slots to another day, and track daily **Focus %**, **Output %**, and **Mean %**.
- **Statistics:** Interactive **Weekly**, **Monthly**, and **Yearly** multi-line charts (`Focus`, `Output`, `Mean`).
- **2-Way Google Sheets Sync:** Every color change, task, objective, and priority key syncs live between the app and your own **2027 War Map** Google Sheet.

---

## Quick Start for Testers

### 1. Try Immediately in Browser / Web PWA (Zero Install)
- **Desktop Web App (Google Sheets 12-Month Command Center):** https://warmap-web-production.up.railway.app/desktop
- **Mobile Web App / PWA (with 2-Way Google OAuth Sync):** https://warmap-web-production.up.railway.app/mobile (or `/`)
- **GitHub Pages Mirror:** https://donigofurov.github.io/warmap/v3/
- **Install on Phone as PWA:** Open in Safari (iOS) → **Share → Add to Home Screen**, or Chrome (Android) → **Menu → Install app**.

### 2. Install Native App on iPhone (No Mac or Apple Developer Account Needed)
1. Download `WarMap-unsigned.ipa` from **[GitHub Releases (`v3-latest`)](https://github.com/donigofurov/warmap/releases/tag/v3-latest)**.
2. Install it onto your iPhone over USB using **[Sideloadly](https://sideloadly.io/)** (Windows/macOS) or **SideStore / AltStore** with a free Apple ID.
3. On iPhone: **Settings → General → VPN & Device Management → Trust**, and **Settings → Privacy & Security → Developer Mode → On**.

> Full step-by-step iPhone sideloading & troubleshooting (including Windows `Anisette` / `hsc 434` fixes): see **[docs/SETUP.md](docs/SETUP.md)**.

### 3. Install Native App on Android
- **Android Studio:** Open this repository → wait for Gradle Sync → select `app` → **Run**.
- **Command Line APK:**
  ```bash
  ./gradlew :app:assembleDebug
  ```
  Output APK: `app/build/outputs/apk/debug/app-debug.apk`.

### 4. Connect Your Own 2027 War Map Google Sheet
New installs start on a clean **2027 War Map** starter workspace (`Q1–Q4`, sample priority keys, no personal data). To connect your own sheet:
1. **[Make a copy of the 2027 War Map Google Sheet Template](https://docs.google.com/spreadsheets/d/1M_1JOJSq9_0TYI3QQaebSbpPB-RMVHgLi6mugkRsDTY/copy)** to save your own copy to Google Drive.
2. In the War Map app, open **Profile (top-left monogram) → Settings → Google Sheets Sync**.
3. Tap **Continue with Google (2-Way Sync) →** and sign in.
4. Paste your copied Google Sheet URL into the input box and tap **Link**.

> Want to self-host or use Google Apps Script instead of OAuth? See **[docs/SETUP.md](docs/SETUP.md)** and [`docs/v3/apps-script.gs`](docs/v3/apps-script.gs).

---

## Repository Structure

| Path | Status | Description |
| :--- | :--- | :--- |
| `shared/` | **Current** | Kotlin Multiplatform + Compose Multiplatform UI, state, and 2-way sync client (iOS + Android) |
| `app/` | **Current** | Android application shell (`MainActivity`, deep-link OAuth handler, launcher resources) |
| `iosApp/` | **Current** | SwiftUI / XcodeGen iOS wrapper (`com.warmap.app`, `warmap://` deep-link handler) |
| `server/` | **Current** | Node/Express server for Google OAuth + 2-way Sheets API sync (`Dockerfile` for Railway) |
| `docs/v3/` | **Current** | Web / PWA app + onboarding + [`apps-script.gs`](docs/v3/apps-script.gs) |
| `.github/workflows/ios-ipa.yml` | **Current** | CI workflow building `WarMap-unsigned.ipa` and publishing to `v3-latest` |
| `docs/v1/`, `docs/v2/`, `design-prototype/` | *Archived* | Earlier HTML/UI design iterations kept for reference |
