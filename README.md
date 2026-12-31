# GlassFun

Android app for playful glass-bottom optical distortions and funny face effects.

## Current development

- Kotlin, Jetpack Compose Material 3 and CameraX.
- Colorful sticker-based interface with 13 selectable effect presets.
- Gallery photo import, live camera preview, and front/back camera switching.
- Adjustable effect intensity and background-thread bitmap rendering.
- Bundled Google ML Kit face detection with face, eye, nose, lip, and cheek contour extraction.
- Effect-specific distortion focus uses detected facial feature coordinates; a general face-area fallback is retained when a contour is unavailable.

## Development constraints

- Keep the repository without a license file unless the owner explicitly requests one.
- Do not build or publish APK files during development. APK generation is deferred until the owner confirms that development is complete.

## Roadmap

1. Connect CameraX ImageAnalysis to ML Kit with frame throttling and lifecycle-safe cleanup.
2. Render face-aware effects live with a GPU pipeline, retaining a lightweight fallback for entry-level devices.
3. Add effect stacking, movable effect centers, photo export, and video recording.
4. Optimize memory, frame rate, and thermal behavior for entry-level Android devices.
5. Add automated unit and instrumentation coverage when the project build setup is ready.

## Technical direction

ML Kit face detection is bundled so the base face detector is available offline after installation. The current renderer remains a CPU bitmap-warp baseline isolated from the UI; the live analysis and GPU stages are still under development.
