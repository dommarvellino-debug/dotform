# Dotform for Android

A real Android home-screen widget built with Jetpack Glance, supporting five widget types: **Clock, Notes, Calendar, Timer, Pixel**. The configuration screen is the web studio bundled in `app/src/main/assets/studio/`, connected to native storage through a small `DotformBridge` JavaScript interface.

## Build

Requirements: JDK 17, Android SDK platform 35, Android Studio Ladybug+ (or Gradle 8.9 via the wrapper).

```powershell
cd android
.\gradlew.bat assembleDebug
```

Or open the `android` folder in Android Studio and run **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Install on your phone

1. Copy `app-debug.apk` to your phone (or use `adb install app/build/outputs/apk/debug/app-debug.apk`).
2. Allow installation from unknown apps when prompted.
3. Open **Dotform** once to set your city (or tap **USE PHONE LOCATION**) and save a design.
4. Long-press an empty spot on your home screen → **Widgets** → **Dotform** → drag it onto the screen.
5. On add, the studio opens: choose a type, customize it, pick size/accent, then tap **Save widget design**.

Tapping the widget reopens the studio at any time.

## Widget types

- **Clock** — clock/date/weather toggles, 12/24-hour, seconds, mono/sans/bold, left/center alignment, accent color. Weather comes from Open-Meteo (no API key) using a city or last known coarse location; cached for 20 minutes.
- **Notes** — editable title and multi-line note text.
- **Calendar** — reads your real upcoming events via `CalendarContract` (you'll be asked for calendar permission when choosing this type). Falls back to the editable preview events if denied.
- **Timer** — live countdown with **START / PAUSE / RESET** buttons right on the widget; refreshes every 10 seconds while running.
- **Pixel** — draw on the 16×16 pixel canvas, pick presets, or upload any image to pixelate it. Rendered crisply on the widget.

Clock, date, and timer refresh is driven by Glance plus a repeating `AlarmManager` tick; settings live in `SharedPreferences` (`dotform-widget`), separate from the browser's `localStorage`.

## Notes

- Android sizes your widget by launcher cells (2×2, 4×2, 4×4); the **Widget size** control sets visual density, and the layout also adapts to the actual space available.
- Debug APKs are signed with Android's default debug key — fine for personal use, but Android may warn on install. For a clean install, build a signed release APK.
