# PixelCam 📷🟩

**PixelCam** is a retro-inspired matrix green camera application for Android built with modern **Jetpack Compose** and **CameraX**. 

It accurately replicates the aesthetic of vintage GameBoy and matrix phosphor LCD screens, featuring live camera viewfinders, custom retro control widgets, CRT scanline effects, and an on-device pixel-art image processing engine.

---

## 📸 Progress Summary & Features

### 🟢 1. Retro Phosphor Green Theme & CRT Visuals
- **Custom Color Scheme**: Monochrome matrix green (`#9EC85C`), dark CRT terminal background (`#0E170D`), and dim grid tones.
- **CRT Scanlines**: Overlay canvas component (`CrtScanlines`) rendering continuous horizontal CRT monitor scanlines across the UI.
- **Pixelated Line Containers**: Reusable retro boxed container (`PixelBox`) with sharp rectangular borders.

### 📷 2. CameraX Viewfinder & Framed Bounds
- **CameraX Integration**: Live camera preview backed by `ProcessCameraProvider`, `Preview`, and `ImageCapture`.
- **Bounded Viewfinder**: Fixed 3:4 aspect ratio viewfinder box with a 1.5dp green outline, clipped strictly to prevent overflow.
- **HUD & Touch Controls**:
  - **3x3 Grid Overlay**: Drawn in phosphor green across the viewfinder.
  - **Animated Focus Reticle**: Floating square focus reticle `[ 🔲 ]` triggered by tap-to-focus gestures.
  - **Resolution Badge**: Top-right `[ 12MP ]` toggle badge.
  - **Thumbnail Box**: Bottom-left `[ ⏹ ]` thumbnail preview box.
  - **Camera Switch Box**: Bottom-right `[ 🔄 ]` front/rear camera flip button.

### 🎛️ 3. Top Navbar & Camera Controls
- **Top Bar**: Mode switcher (`[ MODE:RETRO ]`, `[ MODE:PHOTO ]`, `[ MODE:VIDEO ]`, `[ MODE:RETRO VIDEO ]`), vector-drawn retro flash icon button `[ ✳\ ]` with hardware torch LED activation, and `[ HDR ]` toggle.
- **Video Recording**: Functional Video Mode & Retro Video Mode (`MODE:RETRO VIDEO`) with green phosphor CRT overlay, live recording timer (`[ REC 00:00 ]`), audio recording, and retro stop shutter button toggle.
- **Parameters Bar**: Row of 4 interactive parameter boxes: `[ 1/125 ]`, `[ ISO 100 ]`, `[ EV +0.0 ]`, `[ WB AUTO ]`.
- **Zoom Arc Dial**: Interactive semicircular arc dial from `0.5X` to `5X` with radial tick marks and gesture support (`ZoomArcDial`).
- **Shutter Button**: Concentric circular shutter button (`PixelShutterButton`) with tactile press animation and white shutter flash effect.

### 👾 4. On-Device Retro LCD Image Processing Engine
- **Nearest-Neighbor Pixelation**: Downsamples captured photos into blocky pixel resolutions (140px–360px grid) and upscales back with sharp pixel edges.
- **4-Shade Matrix LCD Palette**: Maps pixel luminance to authentic 4-tone GameBoy/Matrix phosphor green shading.
- **Baked Subpixel LCD Grid**: Draws a subpixel grid mask directly onto the saved bitmap file so photos look like vintage LCD screen captures wherever they are viewed.
- **MediaStore Gallery Export**: Automatically exports saved retro photos to `Pictures/PixelCam` and videos to `Movies/PixelCam` in system MediaStore, instantly visible in the device's Photos & Gallery apps.
- **Photo Viewer Modal**: Fullscreen retro preview dialog accessible from the bottom-left thumbnail button.

### 🛡️ 5. Permission & System Insets
- **Runtime Camera Permission**: Styled retro matrix permission prompt screen (`CameraPermissionWrapper`).
- **Status Bar Insets**: `statusBarsPadding()` and top margin spacing to keep controls comfortably below the device status bar.

---

## 📁 Codebase Structure

```
PixelCam/
├── app/src/main/java/dev/joshi/pixelcam/
│   ├── MainActivity.kt                      # Entry Activity & Runtime Camera Permission Prompt
│   ├── camera/                              # CameraX helpers
│   ├── utils/
│   │   └── PixelArtProcessor.kt            # Bitmap Downsampler, 4-Shade Palette Mapper & LCD Grid Engine
│   └── ui/
│       ├── PixelCamScreen.kt                # Main Camera UI Layout
│       ├── components/
│       │   ├── CameraViewfinder.kt         # CameraX Live Preview Surface
│       │   ├── CameraViewfinderOverlay.kt  # 3x3 Grid, Focus Reticle & Corner Buttons
│       │   ├── CrtScanlines.kt             # CRT Terminal Scanline Canvas Overlay
│       │   ├── MiddleParamsBar.kt          # Camera Parameter Row (Shutter, ISO, EV, WB)
│       │   ├── PixelBox.kt                 # Retro Border Container
│       │   ├── PixelShutterButton.kt       # Circular Shutter Button
│       │   ├── TopHeaderBar.kt             # Top Navbar with Mode & Vector Flash Button
│       │   └── ZoomArcDial.kt              # Semicircular Arc Zoom Dial (0.5X - 5X)
│       └── theme/
│           └── PixelTheme.kt               # Matrix Green Colors & Monospace Typography
├── build.gradle.kts                         # Root Gradle Build Configuration
├── gradle/libs.versions.toml                # Dependencies Version Catalog
└── README.md                                # Project Documentation
```

---

## 🛠️ Tech Stack & Dependencies

- **Language**: Kotlin 2.0
- **UI Framework**: Jetpack Compose (Material3, Foundation, Graphics, Tooling)
- **Camera Pipeline**: CameraX 1.4.0 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`)
- **Metadata**: ExifInterface 1.3.7
- **Build System**: Android Gradle Plugin (AGP 9.5+) with Gradle Version Catalog
