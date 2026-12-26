# War Map — Tester Setup & Troubleshooting Guide

This guide covers everything needed to test **War Map** on iPhone, Android, Web PWA, and with your own **2027 War Map** Google Sheet.

---

## 1. Preparing Your 2027 War Map Google Sheet

Your Google Sheet should follow the standard War Map layout:
- **`Dashboard` tab:**
  - `A1`: Title containing the planning year (e.g. `2027 Dashboard`)
  - `D5:X31`: 4 quarterly calendar grids (`Q1`–`Q4`)
  - `Z5:AA15`: Priority color swatches (`Z`) and labels (`AA`)
- **12 Monthly tabs (`JAN` .. `DEC`):**
  - Day blocks in columns `A, C, E, G, I, K, M` and rows `4, 12, 20, 28, 36, 44`
  - Monthly Objectives in column `E` rows `45–55`

**First-time setup:**
1. **[Make a copy of the 2027 War Map Google Sheet Template](https://docs.google.com/spreadsheets/d/1M_1JOJSq9_0TYI3QQaebSbpPB-RMVHgLi6mugkRsDTY/copy)**.
2. In the **War Map** app (iOS, Android, or Web):
   - Tap your monogram in the top-left pill → **Settings**.
   - Under **Google Sheets Sync**, tap **Continue with Google (2-Way Sync) →**.
   - Paste your copied spreadsheet URL (`https://docs.google.com/spreadsheets/d/...`) and tap **Link**.
   - Tap **Sync ↻** anytime to force a manual pull, or let background sync keep both sides updated.

### Optional: Apps Script Setup (if not using OAuth)
If you want webhook-only writes without OAuth:
1. In your Google Sheet, open **Extensions → Apps Script**.
2. Paste the contents of [`docs/v3/apps-script.gs`](v3/apps-script.gs).
3. Click **Deploy → New deployment → Web app** (`Execute as: Me`, `Who has access: Anyone`).

---

## 2. Installing on iPhone Without an Apple Developer Account

You do **not** need a Mac or a \$99/year Apple Developer account. GitHub Actions compiles `WarMap-unsigned.ipa` automatically on macOS.

### Steps (Windows or macOS via Sideloadly)
1. Download `WarMap-unsigned.ipa` from [Releases (`v3-latest`)](https://github.com/donigofurov/warmap/releases/tag/v3-latest).
2. Download and install **[Sideloadly](https://sideloadly.io/)**.
3. **Windows prerequisites:** Install **non-Microsoft Store** iTunes + Apple Mobile Device Support (if Sideloadly doesn't detect your iPhone over USB).
4. Connect your iPhone via USB, unlock it, and tap **Trust** if prompted.
5. Drag `WarMap-unsigned.ipa` into Sideloadly, enter your Apple ID, open **Advanced options → Anisette Option → Remote**, and click **Start**.
6. On your iPhone:
   - **Settings → General → VPN & Device Management** → tap your Apple ID → **Trust**.
   - **Settings → Privacy & Security → Developer Mode** → **On** (requires one restart).
7. Open **War Map**!

> Free Apple ID sideloads expire every **7 days**. Keep Sideloadly's Wi-Fi auto-refresh enabled or re-click **Start** over USB to refresh without losing data.

---

## 3. Troubleshooting

| Issue | Fix |
| :--- | :--- |
| **Sideloadly shows no device** | Unlock your iPhone, tap **Trust**, and ensure **Apple Mobile Device Service** is running on Windows (non-Store iTunes / Apple Mobile Device Support). |
| **Sideloadly `Invalid Anisette data`** | Open **Advanced options → Anisette Option → Remote** in Sideloadly. |
| **Sideloadly `Login failed at init (-22421, hsc 434)`** | Turn off any Windows VPN, wait 30s and retry **Start**, or switch **Anisette Option** between **Remote** and **Local**. |
| **iPhone shows "Untrusted Developer"** | **Settings → General → VPN & Device Management** → tap your Apple ID → **Trust**. |
| **Google Sign-In doesn't return to app** | After signing in via Safari, tap the **Open War Map App →** button on the callback page. |
| **Sheet shows "Sign in needed" or 401** | Re-tap **Continue with Google (2-Way Sync)** in Settings and make sure you linked your own copy of the sheet (not someone else's private sheet). |
| **Want to start completely fresh on Web** | Open `/onboarding.html` (or clear `localStorage` in browser DevTools). |

---

## 4. Self-Hosting the Sync Server (Optional)

The Node/Express sync server lives in `server/index.js` and deploys cleanly with `Dockerfile` (e.g. on Railway):

Set these environment variables:
- `GOOGLE_CLIENT_ID` — Google Cloud OAuth 2.0 Web Client ID
- `GOOGLE_CLIENT_SECRET` — Google Cloud OAuth 2.0 Client Secret
- `PUBLIC_BASE_URL` — Your deployed HTTPS URL (e.g. `https://your-app.up.railway.app`)
- `SESSION_SECRET` — Random 32+ char string for AES-256-GCM session cookies

Add `<PUBLIC_BASE_URL>/api/auth/google/callback` as an Authorized Redirect URI in Google Cloud Console.
