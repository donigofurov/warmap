# War Map — Annual Execution & Daily Timeblocking Suite

**War Map** transforms the 12-month Google Sheets War Map + 30-minute daily increment workflow into a fast, cross-platform suite: a **Google-Sheets-style Desktop Web App**, a **Native iOS & Android App** (Kotlin Multiplatform + Compose Multiplatform), and a **compiled Rust (`axum`) sync backend** on Railway — all connected via **real-time 2-way Google Sheets sync**.

| App | Live Link / Download |
| :--- | :--- |
| **Desktop Web App** *(12-Month Sheet Command Center)* | https://warmap-web-production.up.railway.app/desktop |
| **Mobile Web App / PWA** | https://warmap-web-production.up.railway.app/mobile |
| **iPhone Native App (`.ipa`)** *(no Apple Dev account needed)* | [GitHub Releases (`v3-latest`)](https://github.com/donigofurov/warmap/releases/tag/v3-latest) |
| **2027 War Map Google Sheet Template** | [Make a 1-Click Copy in Google Drive](https://docs.google.com/spreadsheets/d/1M_1JOJSq9_0TYI3QQaebSbpPB-RMVHgLi6mugkRsDTY/copy) |

---

## Visual Tour

### Desktop Command Center (`/desktop`)
All 4 quarters (`Q1–Q4`), inline editable **Quarter Goals (`A:C`)**, all **12 months (`JAN–DEC`)**, **Priority Keys (`Z:AA`)**, non-blocking month hover previews, and Google-Sheets-style bottom tabs — fitted cleanly on a laptop screen.

![War Map Desktop Dashboard](docs/screenshots/desktop-dashboard.png)

Double-click any date on the Dashboard to jump straight into its **priority-colored 30-Minute Execution Log (`06:00 – 21:30`)**:

![War Map Desktop Daily](docs/screenshots/desktop-daily.png)

### Mobile App (iOS & Android KMP + `/mobile` PWA)
Zero-scroll 3-month quarters with vertical quarter swiping (`I–IV`), tap/long-press-drag day coloring, frosted Month task sheets, and a press-and-scrub Liquid Glass bottom dock.

<p align="center">
  <img src="docs/screenshots/mobile-dashboard.png" alt="War Map Mobile Dashboard" width="320" />
</p>

---

## Tech Stack & Architecture

```text
┌───────────────────────────────────────────────────────────────────────┐
│  Clients                                                              │
│  ├─ Desktop Web App   (docs/v3/desktop.html)  → /desktop              │
│  ├─ Mobile Web PWA    (docs/v3/index.html)    → /mobile & /           │
│  └─ Native iOS / Android (shared/ + app/ + iosApp/)                   │
│       Kotlin Multiplatform 2.2 · Compose Multiplatform 1.8 · Ktor 3   │
└───────────────────────────────┬───────────────────────────────────────┘
                                │ HTTPS (Cookie / Mobile Bearer OAuth)
                                ▼
┌───────────────────────────────────────────────────────────────────────┐
│  Rust Backend (server-rs/) — Deployed on Railway (Multi-stage Alpine) │
│  ├─ Axum 0.7 + Tokio async runtime (single compiled binary)           │
│  ├─ Reqwest (rustls-tls) → Google Sheets API v4 (1-RTT batch read)    │
│  ├─ Per-sheet tokio::sync::Mutex write lock (zero race conditions)    │
│  └─ AES-256-GCM stateless encrypted sessions (survives redeploys)     │
└───────────────────────────────┬───────────────────────────────────────┘
                                │ OAuth 2.0 (auto token refresh)
                                ▼
┌───────────────────────────────────────────────────────────────────────┐
│  Your 2027 War Map Google Sheet (Dashboard A1:AA31 + JAN..DEC A1:N52) │
└───────────────────────────────────────────────────────────────────────┘
```

### Why This Stack?
- **Rust (`server-rs/`):** Tiny Alpine container image, sub-millisecond routing, automatic OAuth access-token refresh, AES-256-GCM encrypted sessions (`aes-gcm` + `sha2`), and per-sheet async write locks so rapid clicks never collide on Google Sheets.
  - [`server-rs/src/main.rs`](server-rs/src/main.rs) — Axum router, `/desktop` & `/mobile` static routing, `/api/health`.
  - [`server-rs/src/auth.rs`](server-rs/src/auth.rs) — Google OAuth 2.0 flow (`web`, `desktop`, and `mobile` → `warmap://auth` deep link) + AES-256-GCM session sealing.
  - [`server-rs/src/sheets.rs`](server-rs/src/sheets.rs) — Single-call `spreadsheets.get` reader (Dashboard keys, colored days, `Q1–Q4` goals, and all 12 monthly tabs) + serialized `POST /api/sheet/write` handler.
- **Kotlin Multiplatform (`shared/`, `app/`, `iosApp/`):** 100% shared Compose UI, state machine with write-barrier sync protection (`WarMapState.kt`), and Ktor client (`WarMapSyncClient.kt`) compiled to Android APK and unsigned iOS `.ipa` via [`.github/workflows/ios-ipa.yml`](.github/workflows/ios-ipa.yml).

---

## Copy-Paste Coding Agent Prompt (Set Up & Deploy Your Own)

Clone this repo, open it in your AI coding agent (**Antigravity, Cursor, Claude Code, Codex, or Windsurf**), and paste the prompt below to have your agent automatically set up your own iPhone app, Android app, or self-hosted Railway web app:

```text
I just cloned the War Map repository (Rust Axum backend in server-rs/, Desktop & Mobile web apps in docs/v3/, and Kotlin Multiplatform iOS/Android app in shared/, app/, iosApp/).

Help me set up and run my own War Map for 2027. First ask me which option(s) I want:
1. Quickest (Use Live Web App): Help me copy the 2027 War Map Google Sheet template (https://docs.google.com/spreadsheets/d/1M_1JOJSq9_0TYI3QQaebSbpPB-RMVHgLi6mugkRsDTY/copy) and link it in /desktop or /mobile.
2. Self-Host My Own Rust Backend on Railway: Walk me through creating Google Cloud OAuth credentials (GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET, SESSION_SECRET), deploying Dockerfile to Railway, and verifying /api/health returns {"runtime":"rust","ok":true}.
3. Install Native iPhone App (No Apple Developer Account): Download the latest WarMap-unsigned.ipa from GitHub Releases (tag v3-latest) — or point RAILWAY_BASE_URL in shared/src/commonMain/kotlin/com/warmap/shared/sync/WarMapSyncClient.kt to my own Railway URL and trigger .github/workflows/ios-ipa.yml — then guide me through sideloading it onto my iPhone with Sideloadly (Anisette: Remote).
4. Build Native Android App: Run ./gradlew :app:assembleDebug and help me install app/build/outputs/apk/debug/app-debug.apk onto my Android device.

Read README.md and docs/SETUP.md first so you follow the exact architecture and troubleshooting steps.
```

---

## Quick Start for Manual Setup

### 1. Connect Your Own 2027 War Map Google Sheet
1. **[Make a copy of the 2027 War Map Template](https://docs.google.com/spreadsheets/d/1M_1JOJSq9_0TYI3QQaebSbpPB-RMVHgLi6mugkRsDTY/copy)** to your Google Drive.
2. Open **[Desktop (`/desktop`)](https://warmap-web-production.up.railway.app/desktop)** or the mobile app.
3. Click **Sign in with Google**, paste your copied Google Sheet URL, and click **Link**.

### 2. Install on iPhone (Free Apple ID via Sideloadly)
1. Download `WarMap-unsigned.ipa` from **[GitHub Releases (`v3-latest`)](https://github.com/donigofurov/warmap/releases/tag/v3-latest)**.
2. Drag into **[Sideloadly](https://sideloadly.io/)** (set **Advanced options → Anisette Option → Remote**), enter your Apple ID, and click **Start**.
3. On iPhone: **Settings → General → VPN & Device Management → Trust** and **Settings → Privacy & Security → Developer Mode → On**.

### 3. Build on Android
```bash
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

> Full troubleshooting (Sideloadly `Anisette` / `hsc 434`, Google OAuth setup, `apps-script.gs`, and Railway env vars): see **[docs/SETUP.md](docs/SETUP.md)**.

---

## Repository Structure

| Path | Status | Description |
| :--- | :--- | :--- |
| `server-rs/` | **Current** | Rust (`axum` + `tokio`) backend: Google OAuth, AES-256-GCM sessions, 2-way Sheets v4 API |
| `docs/v3/desktop.html` | **Current** | Dedicated Google-Sheets-style Desktop War Map (`/desktop`) |
| `docs/v3/index.html` | **Current** | Dedicated Mobile Web App / PWA (`/mobile`, `/`) |
| `shared/` | **Current** | Kotlin Multiplatform + Compose Multiplatform UI, state, and sync client |
| `app/` & `iosApp/` | **Current** | Android app shell & SwiftUI / XcodeGen iOS wrapper (`com.warmap.app`) |
| `Dockerfile` | **Current** | Multi-stage `rust:alpine` → `alpine:3.21` Railway deployment image |
| `.github/workflows/ios-ipa.yml` | **Current** | macOS GitHub Actions pipeline building & publishing `WarMap-unsigned.ipa` |
| `server/`, `docs/v1/`, `docs/v2/`, `design-prototype/` | *Archived* | Previous Node.js server & earlier HTML UI iterations kept for reference |
