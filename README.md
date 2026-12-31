# GlassFun

Android app for hilarious glass-bottom optical distortions and playful face effects.

## Current development status

- Kotlin + Jetpack Compose interface.
- CameraX live camera preview.
- Gallery image selection.
- First CPU bitmap distortion renderer with 12 effect profiles.
- Effect intensity control and background-thread image processing.
- No face-landmark tracking or live-camera effect rendering yet.

## Development constraints

- Keep the repository without a license file unless the owner explicitly requests one.
- Do not build or publish APK files during development. APK generation is deferred until the owner confirms that development is complete.

## Roadmap

1. Add face landmark detection and face-region-aware effect placement.
2. Connect the renderer to live camera frames using an efficient GPU pipeline.
3. Add movable effect centers and combine multiple effects.
4. Add photo export and video recording.
5. Optimize memory, frame rate, and thermal behavior for entry-level Android devices.

## Technical direction

The current bitmap renderer is a lightweight CPU baseline. It is intentionally isolated from the UI so it can later be replaced or complemented by GPU shaders without changing the effect-selection experience.
