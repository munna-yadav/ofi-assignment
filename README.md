# Real-Time Edge Detection Viewer

## Directory Structure

- /app : Android Java code (camera UI, JNI bridge, GL renderer usage)
- /jni : (kept empty in build; native code lives under app/src/main/cpp)
- /gl  : Notes about GL module; actual source is under app/src/main/java/com/example/edgedemo/gl
- /web : TypeScript web viewer

## Features
- Android (Java):
  - Camera permission flow
  - JNI bridge to native C++ processor
  - OpenGL ES 2.0 renderer (GLSurfaceView) draws RGBA frames
  - Toggle between Canny and Grayscale modes
  - FPS + resolution overlay
- Native (C++ with optional OpenCV):
  - Canny and Grayscale path (uses OpenCV if available)
  - Fallback to synthetic test pattern if OpenCV SDK not provided
- Web (TypeScript):
  - Minimal viewer for displaying a base64 frame
  - Text overlay updating FPS/resolution

## Setup

### Prerequisites
- Android Studio (latest), Android SDK platform 34, NDK installed
- OpenCV Android SDK (optional for real processing): set environment variable `OPENCV_ANDROID_SDK` to the SDK root (e.g., `/path/to/OpenCV-android-sdk`).

### Android Build & Run
1. Open `app/` as an Android Studio project.
2. Ensure NDK is installed. Gradle will pick up `CMakeLists.txt` and build `native-lib`.
3. (Optional) For OpenCV linkage, export before build:
   - Linux/macOS: `export OPENCV_ANDROID_SDK=/absolute/path/to/OpenCV-android-sdk`
4. Build and run on a device.

Notes:
- Current implementation demonstrates the full pipeline (JNI -> RGBA -> OpenGL) using actual camera frames. If OpenCV is not provided, a fallback test pattern path exists in native code.

### Web Viewer
1. Install deps (already vendored typescript):
   - `cd web`
   - `npm run build`
2. Open `web/index.html` in a browser (served via your preferred static server) to view the dummy frame and stats.

## Usage Guide
For step-by-step instructions, see `USAGE.md`.

## Architecture Overview
- Java (Android): `MainActivity` owns UI and a render loop feeding `GLFrameView` with RGBA buffers produced via JNI. Camera frames are captured using `ImageReader` (YUV_420_888) and passed to native.
- JNI (C++): `native-lib.cpp` exposes `nativeProcessYuvToRgba` and `nativeSetUseCanny`.
- OpenCV: If `OPENCV_ANDROID_SDK` is defined, CMake imports `libopencv_java4.so` and includes headers; processing uses Canny/Grayscale in OpenCV.
- OpenGL: `GLFrameView` + `GLFrameRenderer` manage shader program and a 2D texture, updated per frame.

## Screenshots/GIFs
- Add device screenshots/GIFs here after running on hardware.

## Notes
- The Android package uses Java to match requirements.
- Commit history reflects modular, incremental steps per feature.
