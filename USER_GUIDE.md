<p align="center">
  <img src="assets/logo.svg" alt="Horizon Phone Launcher Logo" width="84" height="84" />
</p>

<h1 align="center">Horizon Phone Launcher — User Guide</h1>

<p align="center">
  Everything you need to set up, customize, and get the most out of <strong>Horizon Phone Launcher</strong>.
</p>

---

## Table of Contents

1. [Getting Started](#1-getting-started)
2. [Home Screen Modes](#2-home-screen-modes)
3. [Apps, Folders & Widgets](#3-apps-folders--widgets)
4. [The Dock](#4-the-dock)
5. [App Drawer](#5-app-drawer)
6. [Appearance, Icon Packs & Wallpapers](#6-appearance-icon-packs--wallpapers)
7. [App Lock & Kids Mode](#7-app-lock--kids-mode)
8. [Android Work Profile & Focus Mode](#8-android-work-profile--focus-mode)
9. [Gestures & Notification Badges](#9-gestures--notification-badges)
10. [Backup, Restore & Importing Layouts](#10-backup-restore--importing-layouts)
11. [In-App GitHub Auto-Updater](#11-in-app-github-auto-updater)
12. [Troubleshooting & Tips](#12-troubleshooting--tips)

---

## 1. Getting Started

### Installing Horizon Phone Launcher
1. Download the latest APK from the [**Releases**](../../releases) page.
2. Open the APK on your phone (**Android 9 / API 28 or higher**) and tap **Install**.

### Setting Horizon as Your Default Home App
Some Android features — such as **pausing/resuming Work Profile apps** and **native App Shortcuts** — require Horizon to be your active default Home app:
1. Open **Horizon Settings** (long-press empty space on Home → **Horizon Settings**, or tap the **Horizon Settings** icon in the App Drawer).
2. Tap the **Default** button in the top-right corner.
3. Choose **Horizon Phone Launcher**.

> **Quick tip:** Pressing your phone's **Home** button from any page, folder, App Drawer, or Settings screen closes overlays and smoothly scrolls right back to **Page 1**.

---

## 2. Home Screen Modes

Switch between two completely independent home screen experiences anytime using the **Classic Grid | Minimal List** bar at the top of **Horizon Settings** (settings in each mode are completely isolated so changing one never affects the other):

### Classic Grid (Phone & Tablet)
- Multi-page workspace (`1–6` pages) with configurable **Columns** (`3–7` on phones, `3–10` on tablets) and **Rows** (`4–8` on phones, `4–10` on tablets), plus automatic landscape rotation support on tablets (`smallestScreenWidthDp >= 600`).
- Supports apps, folders, resizable widgets (with per-widget **Top-Align** toggle), customizable dock (`3–10` icons on tablets), search bar placement (`Top`, `Above Dock`, `Below Dock`, or `None`), **Height Padding** (`None` / `Small` / `Medium` / `Large`), wallpaper scrolling, and infinite page looping.
- Optional **Hide Status Bar on Home** under **Appearance** (always restored by default when switching back from Minimal List).

### Minimal List
Open **Horizon Settings → Minimal List Home** for a dedicated 4-tab editor (**Clock**, **Favorites**, **Layout**, **Features**) with a pinned **Live Preview** at the top:
- **Clock, Date & Typography (`Clock` tab):**
  - **5 Custom Clock Styles:** **Classic**, **Horizon** (signature glowing horizon line separating time from day/date/battery), **Dual-Tone**, **Editorial** (split-day cutout with architectural hairline framing), and **Stacked**.
  - **Clock Alignment:** Position any clock independently **Left**, **Center**, **Right**, or **Full Width** regardless of your app list alignment.
  - **Typography & Status:** Choose **Font Style** (`Default`, `Serif`, `Mono`), **Clock Format**, **Clock Size**, **Clock Weight**, local **Today Info** (next alarm + battery %), and per-mode **Hide Status Bar** (automatically shows battery % under your clock).
  - **Horizon Weather Companion *(auto-unlocked when Horizon Weather is installed)*:** Displays live temperature & weather icon right alongside your clock (**Compact** or **Detailed** Hi/Lo + optional **City Name**, tap to open Horizon Weather) using zero network or location permissions in the launcher. Hidden automatically when Horizon Weather is not installed.
- **Inline Favorites Manager (`Favorites` tab):**
  - Search, pin/unpin, and reorder favorites with Up/Down arrows directly inside the tab (all pinned favorites display without clipping), plus toggle **Show App Icons** off for pure text-only minimal mode.
- **One-Handed Reach & Sizing (`Layout` tab):**
  - Place the **Wave Alphabet Scrubber** on the **Left**, **Right**, or **Hidden**; align the app list **Left / Center / Right** and **Top / Center / Bottom**; customize **App Label Size**, **Row Spacing**, independent **App Icon Size**, and **Background Overlay Darkness**.
- **Smart Cards & Controls (`Features` tab):**
  - **Auto-Hiding Media Card** (appears below the clock only while music or podcasts play), **Embedded Notifications & Inline Reply** (read and reply to messages right under your favorites), **Swipe-Right App Shortcuts**, **Scroll Up for All Apps** toggle, and **Show Bottom Search & Settings Bar** toggle.

---

## 3. Apps, Folders & Widgets

### Moving Apps & Cross-Page Dragging
- **Hold and immediately drag** any app, folder, or widget to move it to another cell.
- **Drag across pages:** Hold an app, folder, or widget near the **left or right edge** of the screen — a subtle edge bar lights up and flips pages smoothly with haptic feedback so you can drop it onto any page.
- **Remove from Home:** Drag any item up to the **Drag here to Remove** bar at the top of the screen and release.
- **Hold still (~0.5s)** without moving to open that item's **Options** menu (App Shortcuts, Rename, Swipe-Up Action, Remove, App Info).

### Folders
- **Create a folder:** Drag one app icon directly on top of another app icon on Home, or long-press empty Home space → **Create Folder**.
- **Add apps:** Drag an app onto an existing folder, or long-press an app in the App Drawer → **Add to Folder**.
- **Drag out of a folder:** Open a folder, hold an app inside it, and drag straight out onto any open Home grid cell (or up to the Remove bar) in one continuous motion.
- **Rename:** Open a folder and tap its title, or long-press the folder → **Rename**.

### Widgets
- **Add a widget:** Long-press empty space on Home → **Add Widget** (groups start collapsed for fast browsing), search or expand an app, and tap any size button (`2×1`, `2×2`, `4×1`, `4×2`, or tap the card for its default size).
- **Resize & Top-Align a widget:** Long-press the widget → **Resize** (or hold still until the resize handles appear), then drag any of the **4 edge handles** (top, bottom, left, right). Use the **Top** button in the resize toolbar to snap a widget cleanly to the top of its grid bounds, or tap outside / **Done** when finished.
- **Widget Rounded Corners:** Customize corner roundness (`0dp` Sharp up to `34dp` Extra Round) under **Horizon Settings → Appearance → Widget Corners**.
- **Tap to Restore Widget (After Backup Restore):** If you restore a Horizon JSON backup after a fresh install or on a new phone, Android revokes old widget IDs. Horizon preserves each widget's page, grid position, and size as a **Tap to Restore Widget** card — tap it to re-bind the widget right back in place (opening its config screen automatically if needed), or long-press to remove it.

### Lock Home Layout
- Enable **Lock Home Layout** under **Horizon Settings → Workspace & Dock** to prevent accidental drags, resizes, or removals.
- While locked, long-pressing any app on Home immediately opens its **App Shortcuts** menu (e.g., *Add Event*, *New Message*, *New Tab*).

---

## 4. The Dock

- **Pin apps:** Drag apps from Home straight onto the Dock, or long-press an app in the App Drawer → **Pin to Dock**.
- **Reorder or remove:** Hold and drag any Dock icon left/right to swap slots, drag up onto the Home grid to move it to Home, or drag up to the **Remove** bar.
- **Customize:** Under **Workspace & Dock** and **Appearance**, toggle Dock visibility, set **Dock Columns** (`3–7`), toggle **Dock Labels**, enable **Transparent Dock**, or apply a custom **Dock Background Tint**.

---

## 5. App Drawer

Swipe up from the Home Screen (or tap the All Apps icon) to open the App Drawer. Pull down from the top to dismiss it smoothly.

### View Modes & Interactive 6×6 Grid Picker
Under **Horizon Settings → App Drawer**:
- **Drawer View Style:**
  - **Icon Grid** — Classic app grid with optional **Quick Launch** row at the top.
  - **Auto-Categories** — Automatic category filter chips (*Communication*, *Media*, *Games*, *Productivity*, *Maps*, *News*, *Utilities*).
  - **Minimal Text List** — Distraction-free text-only list.
- **Drawer Grid Size (6×6 Drawable Grid):** Tap or drag across the interactive 6×6 grid to draw your exact `columns × rows` layout (`2×2` up to `6×6`, default `4×5`). This controls both **Vertical** row density and **Horizontal** items per page.
- **Scroll Direction:** Choose **Vertical** (with a smooth draggable right-side scrollbar & floating letter preview) or **Horizontal** (paged).
- **Auto-Scaling App Labels:** Long single-word app names automatically scale down to fit cleanly on one line without mid-word breaks.
- **Hidden Apps:** Long-press any app in the App Drawer → **Hide from App Drawer**. Unhide anytime under **App Drawer → Manage Hidden Apps**.
- **Built-in Horizon Settings App:** A **Horizon Settings** icon is always available under **H** in the App Drawer (and can be pinned to Home or Dock) so you can reach customization even if you hide the search bar.

---

## 6. Appearance, Icon Packs & Wallpapers

### Pinned Live Previews
The **Appearance** tab, **Workspace & Dock**, and **App Drawer** settings all feature a **pinned live preview** at the top of the screen that stays in view while you scroll and updates in real time as you adjust sliders or pickers. In **Appearance**, tap **Home | Drawer** inside the preview (or it auto-switches for you!).

### Icon Pack Support (Global + Per-App)
Under **Horizon Settings → Appearance → Icon Pack, Shape & Labels**:
- **Global Icon Pack:** Automatically detects any standard Android icon packs installed on your phone. Tap **Icon Pack** to switch between **System Default** and any installed pack.
- **Theme Unthemed Apps:** When a global icon pack is active, toggle this on to apply the pack's fallback mask/backdrop to apps not included in the pack.
- **Per-App Icon Override:** Long-press any app on **Home**, **Dock**, or **App Drawer** → **Edit Icon** to search and pick an individual icon from any installed pack (or reset back to default). You can also clear all per-app overrides in one tap from the **Icon Pack** dialog.

### Horizon Wallpaper Picker
Open from Home long-press → **Wallpaper & Style**, or **Horizon Settings → Appearance → Horizon Wallpaper Picker**:
- **My Photos** — Pick any photo from your gallery and frame it in a **full-screen phone-shaped crop preview** (matching your exact screen aspect ratio) with **pinch-to-zoom (`1.0×`–`3.5×`)** and **drag-to-pan** centering. *(When **Infinite Scrolling** is enabled, Horizon automatically prepares a wide parallax canvas instead of locking a static crop.)*
- **Horizon Collection** — Choose from 9 curated HD backdrops (*Horizon Aurora*, *OLED Abyss*, *Midnight Dusk*, *Sunset Ember*, *Emerald Night*, *Ocean Depth*, *Frosted Dawn*, *Pure OLED Black*, *Matte Charcoal*).
- **Target Selector** — Apply to **Home**, **Lock**, or **Home & Lock**, or jump to Android's **System Picker** for live wallpapers.

### Visual Controls
- **App Theme:** `System`, `Light`, `Dark`, or pure `OLED Black` (`#000000`).
- **Adaptive Icon Shape:** `Rounded Square`, `Squircle`, `Circle`, `Teardrop`, or `Sharp Square`.
- **Icon Scaling:** Percentage sliders (`70%–125%`) separately for **Home & Dock** and **App Drawer**.
- **Surfaces & Dimming:** Wallpaper dimming (`0%–65%`), Status Bar & Navigation icon tinting (`Auto`, `Light`, `Dark`), plus custom background tints & opacity for the **App Drawer**, **Dock**, and **Folders**.

---

## 7. App Lock & Kids Mode

**App Lock** and **Kids Mode** are two completely separate, independent features in Horizon Settings:

### App Lock
Under **Horizon Settings → App Lock**:
- Search and select sensitive apps (banking, messages, gallery) to lock right from Horizon (you can also long-press any app in the App Drawer → **Lock App** / **Unlock App**).
- Choose your **Unlock Method**:
  - **All** — Prompts Fingerprint / Face first with a **Use 4-Digit PIN** fallback.
  - **Biometric** — Strictly requires Fingerprint or Face Unlock (no PIN fallback).
  - **PIN Only** — Opens only your local 4-digit PIN pad (biometrics disabled; PINs are stored locally as salted SHA-256 hashes, never plaintext).
- Once at least one app is locked, opening **App Lock** settings or unlocking an app requires verification.

### Kids Mode *(Optional & Off by Default)*
Under **Horizon Settings → Kids Mode**:
- Toggle **Enable Kids Mode** on to reveal Kids Mode options and add **Enter Kids Mode** to the Home Screen long-press menu. *(When turned off, all Kids Mode options and the Home menu shortcut stay completely hidden.)*
- Pick your **Allowed Apps** and choose an independent **Parent Exit Method** (**All**, **Biometric**, or **PIN Only** with its own optional 4-digit Parent PIN).
- Tap **Enter Kids Mode** to switch Horizon into a clean, distraction-free Kids Home Screen showing **only** your allowed apps — App Drawer, Horizon Settings, Search, Dock, and Gestures are locked out until a parent taps **Exit (🔒)** and verifies.

> **Tip for parents:** Before handing your phone over in Kids Mode, swipe away any previously open apps in Android's Recents switcher so kids stay inside their allowed apps.

---

## 8. Android Work Profile & Focus Mode

### Work & Personal Profiles
- If your phone has an Android Work Profile configured, Horizon automatically adds **Personal** and **Work** tabs inside the App Drawer.
- Toggle **Work apps** on/off right inside the **Work** tab or under **Horizon Settings → Work & Personal** using Android's built-in quiet mode. *(Requires Horizon to be set as your Default Home app.)*
- Optional **Show Work Toggle on Home Screen** switch (off by default to keep your Home Screen unobstructed).

### Focus Mode & Digital Wellbeing
Under **Horizon Settings → Focus & Wellbeing**:
- **Enable Focus Mode** to pause distracting apps you select, silence notification badges, and optionally switch the App Drawer to a calm **Minimal Text List**.
- Tap **Open Android Digital Wellbeing** to jump straight to system screen-time timers and bedtime schedules.
- You can also toggle Focus Mode from the Home Screen long-press menu or bind it to any gesture.

---

## 9. Gestures & Notification Badges

### Gestures & Actions
Under **Horizon Settings → Gestures & Actions**, configure:
- **Swipe Up**, **Swipe Down**, and **Double Tap** on the Home Screen.
- Available actions: *Open App Drawer*, *Search Apps*, *Expand Notifications*, *Lock Screen*, *Pause / Resume Work Profile*, *Toggle Focus Mode*, *Horizon Settings*, or **Launch Any Installed App**.
- **Per-Icon Swipe Up:** Long-press any Home or Dock icon/folder → **Swipe-Up Action** to bind a secondary shortcut directly to that icon.
- **Face-Down Auto-Lock (optional):** Uses your phone's local accelerometer to lock the screen when placed face-down on a desk.

> **Note on Lock Screen, Notification Badges & Sideloaded APKs:** Locking the screen via Double Tap or Face-Down requires enabling Horizon's local-only Accessibility Service (`canRetrieveWindowContent="false"` — it cannot read screen text or passwords). Because Horizon is installed directly from GitHub rather than the Play Store, Android 13+ may initially show **"App was denied access" / Restricted setting** when enabling Accessibility or Notification Access. To unlock it once: open Android **Settings → Apps → Horizon Phone Launcher** → tap the **⋮** menu in the top-right (or scroll to the bottom on Android 15+) → **Allow restricted settings**, then return and enable the toggle.

### Notification Badges
Under **Horizon Settings → Notification Badges**:
- Choose **Off**, **Dots**, or **Numeric Counts**.
- Grant **Notification Access** so Horizon can read active notification counts locally on your device.

---

## 10. Backup, Restore & Importing Layouts

Under **Horizon Settings → Backup & Reset**:
- **Local JSON Backup:** Tap **Export** to save your complete layout, folders, widgets (including `Top-Align`), dock, hidden apps, Minimal List Home & Horizon Weather Companion settings, gestures, and theme settings as a local `.json` file. Tap **Restore** anytime to reload it — any restored widgets appear as **Tap to Restore Widget** placeholders so you can re-bind them in place with a single tap.
- **Import from Another Launcher:**
  - **Import Launcher Backup File** — Pick a backup file exported by another Android launcher (`.zip` / backup archives containing a Launcher3 SQLite database, standalone `.db`, `.xml`, or `.json`) to bring over your apps, folders, and dock.
  - **Scan Installed Launchers** — Checks installed home apps for readable layout providers (modern stock launchers restrict direct database access via Android's sandbox, so exporting a backup file is recommended).
- **Reset Layout to Defaults:** Restores Horizon to a clean starter layout.

---

## 11. In-App GitHub Auto-Updater

Under **Horizon Settings → About & Updates**:
- Choose your update check schedule:
  - **Manual** (*Manual Only*) — Only checks when you tap **Check for Updates Now**.
  - **Auto** (*Automatic (Daily)*) — Checks GitHub Releases automatically once every 24 hours.
  - **7 Days** (*Every 7 Days*, default) — Checks GitHub Releases automatically once a week.
- When an update is found, tap **Download & Install Update** to download the official APK with a live progress bar. Horizon verifies the download size and signing certificate before launching Android's package installer.

---

## 12. Troubleshooting & Tips

| Question | Answer |
| :--- | :--- |
| **Work Profile toggle asks for Default Home app** | Android only permits the active Default Home app to toggle Work Profile quiet mode. Tap **Horizon Settings → Default** and select **Horizon Phone Launcher**. |
| **"App was denied access" / Restricted setting (Accessibility or Notification Access)** | Android 13+ restricts sensitive permissions for sideloaded APKs until unlocked once. Open Android **Settings → Apps → Horizon Phone Launcher**, tap **⋮** in the top-right *(or scroll to the bottom on Android 15+)* → **Allow restricted settings**, confirm with PIN/fingerprint, then re-enable the toggle. |
| **Double-Tap Lock Screen doesn't lock** | Enable **Horizon Gestures** under **Horizon Settings → Gestures & Actions → Enable Accessibility Service**. |
| **Badges aren't showing** | Enable **Notification Access** under **Horizon Settings → Notification Badges** and select **Dots** or **Counts**. |
| **Widgets show "Tap to Restore Widget" after restoring a backup** | Android invalidates old widget IDs after a fresh install or device transfer. Tap each **Tap to Restore Widget** card to re-bind the widget right back into its exact page, position, and size (or long-press to remove it). |
| **"App not installed" when updating or reinstalling** | Make sure no older build signed with a different key remains in either your **Personal** or **Work** profile (`Settings → Apps → Horizon Phone Launcher → Uninstall for all users`), then install the latest release APK. |
| **Can't install an in-app update** | When prompted, allow **Install unknown apps** for Horizon Phone Launcher, then tap **Install Update** again. |
| **How do I find a setting quickly?** | Use the **Search settings...** bar at the top of **Horizon Settings** to filter any category instantly. |
