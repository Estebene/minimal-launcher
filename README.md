# Minimal Launcher

A clean-room, minimalist text-only Android home screen launcher built with Kotlin and Jetpack Compose, inspired by Olauncher and designed for rock-solid stability and smooth performance.

## Features

- **Minimalist Home Screen**: Clean clock & date (tap clock for alarms, date for calendar) + up to 8 pinned favorite apps in pure text, with zero clutter.
- **Searchable App Drawer**: Swipe up from the home screen to browse all apps, auto-open the keyboard, and auto-launch when your search narrows to a single match (never triggers while backspacing).
- **Hide & Rename Apps**: Long-press any app to pin/unpin, reorder on Home, rename, hide, open App Info, or uninstall. Manage hidden and renamed apps anytime in Settings.
- **Customization**: Pure Black (OLED), Dark, Light, or translucent System Wallpaper themes; Left / Center / Right alignment; Small / Medium / Large text sizes; 12h / 24h clock toggle.
- **Defensive Stability**:
  - Uses `LauncherApps` + `UserManager` with unique multi-profile app IDs (`package/activity#userSerial`) to avoid Compose duplicate-key crashes with work profiles.
  - Minimal permissions (`QUERY_ALL_PACKAGES` for app discovery, `REQUEST_DELETE_PACKAGES` for uninstall prompts — no internet, accessibility, or device admin permissions).
  - All system calls are safely guarded against OEM quirks and uninstalled/suspended packages.

## Building Locally

Requires JDK 17 and Android SDK (Platform 35 / Build-Tools 35).

```bash
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

The release APK (R8-minified with ART baseline profiles) is output to:

```text
app/build/outputs/apk/release/app-release.apk
```

## Installing on Your Phone

### Option 1: USB with `adb`
Enable **USB Debugging** on your phone, connect via USB, and run:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

### Option 2: Direct APK Transfer
Copy `app/build/outputs/apk/release/app-release.apk` to your phone and open it to install.

Then long-press empty space on the home screen → **Set as default launcher** (or Android Settings → Apps → Default apps → Home app).

## License

This project is licensed under the [MIT License](LICENSE).
