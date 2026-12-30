# PolicySnap (Android)

A modern native Android app built with **Kotlin + Jetpack Compose (Material 3)** for scanning customer insurance policy images and uploading extracted details straight to **Google Sheets**.

## Download & Install (Android)

- **[Download PolicySnap-v1.0.0.apk](https://github.com/MrJoy00/PolicySnap/raw/main/releases/PolicySnap-v1.0.0.apk)** (~60.2 MB, Android 7.0+ / `minSdk 24`)
- **SHA-256:** `e7fbaa085bbfffbc36d84857d359b988e9fddb8d81cce8030c3cfb4085858265`
- Open the downloaded `.apk` on your phone, allow *Install unknown apps* if prompted, and install.

## Features

- **Modern Material 3 UI/UX** — Emerald-teal & slate fintech design, light & dark mode support, edge-to-edge layout, floating rounded navigation bar, animated scan laser overlay, and tabular numerals (`₹` Indian rupee formatting).
- **On-device OCR (Free & Offline)** — Uses **Google ML Kit Text Recognition** (bundled model, no API key needed) to extract text from policy receipts, renewal notices, and payment screenshots directly on your phone.
- **Smart Indian Policy Parser** — Automatically detects:
  - **Customer Name**
  - **Policy Number** (handles alphanumeric motor/health policies and numeric LIC policies)
  - **Premium Amount (₹)** (supports `₹`, `Rs.`, `INR`, commas, decimals)
  - **Due / Receipt Date**
  - **Insurer / Plan Name** (LIC, HDFC Life, ICICI, SBI Life, Star Health, Bajaj Allianz, Tata AIA, etc.)
  - **Mobile Number** & **Payment Status** (`Paid` / `Due` / `Pending`)
- **Review & Edit Before Upload** — Confidence chips (`Auto-filled` / `Check this` / `Enter manually`), zoomable receipt image preview, duplicate policy warning banner, and expandable raw OCR text drawer.
- **Offline Queue + Local History** — Saves every entry locally in **Room (SQLite)** with search, status filter pills (`All`, `Synced`, `Pending`, `Failed`), one-tap **Sync All**, record editing/sharing, and **CSV export**.
- **Try Sample Receipt** — Generates a realistic printed LIC receipt bitmap locally and runs it through the real ML Kit OCR pipeline so you can test the whole workflow immediately.

## Google Sheets Setup (Free, ~2 Minutes)

1. Open your Google Sheet in a browser → **Extensions → Apps Script**.
2. Delete any default code, open the **Sheets** tab in PolicySnap, and tap **Copy Apps Script Code**, then paste and save.
3. Click **Deploy → New deployment → Web app**:
   - **Execute as:** Me
   - **Who has access:** Anyone
4. Copy the `/exec` URL, paste it into PolicySnap's **Sheets** tab, and tap **Test → Save**.

PolicySnap automatically creates a header row on your chosen tab (`Customers` by default):

`Timestamp | Customer Name | Policy Number | Premium Amount (INR) | Due / Receipt Date | Insurer / Plan | Phone Number | Status | Notes`

## Build & Install

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`
