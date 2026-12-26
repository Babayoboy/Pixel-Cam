# PixelCam 📟🟩

**Your phone's camera, but it's 1998 and it lives inside a Game Boy.**

PixelCam is an Android camera app that turns the world into chunky, glowing, four-shade green pixels. Point it at your cat, your lunch or your questionable life choices, and it will make them look like a lost level from a handheld game. Built with Jetpack Compose and CameraX.

---

## ✨ What can it do?

### 🟢 Looks like a tiny phosphor screen
- **Three themes:** Dark (the default), Light (classic olive LCD) and **SUN**, which flips itself between light and dark depending on the time of day. Fancy.
- **Green Tint and Contrast sliders** (0 to 10) so you can dial in exactly how toxic-green you want your life. Your settings are remembered.
- CRT/LCD grid lines and chunky pixel-bordered buttons everywhere, because details matter.

### 📷 A real camera under the hood
- **Live pixelated preview.** You see the retro look *before* you press the shutter, not after.
- **Pixel size selector:** tap the badge in the top right to cycle `MAX` → `PX:1` → ... → `PX:5`. `MAX` is your camera at full resolution. `PX:5` is basically abstract art.
- **Tap to focus** (and meter exposure) anywhere on the viewfinder.
- **Aspect ratios:** `3:4`, `1:1` and `16:9`.
- **Front and rear cameras**, with flash modes `OFF`, `ON` and `AUTO`.
- **Self-timer:** 3, 5 or 10 seconds, with a big dramatic countdown.
- **Zoom dial:** a satisfying arc from `0.5X` to `5X`.

### 🎛️ Manual controls for camera nerds
Shutter speed, ISO, exposure compensation, white balance and HDR, all within thumb's reach. Support depends on your phone's hardware, so some devices will be happier than others.

### 🎥 Video, but make it retro
Record normal video or **Retro Video** with the green filter applied live, complete with audio and a blinking `REC` timer.

### 👾 The pixel-art engine
- Nearest-neighbour pixelation, so edges stay crisp and blocky.
- Four-tone Game Boy style shading.
- A subtle LCD grid baked right into your photos.
- Saved straight to your gallery: photos in `Pictures/PixelCam`, videos in `Movies/PixelCam`.

---

## 🛠️ Built with

- **Kotlin** + **Jetpack Compose** (Material3)
- **CameraX 1.4.0** (core, Camera2, lifecycle, view, video)
- Coroutines for all the smooth stuff
- Android Gradle Plugin + a Gradle version catalog
- **Min SDK 26** (Android 8.0) · **Target SDK 35** (Android 15)

---

## 🚀 Get it running

1. **Clone it**
   ```bash
   git clone https://github.com/Babayoboy/Pixel-Cam.git
   cd Pixel-Cam
   ```
2. **Open it in Android Studio** (a recent version) and let Gradle sync. Go stretch while it thinks.
3. **Run the `app` target** on a real phone or an emulator.
4. **Say yes** to the Camera and Microphone permission prompts. The camera is a bit useless without them.

---

## 🗺️ Where things live

```
app/src/main/java/dev/joshi/pixelcam/
├── MainActivity.kt              # Entry point + permission screen
├── ui/
│   ├── PixelCamScreen.kt        # The main screen, the brain of the operation
│   ├── components/              # Viewfinder, overlay, shutter, zoom dial, settings...
│   └── theme/PixelTheme.kt      # Themes, colors and saved settings
└── utils/
    └── PixelArtProcessor.kt     # The pixelating, green-ifying magic
```

---

## 🐛 Known quirks

- The shutter speed control may not behave the same on every phone.
- You might notice some lag in the live preview, especially at higher resolutions. We're working on it. Probably.

Found something else broken? [Open an issue](https://github.com/Babayoboy/Pixel-Cam/issues) and tell us all about it.

---

## 📜 License

MIT. Do cool stuff with it. See [LICENSE](LICENSE) for the legal bits.

---

*Made with way too much green.* 🟩
