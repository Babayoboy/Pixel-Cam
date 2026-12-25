# PixelCam 📷🟩

**PixelCam** is a retro matrix-green camera application for Android built using **Jetpack Compose** and **CameraX**.

It faithfully reproduces the nostalgia of vintage GameBoy LCD screens and phosphor green CRT monitors, featuring live camera viewfinders, retro hardware controls, CRT scanline overlays, video recording with live matrix filters, and an on-device pixel-art image processing engine.

---

## 🚀 Key Features & Progress Summary

### 🟢 1. Retro Phosphor LCD & CRT Aesthetic
- **Retro Phosphor LCD & Dynamic Theme Engine**:
  - **Dark** (default): background `#161C10`, main green `#93AD5E`, viewfinder `#1D2115`, grid lines `#38442A`, secondary `#7D9452`.
  - **Light**: GameBoy olive-green LCD palette (`#91AA59` background, `#1A2210` ink).
  - **Follow the Sun (`SUN`)**: auto-switches between Light (06:00–17:59) and Dark (18:00–05:59) based on local time.
  - **Green Tint & Contrast (`0/10`–`10/10`)**: live sliders persisted via `SharedPreferences` (`PixelSettingsStore`).
- **CRT / LCD Grid Scanlines** (`CrtScanlines`): Subtle horizontal + vertical grid overlay adapted to the active theme.
- **Pixelated Bordered Containers** (`PixelBox`): Sharp `1.5dp` bordered containers with theme-aware colors.

### 📷 2. Real-Time CameraX Viewfinder & Live Matrix Preview
- **CameraX Core Architecture**: Integrated `ProcessCameraProvider`, `Preview`, `ImageCapture`, `VideoCapture`, and `ImageAnalysis`.
- **Fluid Real-Time Live Pixelated / Retro Preview**: Real-time downsampling directly over the camera viewfinder layer using CameraX `ImageAnalysis` (matrix green in retro modes, natural color in normal modes when a pixel size `PX:1`–`PX:5` is selected).
- **Adjustable Pixel Size Selector** (`MAX`, `PX:1`–`PX:5`): Replaced the MP resolution toggle with a pixel size control. `MAX` delivers the camera's full resolution with no pixelation, while `PX:1` (finest) through `PX:5` (chunkiest) adjust pixel block size in real time.
- **Working Tap-to-Focus & Metering**: Tapping the viewfinder triggers CameraX `FocusMeteringAction` (`FLAG_AF` + `FLAG_AE`, 3s auto-cancel) synced with the animated focus reticle.
- **Dynamic Aspect Ratio Switcher**: Live switching between `3:4`, `1:1`, and `16:9` aspect ratios with dynamic viewfinder bounds adaptation.
- **Lens Selection & Selfie Mirroring**: Front/rear camera toggle with automatic front-camera mirroring support.
- **Hardware Torch / Flash Controls**: Flash mode toggle (`OFF`, `ON`, `AUTO`) with active hardware LED torch activation.

### 🎥 3. Video Recording & Retro Video Mode
- **Dual Video Modes**: Supports standard `MODE:VIDEO` and retro filtered `MODE:RETRO VIDEO`.
- **Audio Recording**: Integrated `RECORD_AUDIO` support via CameraX `Recorder`.
- **Live Recording HUD**: Displays a top-center `[ REC 00:00 ]` timer badge with a pulsing indicator.
- **Retro Stop Button**: Shutter button morphs into a retro stop square when recording.

### 🎛️ 4. Retro Camera Controls & HUD
- **Top Header Bar** (`TopHeaderBar`): `12dp` margins, `8dp` gaps, `48dp`-high buttons — `MODE:RETRO` (fills remaining width), `3:4`, `TIMER` (dimmed when `OFF`), and `HDR` (each `48dp × 48dp`).
- **Self-Timer Countdown**: Visual countdown overlay screen (`3`, `2`, `1`) before capturing photos.
- **Interactive Viewfinder HUD** (`CameraViewfinderOverlay`):
  - Responsive `3:4` viewfinder (shrinks proportionally on tight heights) with rule-of-thirds grid (`#38442A`) and centered `90dp` focus square.
  - Live CameraX AF/AE tap-to-focus metering.
  - Four `48dp × 48dp` corner buttons inset `12dp`: Flash (top-left), pixel size `[ MAX ]` / `[ PX:1 ]`–`[ PX:5 ]` (top-right), Gallery thumbnail (bottom-left), and Switch camera (bottom-right).
