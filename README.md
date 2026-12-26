# Dotform

A responsive phone-sized widget design studio prototype inspired by Nothing OS. The studio previews five widget types — **Clock, Notes, Calendar, Timer, Pixel** — with size options, accent colors, clock customization (12/24-hour, seconds, mono/sans/bold, alignment), and live browser saves.

## Open the web preview

Open `index.html` in a modern browser. No build step or package install is needed.

This is a web prototype: it previews and saves a widget design in the browser, but it does not install a native Android or iOS home-screen widget. Weather in the browser preview is sample content.

## Real phone widgets

- **`android/`** — complete Android Studio project building a real Glance home-screen widget APK with all five types, real weather (Open-Meteo), calendar events, interactive timer, and pixel art. Its configuration screen bundles this web studio and connects through a small `window.DotformBridge` hook in `app.js`. See `android/README.md`.
- **`ios/`** — Swift WidgetKit + SwiftUI source and an XcodeGen project for a real iPhone widget with the same five types, App Intents for the timer, and EventKit calendar access. Requires a Mac with Xcode; see `ios/README.md`.
