# Horizon Phone Launcher (Beta)

A fast, clean, open Android phone launcher built with **Kotlin + Jetpack Compose** — with **zero paywalls, zero analytics, and no `INTERNET` permission**.

## Highlights

- **Home Screen Styles**: Switch between **Classic Grid** (multi-page workspace, resizable widgets, folders, dock) and **Minimal List** (one-handed vertical favorites with live Clock/Date header and right-edge `★` + `A–Z` alphabet scrubber).
- **Deep Customization**:
  - Configurable home grid, rows/columns, width/height padding, infinite scrolling, wallpaper scrolling, rotation lock, and **Lock Home Layout** (instant App Shortcuts menu on hold).
  - Percentage icon scaling (`70%–125%`), adaptive icon shapes (`Rounded Square`, `Squircle`, `Circle`, `Teardrop`, `Sharp Square`), and **Widget Rounded Corners** (`0dp–34dp`).
  - **Theme Modes**: `System`, `Light`, `Dark`, and pure `OLED Black`, plus wallpaper dimming, status bar icon coloring, and custom App Drawer / Dock / Folder surface tints & opacity.
- **App Drawer**:
  - **Icon Grid** (Vertical with smooth right-side scrollbar & Quick Launch row, or Horizontal paged), **Auto-Categories**, and **Minimal Text List**.
  - Built-in **Android Work Profile** tab & native quiet-mode pause/resume toggle (only shown when a Work Profile is set up).
  - Hidden apps, instant search (toggleable), and native Android App Shortcuts.
- **Focus Mode & Digital Wellbeing**: Pause distracting apps, silence notification badges, auto-switch drawer to minimal text list, and jump directly to Android Digital Wellbeing.
- **Gestures & Badges**: Configurable Swipe Up / Swipe Down / Double Tap (including Launch Any App), per-icon Swipe-Up actions, optional Face-Down Auto-Lock, and local-only Notification Badges (dots or counts).
- **Local Backup & Restore**: Export and restore your entire layout and settings as a local `.json` file.

## Building

```bash
./gradlew assembleRelease
```

Release APK output: `app/build/outputs/apk/release/app-release.apk` (~3 MB with R8 minification & resource shrinking).
