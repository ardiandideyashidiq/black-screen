# Black Screen

An ad-free, Material 3 Expressive Android utility that turns off your screen while keeping videos, music, and apps running in the background.

## Features

- **Screen Modes**
  - **Pure Black**: Turns off OLED pixels completely.
  - **Dim**: Adjustable overlay dimness (`35%`–`95%`).
  - **Hardware Off (Shizuku)**: Turns off physical display backlight (works on LCD & OLED, like `scrcpy -S`) via Shizuku/Sui without root.
- **Always-On Display (AOD)**
  - **7 curated clock styles** (1 static + 6 animated): *Stacked*, *Lunaris Hyper*, *Lunaris Analog*, *Solar Eclipse*, *Cosmic Orrery*, *Neko Watch*, and *Neko Run*.
  - Swipeable live preview, **Pure Blank** mode, and **OLED Burn-in Protection** (periodic pixel shifting).
- **Controls & Integration**
  - Draggable floating lock button with snap-to-edge, configurable size, and long-press action.
  - Quick Settings Tile, persistent notification controls, auto-start on boot, and estimated `mAh` saved stats.

## Requirements

- Android 12+ (`minSdk 32`)
- **Draw over other apps** permission (`SYSTEM_ALERT_WINDOW`)
- *(Optional)* [Shizuku](https://shizuku.rikka.app/) or Sui for **Hardware Off** mode

## Build

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

Release APK output: `app/build/outputs/apk/release/app-release.apk`
