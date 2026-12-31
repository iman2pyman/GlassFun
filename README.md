# GlassFun

Android app for playful glass-bottom optical distortions and funny face effects.

## Current development

- Kotlin, Jetpack Compose Material 3 and CameraX.
- Colorful sticker-based interface with 13 selectable effect presets.
- Gallery photo import, live camera preview, and front/back camera switching.
- Adjustable effect intensity and background-thread bitmap rendering.
- Bundled ML Kit face detection with face, eye, nose, lip, and cheek contour extraction for photo effects.
- CameraX ImageAnalysis now extracts live face bounds plus eye, nose, lip, and cheek contours with ML Kit FAST mode.
- Live analysis uses a 480×360 target, FAST mode, KEEP_ONLY_LATEST backpressure, a dedicated executor, and lifecycle cleanup.
- Camera preview displays a live face-detection indicator.

## Development constraints

- Keep the repository without a license file unless the owner explicitly requests one.
- Do not build or publish APK files during development. APK generation is deferred until the owner confirms that development is complete.

## Roadmap

1. Add real-time GPU face distortion using live face geometry, not only face-presence detection.
2. Add effect stacking, movable effect centers, photo export, and video recording.
3. Optimize memory, frame rate, and thermal behavior for entry-level Android devices.
4. Add automated unit and instrumentation coverage.

## Technical direction

The bundled ML Kit detector supports offline use after installation. Photo effects currently use CPU bitmap warping. Live facial geometry is now available to the preview state; GPU rendering and geometry-driven distortion are the next milestone.
