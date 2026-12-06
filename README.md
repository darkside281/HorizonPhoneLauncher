<p align="center">
  <img src="assets/logo.svg" alt="Horizon Phone Launcher Logo" width="112" height="112" />
</p>

<h1 align="center">Horizon Phone Launcher</h1>

<p align="center">
  A clean, fast, ad-free Android phone home launcher built with Jetpack Compose — designed for effortless one-handed navigation, deep visual customization, native Work Profile & Focus Mode support, and complete offline privacy.
</p>

<p align="center">
  <strong>100% Free &amp; Open Source</strong> &nbsp;·&nbsp;
  <strong>No Paywalls or Pro Tiers</strong> &nbsp;·&nbsp;
  <strong>No Ads or Telemetry</strong> &nbsp;·&nbsp;
  <strong>Built-In GitHub Updater</strong> &nbsp;·&nbsp;
  <strong>~3.4 MB APK</strong>
</p>

---

## Screenshots

| Classic Grid Home | Minimal List Home | App Drawer | Horizon Settings |
| :---: | :---: | :---: | :---: |
| <img src="assets/screenshots/home_classic.png" alt="Classic Grid Home Screen" width="210" /> | <img src="assets/screenshots/home_minimal.png" alt="Minimal List Home Screen" width="210" /> | <img src="assets/screenshots/app_drawer.png" alt="App Drawer" width="210" /> | <img src="assets/screenshots/settings_hub.png" alt="Horizon Settings Hub" width="210" /> |

---

## Everything Included — Free, Out of the Box

Every feature in Horizon Phone Launcher is unlocked from day one with no subscriptions, no license keys, and no tracking:

- **Two Completely Independent Home Screen Modes** — Switch anytime between **Classic Grid** (multi-page workspace, folders, interactive dock, and resizable widgets — with automatic **Tablet Grid Support** up to `10×10` and landscape rotation) and **Minimal List** (one-handed vertical Favorites with **5 Custom Clock Styles** including the signature **Horizon** glowing-line clock & **Editorial** split-day clock, per-clock **Left / Center / Right / Full Width** alignment, **Wave Alphabet Scrubber**, optional **Scroll Up for All Apps**, **Embedded Notifications with Inline Reply**, **Auto-Hiding Media Card**, **Swipe-Right Shortcuts**, local **Today Info**, and per-mode **Hide Status Bar**). Settings in Minimal List and Classic Grid are 100% isolated so neither mode affects the other.
- **Horizon Weather Companion (Optional)** — When **Horizon Weather** is installed alongside Horizon Phone Launcher, it is auto-detected to unlock live weather right by your Minimal List clock (**Compact** or **Detailed** style, optional city name, tap-to-open) — with zero network or location permissions required inside the launcher.
- **Interactive Workspace, Folders & Widgets** — Hold and drag apps, folders, and widgets across pages, drag icons straight out of open folders onto any grid cell, resize widgets on all 4 sides, snap widgets with the **Top-Align** toggle, and customize **Widget Rounded Corners** (`0dp–34dp`) and frame styles.
- **Lock Home Layout** — Lock your layout to prevent accidental moves while turning any app long-press into an instant **App Shortcuts** menu (e.g. Add Event, New Message, Compose).
- **Smart App Drawer** — Choose between **Icon Grid** (Vertical with buttery-smooth right-side scrollbar & Quick Launch row, or Horizontal paged), **Auto-Categories**, and **Minimal Text List** — complete with hidden apps, toggleable search bar, and native Android App Shortcuts.
- **Full Visual Customization, Icon Packs & Built-In Wallpaper Picker** — System, Light, Dark, and pure **OLED Black** themes, **Global + Per-App Icon Pack Support** (auto-detects installed Android icon packs with unthemed app fallback masking and individual icon overrides), percentage icon scaling (`70%–125%`), adaptive icon shapes (Rounded Square, Squircle, Circle, Teardrop, Sharp Square), wallpaper dimming, wallpaper scrolling, status bar icon coloring, custom App Drawer/Dock/Folder tints & opacity, plus a built-in **Horizon Wallpaper Picker** with 9 curated HD backdrops and full-screen pinch-to-zoom & drag-to-pan photo framing for Home and Lock screens.
- **App Lock & Separate Kids Mode** — Lock sensitive apps (banking, messages, photos) with your choice of **All (Biometric + PIN)**, **Biometric Only**, or **PIN Only** (salted SHA-256 local 4-digit PIN), plus a completely separate, opt-in **Kids Mode** that switches Horizon into a distraction-free Kids Home Screen with its own allowed apps and parent biometric/PIN exit.
- **Native Work Profile & Focus Mode** — Automatic **Personal / Work** tabs with one-tap Android Work Profile pause/resume, plus a built-in **Focus Mode** that pauses distracting apps, silences notification badges, switches the drawer to a minimal text list, and links directly to Android Digital Wellbeing.
- **Custom Gestures & Local Notification Badges** — Configure Swipe Up, Swipe Down, and Double Tap (including **Launch Any App**, **Toggle Focus Mode**, and **Toggle Work Profile**), per-icon Swipe-Up actions, optional Face-Down Auto-Lock, and local-only dot or numeric notification badges.
- **Portable Local Backup, One-Tap Widget Restore & Layout Import** — Export and restore your entire layout, folders, dock, gestures, and theme settings as a local `.json` file (with **Tap to Restore Widget** to re-bind widgets right back in place after a fresh install), or import layouts from another launcher's backup archive.
- **Built-In GitHub Auto-Updater** — Check for new releases directly from GitHub with configurable **Manual**, **Automatic (Daily)**, or **Every 7 Days** schedules, verified APK downloads, and one-tap in-app updates.

---

## Privacy & Permissions

Horizon Phone Launcher contains **zero analytics, zero telemetry, and zero ads**. Network access is used strictly for checking and downloading official GitHub Releases when enabled.

| Permission | Purpose |
| :--- | :--- |
| `INTERNET` | Used strictly for optional GitHub Release update checks and APK downloads. |
| `REQUEST_INSTALL_PACKAGES` | Launch Android's package installer when you choose to install a downloaded update. |
| `QUERY_ALL_PACKAGES` | List installed Personal and Work Profile apps in the drawer and home screen. |
| `REQUEST_DELETE_PACKAGES` | Let you uninstall apps directly from the app options menu. |
| `EXPAND_STATUS_BAR` | Support Swipe Down to expand the notification shade. |
| `SET_WALLPAPER` | Apply curated Horizon backdrops or cropped gallery photos to your Home and Lock screens. |
| `USE_BIOMETRIC` | Support optional Fingerprint / Face authentication for App Lock and Kids Mode parent exit. |
| **Notification Access** *(optional)* | Read active notification counts locally to display dot or numeric app badges. |
| **Accessibility Service** *(optional)* | Local-only action for Double Tap / Face-Down screen lock (`canRetrieveWindowContent="false"`). |

---

## Download & Install

Grab the latest APK from the [**Releases**](../../releases) page and install it on any phone running **Android 9 (API 28) or higher**.

New to Horizon? Check out the complete [**User Guide**](USER_GUIDE.md) for setup, gestures, widgets, Work Profile, backups, and customization tips.

---

## Building from Source

```bash
./gradlew assembleRelease
```

The minified release APK is written to `app/build/outputs/apk/release/app-release.apk` (~3.4 MB with R8 minification & resource shrinking).
