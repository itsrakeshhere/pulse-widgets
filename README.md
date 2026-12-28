# Pulse Widgets

A lightweight, **100% offline**, Material You Android widget suite featuring customizable Clock, Date, Battery & Device Stats widgets for **home screen** and compatible **lock screen (`keyguard`)** hosts.

## Features
- **Zero network permissions** — only `RECEIVE_BOOT_COMPLETED` is declared (solely to restore local periodic refreshes after reboot). No internet, location, storage, or analytics permissions.
- **3 Widget Sizes in one APK** (all resizable):
  - **Pulse Compact (1×1)**
  - **Pulse Bar (2×1)**
  - **Pulse Card (2×2)**
- **Battery Gauge Styles**:
  - **Ring** (circular progress arc with rounded caps, `%` label, charging bolt)
  - **Pill ↔** (horizontal capsule bar)
  - **Pill ↕** (vertical capsule bar filling bottom-to-top)
  - **Bars** (5-segment Material You bar)
  - **Chip** (compact pill badge)
- **Add or remove any item per widget instance**:
  - Time (native `TextClock`, zero battery drain)
  - Date & Day of Week
  - Battery Gauge & Battery Percentage
  - Charging Status & Battery Temperature
  - Storage Used & RAM (Memory) Used
- **Material You Dynamic Colors**:
  - Uses Android 12+ wallpaper-derived tokens (`system_accent1_*`, `system_accent2_*`, `system_accent3_*`, `system_neutral1_*`, `system_neutral2_*`)
  - Instant Light/Dark mode switching via API 31+ dual `RemoteViews(light, dark)`
  - Fallback Material You palettes for Android 8–11
- **Surface & Corner Styles**:
  - **Dynamic Surface**, **Tonal Accent**, **Frosted Glass**, or **100% Transparent**
  - **Pill**, **Rounded**, or **Soft** corners
  - Accent mode: **Primary**, **Secondary**, **Tertiary**, or **Battery Health** (with optional low-battery red tint at ≤ 20%)
- **Lock Screen (`keyguard`)**:
  - All 3 widgets declare `android:widgetCategory="home_screen|keyguard"` for supported Android tablets/phones (e.g., Pixel Tablet, Android 16+ lock screen widgets, Samsung Good Lock/LockStar, etc.).

## Build
Requires the Android SDK (`build-tools;35.0.0`, `platforms;android-35`) and JDK 11+:

```bash
./build.sh
```

Output signed APK:
`build/PulseWidgets-v1.0.2.apk`

## Download & Install
- **Direct APK Download (v1.0.2):** [`releases/PulseWidgets-v1.0.2.apk`](https://github.com/itsrakeshhere/pulse-widgets/raw/main/releases/PulseWidgets-v1.0.2.apk)
- Transfer or download directly on your Android device (Android 8.0 / API 26 or newer) and tap to install (allow "Install unknown apps" if prompted). Upgrades cleanly over `v1.0.0`/`v1.0.1`.
- **Direct Wallpaper Colors (v1.0.2):** Open **Customize** → **Wallpaper Color Source** → pick **Home Wallpaper**, **Lock Wallpaper**, or **System Palette**. Live color swatches + hex codes show the exact extracted `Primary`, `Secondary`, and `Tertiary` colors (zero extra permissions; works even when Samsung One UI Color Palette is off or when home & lock wallpapers differ).
- **Quick tip for a floating Ring-Only widget:** Open **Pulse Widgets** → under **Active Widgets**, tap **◎ Ring Only** (or tap **Make Transparent** to keep your items with zero background).
