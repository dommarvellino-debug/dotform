# Dotform for iPhone (WidgetKit)

Native iOS home-screen widget with five types — **Clock, Notes, Calendar, Timer, Pixel** — plus clock customization (12/24-hour, seconds, mono/sans/bold, alignment), accent colors, size options, and Open-Meteo weather.

This folder is Swift source only — it must be built on a Mac with Xcode 16+ (iOS 17+). It cannot be compiled from Windows.

## Generate the Xcode project

This repo uses [XcodeGen](https://github.com/yonaskolb/XcodeGen) so the project file stays small:

```bash
brew install xcodegen
cd ios
xcodegen generate
open Dotform.xcodeproj
```

Set your Apple ID / Team in **Signing & Capabilities** for both targets (`Dotform` and `DotformWidget`). Then pick your iPhone as the run destination and press Run.

## App Group setup (important)

Both targets read and write settings through `UserDefaults(suiteName: "group.com.dotform.widget")`. In Xcode, for **both** targets:

1. **Signing & Capabilities → + Capability → App Groups**
2. Check/add `group.com.dotform.widget`

Without the App Group entitlement, the widget will always show defaults and ignore saved settings.

## Using it

1. Open the Dotform app, pick a widget type, customize it, set your city, then tap **Save widget design**.
2. Long-press your Home Screen → **+** → search **Dotform** → add small, medium, or large.
3. Tap the widget to open the app's configuration screen.

**Type notes:**
- **Clock** — 12/24-hour, seconds, mono/sans/bold, left/center, date and weather toggles. Clock updates at each minute boundary.
- **Notes** — title and multi-line note text.
- **Calendar** — tap *Allow calendar access* to show real upcoming events; otherwise the editable preview events are used.
- **Timer** — start/pause/reset buttons use iOS 17 App Intents, so the countdown is interactive directly on the Home Screen.
- **Pixel** — draw on a 16×16 grid, pick colors, or upload a photo to pixelate it.

## Known limitation

Free Apple ID provisioning signs apps for 7 days; re-run from Xcode weekly to keep the widget installed, or enroll in the Apple Developer Program for a normal distribution build.
