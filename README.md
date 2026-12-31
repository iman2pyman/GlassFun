# GlassFun

Android app for playful glass-bottom optical distortions and funny face effects.

## Current development

- Kotlin, Jetpack Compose Material 3 and CameraX.
- Colorful sticker-based interface with 13 selectable effect presets.
- Gallery photo import, live camera preview, and front/back camera switching.
- Adjustable effect intensity and background-thread bitmap rendering.
- Bundled Google ML Kit face detection with facial contours and landmarks.
- Face-aware effect positioning when a face is detected; generic glass distortion fallback otherwise.

## Development constraints

- Keep the repository without a license file unless the owner explicitly requests one.
- Do not build or publish APK files during development. APK generation is deferred until the owner confirms that development is complete.

## Roadmap

1. Use face contours to position each distortion around the eyes, nose, cheeks, forehead, and mouth.
2. Connect CameraX image analysis to the detector and renderer for live effects.
3. Replace the CPU baseline with GPU-based rendering where device capability allows.
4. Add effect stacking, movable effect centers, photo export, and video recording.
5. Optimize memory, frame rate, and thermal behavior for entry-level Android devices.

## Technical direction

ML Kit face detection is bundled so the base face detector is available offline after installation. The current renderer is a CPU baseline isolated from the UI; a GPU pipeline can be introduced without replacing the effect-selection interface.
