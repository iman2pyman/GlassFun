# GlassFun

Android app for hilarious glass-bottom optical distortions, funny face effects, and real-time camera filters.

## Current foundation

- Kotlin + Jetpack Compose
- CameraX live preview (front camera by default)
- Image selection from the device gallery
- Initial effect selector UI (effect rendering is the next development milestone)
- GitHub Actions workflow for building a debug APK

## Build

Requires JDK 17 and Android SDK 36.

```bash
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Roadmap

1. Implement face landmark detection.
2. Add GPU-based face and glass distortion effects.
3. Add intensity controls and effect composition.
4. Add image export and video recording.
5. Optimize camera and rendering for entry-level Android devices.
