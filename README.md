# PixelCam 📷🟩

**PixelCam** is a retro matrix-green camera application for Android built using **Jetpack Compose** and **CameraX**.

It faithfully reproduces the nostalgia of vintage GameBoy LCD screens and phosphor green CRT monitors, featuring live camera viewfinders, retro hardware controls, CRT scanline overlays, video recording with live matrix filters, and an on-device pixel-art image processing engine.

---

## 🚀 Key Features & Progress Summary

### 🟢 1. Retro Phosphor LCD & CRT Aesthetic
- **4-Shade Monochromatic Green Palette**:
  - Dark CRT Background (`#0E170D`)
  - Deep Phosphor Green (`#33521E`)
  - Mid-Tone Phosphor Green (`#6E9C34`)
  - Bright Phosphor Green (`#9EC85C`)
- **CRT Scanline Canvas Overlay** (`CrtScanlines`): Draws continuous horizontal monitor scanlines across the interface for an authentic CRT monitor feel.
- **Pixelated Bordered Containers** (`PixelBox`): Reusable retro boxed containers featuring sharp rectangular borders and dark translucent backdrops.

### 📷 2. Real-Time CameraX Viewfinder & Live Matrix Preview
- **CameraX Core Architecture**: Integrated `ProcessCameraProvider`, `Preview`, `ImageCapture`, `VideoCapture`, and `ImageAnalysis`.
- **Fluid Real-Time Live Retro Preview**: Real-time matrix green downsampling (30–60 FPS) directly over the camera viewfinder layer using CameraX `ImageAnalysis`.
- **Dynamic Hardware Resolution Detection** (`CameraResolutionUtils`): Queries active camera sensors to detect actual hardware megapixel limits (e.g. 8MP, 5MP, 2MP) for both rear and selfie cameras.
- **Dynamic Aspect Ratio Switcher**: Live switching between `3:4`, `1:1`, and `16:9` aspect ratios with dynamic viewfinder bounds adaptation.
- **Lens Selection & Selfie Mirroring**: Front/rear camera toggle with automatic front-camera mirroring support.
- **Hardware Torch / Flash Controls**: Flash mode toggle (`OFF`, `ON`, `AUTO`) with active hardware LED torch activation.

### 🎥 3. Video Recording & Retro Video Mode
- **Dual Video Modes**: Supports standard `MODE:VIDEO` and retro filtered `MODE:RETRO VIDEO`.
- **Audio Recording**: Integrated `RECORD_AUDIO` support via CameraX `Recorder`.
- **Live Recording HUD**: Displays a top-center `[ REC 00:00 ]` timer badge with a pulsing indicator.
- **Retro Stop Button**: Shutter button morphs into a retro stop square when recording.

### 🎛️ 4. Retro Camera Controls & HUD
- **Top Header Bar** (`TopHeaderBar`): Mode switcher (`MODE:RETRO`, `MODE:PHOTO`, `MODE:VIDEO`, `MODE:RETRO VIDEO`), aspect ratio switcher, timer option (`OFF`, `3S`, `5S`, `10S`), vector-drawn flash button, and `HDR` toggle.
- **Self-Timer Countdown**: Visual countdown overlay screen (`3`, `2`, `1`) before capturing photos.
- **Interactive Viewfinder HUD** (`CameraViewfinderOverlay`):
  - Phosphor green 3x3 compositional grid.
  - Animated focus reticle (`[ 🔲 ]`) triggered by tap-to-focus gestures.
  - Top-right resolution badge toggle (e.g. `[ 8MP ]`).
  - Bottom-left thumbnail box opening a fullscreen modal preview dialog.
  - Bottom-right 2-arrow circular camera flip button (`[ 🔄 ]`).
- **Camera Parameters Bar** (`MiddleParamsBar`): Row of interactive parameter boxes: Shutter Speed (`1/125`), ISO (`ISO 100`), Exposure Compensation (`EV +0.0`), and White Balance (`WB AUTO`).
- **Semicircular Zoom Arc Dial** (`ZoomArcDial`): Smooth arc dial supporting drag and tap gestures from `0.5X` to `5X` with radial tick marks.
- **Pixel Shutter Button** (`PixelShutterButton`): Tactile concentric shutter button with press animations and a white viewfinder shutter flash effect.

### 👾 5. On-Device Retro LCD Image Processing Engine
- **Nearest-Neighbor Pixelation**: Downscales high-resolution captured photos into low-res pixel matrices before upscaling back with sharp pixel boundaries (`PixelArtProcessor`).
- **4-Shade Matrix Luminance Mapping**: Maps photo luminance to authentic 4-tone GameBoy matrix phosphor green shading.
- **Subpixel LCD Grid Overlay**: Bakes subpixel LCD grid lines directly onto output bitmaps, giving photos the look of physical vintage LCD screen captures.
- **MediaStore Gallery Export**: Automatically exports saved photos (`Pictures/PixelCam`) and videos (`Movies/PixelCam`) to Android's MediaStore with instant `MediaScannerConnection` indexing for immediate visibility in Photos and Gallery apps.
- **Retro Modal Photo Preview**: Fullscreen photo preview dialog accessible via the bottom-left thumbnail box.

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
│   │   │   ├── TopHeaderBar.kt              # Top Navigation Bar & Mode Controls
│   │   │   └── ZoomArcDial.kt               # Semicircular Arc Zoom Dial (0.5X - 5.0X)
│   │   └── theme/
│   │       └── PixelTheme.kt                # Phosphor Matrix Green Color Palette & Typography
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