- **Camera Parameters Bar** (`MiddleParamsBar`): Four equal-width `48dp` buttons (`1/125`, `ISO 100`, `EV +0.0`, `WB AUTO`).
- **Semicircular Zoom Arc Dial** (`ZoomArcDial`): `140°` arc with 15 tick marks, `0.5` and `5X` aligned directly under arc ends, supporting drag and tap gestures.
- **Pixel Shutter Button** (`PixelShutterButton`): Centered `84dp` concentric shutter button (morphs into stop square when recording) with shutter flash effect.
- **Settings Footer & Panel** (`SettingsPanel`): Divider line with underlined `SETTINGS` (left) and active `THEME:` label (right). Opens the modal with `LIGHT` / `DARK` / `SUN`, `GREEN TINT`, and `CONTRAST` controls.

### 👾 5. On-Device Retro LCD Image Processing Engine
- **Nearest-Neighbor Pixelation**: Downscales captured photos into pixel matrices based on the selected `PX:1`–`PX:5` size (or keeps full camera resolution at `MAX` in normal `MODE:PHOTO`).
- **Brighter 4-Shade Matrix Luminance Mapping**: Maps photo luminance to authentic 4-tone GameBoy matrix phosphor green shading with tuned thresholds for brighter midtones and shadows.
- **Subpixel LCD Grid Overlay**: Bakes subtle subpixel LCD grid lines directly onto pixelated output bitmaps, giving photos the look of physical vintage LCD screen captures.
- **MediaStore Gallery Export**: Automatically exports saved photos (`Pictures/PixelCam`) and videos (`Movies/PixelCam`) to Android's MediaStore with instant `MediaScannerConnection` indexing for immediate visibility in Photos and Gallery apps.
- **Normal & Retro Modal Photo Preview**: Fullscreen photo preview dialog (`PHOTO PREVIEW` for normal mode, `RETRO LCD PHOTO PREVIEW` for retro mode) accessible via the bottom-left thumbnail box.

---

## 📁 Project Architecture & Codebase Structure

```
PixelCam/
├── app/src/main/java/dev/joshi/pixelcam/
│   ├── MainActivity.kt                      # Main Activity & Retro Permission Prompt Screen
│   ├── ui/
│   │   ├── PixelCamScreen.kt                # Primary Camera Screen & State Coordinator
│   │   ├── components/
│   │   │   ├── CameraViewfinder.kt          # CameraX Live Preview & Video Recording Engine
│   │   │   ├── CameraViewfinderOverlay.kt   # 3x3 Grid, Focus Reticle, Timer & HUD Overlay
│   │   │   ├── CrtScanlines.kt              # CRT Terminal Horizontal Scanline Canvas
│   │   │   ├── MiddleParamsBar.kt           # Camera Parameters Row (Shutter, ISO, EV, WB)
│   │   │   ├── PixelBox.kt                  # Reusable Retro Border Container
│   │   │   ├── PixelShutterButton.kt        # Concentric Shutter / Video Stop Button
│   │   │   ├── SettingsPanel.kt             # Theme (Light/Dark/Sun), Tint & Contrast Modal
│   │   │   ├── TopHeaderBar.kt              # Top Row (Mode, Aspect, Timer, HDR)
│   │   │   └── ZoomArcDial.kt               # 140° Arc Zoom Dial (0.5 - 5X)
│   │   └── theme/
│   │       └── PixelTheme.kt                # Dynamic Theme Engine, Palette & Settings Store
│   └── utils/
│       ├── CameraResolutionUtils.kt         # Hardware Camera Sensor & Resolution Inspector
│       └── PixelArtProcessor.kt             # 4-Shade LCD Palette, Downsampler & MediaStore Exporter
├── build.gradle.kts                         # Root Gradle Configuration
├── gradle/libs.versions.toml                # Gradle Version Catalog
└── README.md                                # Project Documentation
```

---

## 🛠️ Tech Stack & Dependencies

- **Language**: Kotlin 2.0
- **UI Framework**: Jetpack Compose (Material3, Foundation, Graphics, Animations, ViewInterop)
- **Camera Pipeline**: CameraX 1.4.0 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`, `camera-video`)
- **Concurrency**: Kotlin Coroutines & `LaunchedEffect`
- **Build System**: Android Gradle Plugin (AGP 9.5+) & Gradle Version Catalog (`libs.versions.toml`)
- **Target SDK**: Android 15 (API 35) / Minimum SDK: Android 7.0 (API 24)

---

## 📱 Build & Setup Instructions

1. **Clone the Repository**:
   ```bash
   git clone https://github.com/your-username/PixelCam.git
   cd PixelCam
   ```

2. **Open in Android Studio**:
   - Open Android Studio (Ladybug or newer recommended).
   - Allow Gradle to sync dependencies.

3. **Run on Device or Emulator**:
   - Connect an Android device (API 24+) or launch an Android Virtual Device (AVD).
   - Run the `:app` target.
   - Grant **Camera** and **Microphone** permissions when prompted.
