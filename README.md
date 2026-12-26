# Dotform

<p align="center">
  <img src="docs/screenshot-studio.png" alt="Dotform widget studio" width="760" />
</p>

**A quiet, customizable home-screen widget studio — now installable on Android and ready for iPhone.**

Dotform started as a Nothing OS–inspired web prototype for designing a single clock widget. It now ships **five real widget types** with a live designer, real weather, real calendar events, an interactive countdown, and a 16×16 pixel canvas. Design once in the studio, then add the widget to your home screen.

> **Want to install it right now?** Grab the APK from the [latest release](https://github.com/dommarvellino-debug/dotform/releases/latest) — no build tools needed.

> ⚠️ **Status: under development.** The Android APK is debug-signed for direct sideloading (you may see an "unknown developer" warning). Features, settings, and the widget set may change between updates.

---

## Contents

- [Screenshots](#screenshots)
- [Widget types](#widget-types)
- [Install on Android](#install-on-android)
- [Install on iPhone](#install-on-iphone)
- [Web studio](#web-studio)
- [Customization options](#customization-options)
- [Privacy & permissions](#privacy--permissions)
- [Project structure](#project-structure)
- [Build from source](#build-from-source)
- [Troubleshooting](#troubleshooting)

---

## Screenshots

The full studio — live phone preview on the left, controls on the right:

<img src="docs/screenshot-studio.png" alt="Full Dotform widget studio with live preview and controls" width="760" />

Each widget type, rendered in the phone preview:

| <a href="docs/preview-clock.png"><img src="docs/preview-clock.png" alt="Clock widget preview" width="200" /></a> | <a href="docs/preview-notes.png"><img src="docs/preview-notes.png" alt="Notes widget preview" width="200" /></a> | <a href="docs/preview-calendar.png"><img src="docs/preview-calendar.png" alt="Calendar widget preview" width="200" /></a> |
| :---: | :---: | :---: |
| **Clock** | **Notes** | **Calendar** |

| <a href="docs/preview-timer.png"><img src="docs/preview-timer.png" alt="Timer widget preview" width="200" /></a> | <a href="docs/preview-pixel.png"><img src="docs/preview-pixel.png" alt="Pixel widget preview" width="200" /></a> | |
| :---: | :---: | :---: |
| **Timer** | **Pixel** | |

Screenshots are captured from the actual studio at `index.html` and stored in [`docs/`](docs/).

---

## Widget types

| Type | What it does | Live data on phone |
| --- | --- | --- |
| **◷ Clock** | Time, date and weather with a small accent dot and dot-grid texture | Local time + Open-Meteo weather (no API key), cached for 20 minutes |
| **≡ Notes** | A short, always-visible note with an optional title | Text saved on your device |
| **▦ Calendar** | Upcoming events with times in a compact list | Android `CalendarContract` / iOS EventKit (permission requested when selected); editable preview events if denied |
| **◔ Timer** | MM:SS countdown with **START / PAUSE / RESET** controls | Interactive buttons right on the home-screen widget; refreshes every 10 seconds while running (Android), App Intents (iOS) |
| **▚ Pixel** | 16×16 pixel art display | Draw cell-by-cell, pick a palette, load a preset (Heart, Smile, Star, Ghost), or upload any image to pixelate it |

---

## Install on Android

### Option A — Download the release APK (easiest)

1. Open the [latest release](https://github.com/dommarvellino-debug/dotform/releases/latest) on your Android phone and download **`dotform-debug.apk`**, or use the [direct link for v1.0.0](https://github.com/dommarvellino-debug/dotform/releases/download/v1.0.0/dotform-debug.apk).
2. Open the downloaded file and allow **Install unknown apps** when prompted.
   - Or from a computer: `adb install dotform-debug.apk`
3. Open **Dotform** once. Set your city (or tap **USE PHONE LOCATION**) and tap **Save widget design**.
4. Long-press an empty spot on your home screen → **Widgets** → **Dotform** → drag it onto the screen.
5. Tap the widget at any time to reopen the studio and change type, colors, or content.

Requires **Android 8.0 (API 26)** or newer. The release APK is signed with Android's debug key for direct sideloading, so you may see an "unknown developer" warning — that is expected for personal use. For a warning-free install, build a signed release APK (see [Build from source](#build-from-source)).

### Option B — Build and install yourself

See [`android/README.md`](android/README.md) for JDK/SDK requirements. With JDK 17 and Android SDK 35 installed:

```powershell
cd android
.\gradlew.bat assembleDebug
adb install app\build\outputs\apk\debug\app-debug.apk
```

The Android app is a real [Jetpack Glance](https://developer.android.com/jetpack/compose/glance) `AppWidget` — not a web shortcut or PWA. The configuration activity bundles the web studio in `app/src/main/assets/studio/` and bridges saves to `SharedPreferences` via `window.DotformBridge`.

---

## Install on iPhone

The [`ios/`](ios/) folder contains a native **WidgetKit + SwiftUI** implementation with the same five widget types, App Intents for the interactive timer, EventKit for calendar events, and PhotosPicker for pixel uploads.

It uses [XcodeGen](https://github.com/yonaskolb/XcodeGen) and must be built on a **Mac with Xcode 16+ (iOS 17+)**:

```bash
brew install xcodegen
cd ios
xcodegen generate
open Dotform.xcodeproj
```

Set your Team in **Signing & Capabilities** and add the App Group `group.com.dotform.widget` to **both** the `Dotform` and `DotformWidget` targets — otherwise the widget will ignore saved settings. Full steps are in [`ios/README.md`](ios/README.md).

---

## Web studio

Open [`index.html`](index.html) directly in any modern browser — no install, build step, or server required. Edits render immediately in the phone mockup and persist to `localStorage`.

The browser preview is a **design preview**, not an installed widget. Clock updates live; weather is sample data in the browser (real weather is used in the Android and iOS widgets). When the studio runs inside the Android app, `app.js` detects `window.DotformBridge` and sends designs to native storage plus weather/location/calendar hooks.

When the studio is opened inside the Android configurator, edits are kept in the studio while you customize (it no longer force-closes). The **Save widget design** button pushes the design to native storage; the **Add widget on screen** button finishes the pending widget placement when the configurator was opened through the widget picker.

---

## Customization options

- **Widget type** — Clock, Notes, Calendar, Timer, Pixel
- **Widget size** — Small, Medium, Large (the native layout also adapts to the launcher's actual cell size)
- **Accent color** — Lime `#dfff4f`, Red `#ff5a4f`, Mint `#5fd7c2`, White `#f4f4f1`
- **Clock style** — 24-hour or 12-hour (with AM/PM), MONO / SANS / BOLD typeface, left or center alignment, optional seconds, blinking colon
- **Clock modules** — independent toggles for clock, date, and weather
- **Notes** — custom title (or hide title), up to 220 characters of body text
- **Calendar** — add/remove/edit preview events, toggle the date header
- **Timer** — minutes and seconds, optional "COUNTDOWN" label, interactive controls
- **Pixel** — 8-color palette, 16×16 drawable grid, presets, clear, and image upload

---

## Privacy & permissions

Dotform has no accounts, ads, analytics, or tracking. Settings stay in local app storage (`SharedPreferences` on Android; App Group `UserDefaults` on iOS).

| Permission | Why it is requested | Optional? |
| --- | --- | --- |
| `INTERNET` / `ACCESS_NETWORK_STATE` | Fetch current weather from Open-Meteo (no API key) | Weather can be toggled off |
| `ACCESS_COARSE_LOCATION` | "USE PHONE LOCATION" fills in your city | Yes — you can type a city instead |
| `READ_CALENDAR` | Show real upcoming events in the Calendar widget | Yes — editable preview events are used if denied |
| Photos / PhotosPicker | Upload an image to pixelate in the Pixel widget | Yes |

---

## Project structure

```text
.
├── index.html, styles.css, app.js   # Canonical web studio (live preview + configurator)
├── docs/                            # Screenshots used in this README
├── android/                         # Android Studio project (Jetpack Glance AppWidget)
│   └── app/src/main/
│       ├── assets/studio/           # Bundled copy of the web studio for the config Activity
│       ├── java/com/dotform/widget/ # Glance UI, prefs, weather, calendar, timer, pixel bitmap
│       └── res/                     # Widget provider metadata, dot-grid drawable, launcher icon
├── ios/                             # Swift WidgetKit + SwiftUI source and project.yml
│   ├── Shared/                      # Design model, store, weather, EventKit reader, fonts
│   ├── Dotform/                     # Configurator app
│   └── DotformWidget/               # Widget timeline, views, App Intents
└── dotform-debug.apk                # Built Android debug APK (also attached to Releases)
```

Settings are stored under the key `dotform-widget` on Android and `group.com.dotform.widget` on iOS. Both platforms read the same JSON design shape (`type`, `size`, `accent`, `features`, `clock`, `notes`, `calendar`, `timer`, `pixel`, `city`), so a design can be reproduced across devices.

---

## Build from source

**Web:** no build needed — open `index.html`.

**Android:** JDK 17 + Android SDK platform 35 + build-tools 35.0.0:

```powershell
cd android
.\gradlew.bat assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

**iOS:** macOS + Xcode 16+ + XcodeGen (see [`ios/README.md`](ios/README.md)).

To release a signed Android APK, use Android Studio → **Build → Generate Signed Bundle / APK** with your own keystore.

---

## Troubleshooting

- **The widget shows defaults instead of my design.** On Android, open the Dotform app and tap **Save widget design**; on iOS, make sure App Groups is enabled on *both* targets and tap **Save widget design**.
- **Weather is missing.** Check your internet connection and city spelling. Weather refreshes on widget update with a 20-minute cache. On Android you can also tap **USE PHONE LOCATION** in the configurator.
- **Calendar widget shows sample events.** Grant **Calendar / Read Calendar** permission when prompted (Android: when picking the Calendar type; iOS: tap **Allow calendar access**).
- **Timer buttons do nothing on iOS.** Build with iOS 17+ so App Intents are available, and ensure the widget target is signed with the same App Group.
- **Android won't install the APK.** Allow installation from unknown apps for your browser/file manager, or use `adb install`. Ensure Android 8.0+.

---

Made for the everyday.
