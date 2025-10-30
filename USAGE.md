# How to Use

This guide explains how to build and run the Android app (Camera + JNI + OpenCV + OpenGL ES) and the Web viewer (TypeScript) in this project.

## Android App

### Prerequisites
- Android Studio (latest)
- Android SDK Platform 34
- Android NDK + CMake installed via SDK Manager
- Android device with camera (USB debugging enabled)
- Optional (for real OpenCV processing): OpenCV Android SDK and the `OPENCV_ANDROID_SDK` environment variable set to the extracted SDK path

### 1) Open the Project
- In Android Studio, choose "Open" and select the `app/` directory.

### 2) Configure OpenCV (Optional)
If you want native Canny/Grayscale using OpenCV instead of the fallback test pattern:
- Download the OpenCV Android SDK and extract it, e.g. `/opt/OpenCV-android-sdk`.
- Export the environment variable before building:
  - Linux/macOS:
    - `export OPENCV_ANDROID_SDK=/absolute/path/to/OpenCV-android-sdk`

The build will import `libopencv_java4.so` for your device ABI.

### 3) Build and Run
- Select a connected device.
- Click Run. The app will request camera permission on first launch.

### 4) Controls & On-Screen Info
- Toggle button: switches between "Canny" and "Gray" modes (native flag).
- FPS & Resolution: Updates once per second with the current frames-per-second and frame size. Also shows `(OpenCV)` or `(no OpenCV)` depending on whether the native layer has OpenCV available.

### 5) What You Should See
- The camera feed processed to grayscale or edges.
- Smooth rendering (aiming for 10–15+ FPS depending on device).

### Troubleshooting
- Build fails with OpenCV errors: Ensure `OPENCV_ANDROID_SDK` points to the correct extracted SDK folder (the one containing `sdk/native/jni/include`). Clean/rebuild the project.
- Black screen/no frames: Some devices require different YUV plane handling. Re-run; if persistent, try another resolution by adjusting the `ImageReader` size selection.
- App crashes on startup: Verify camera permission granted and a real device is selected (emulators may not provide a usable camera).

---

## Web Viewer

### Prerequisites
- Node.js 18+

### 1) Build
```
cd web
npm run build
```
This compiles TypeScript to `web/dist`.

### 2) Run
- Open `web/index.html` in a browser using any static file server (or just open the file).
- You will see a sample base64 image and an updating FPS label.

### 3) Replacing the Sample Frame (Optional)
- Replace the base64 string in `web/src/main.ts` with an image you export from Android (PNG base64). Rebuild (`npm run build`) and refresh the page.

### Troubleshooting
- If `npm run build` fails: ensure Node.js is installed and the `typescript` dependency exists (already vendored into `web/package.json`).

---

## Project Layout (Quick Reference)
- `app/`: Android Java app (Camera2 + JNI + OpenGL ES)
- `app/src/main/cpp`: Native C++ code (OpenCV optional)
- `app/src/main/java/com/example/edgedemo/gl`: OpenGL renderer classes
- `web/`: TypeScript web viewer

For architecture details, see `README.md`.
