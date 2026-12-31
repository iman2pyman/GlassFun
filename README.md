# GlassFun

Android app for playful glass-bottom optical distortions and funny face effects.

## Current development

- Kotlin, Jetpack Compose Material 3 and CameraX.
- Colorful sticker-based interface with 13 selectable effect presets.
- Gallery photo import, live camera preview, and front/back camera switching.
- Adjustable effect intensity and background-thread bitmap rendering.
- Bundled ML Kit face detection with face, eye, nose, lip, and cheek contour extraction for photo effects.
- CameraX preview is routed through an OpenGL ES 2.0 external-texture renderer; CameraX ImageAnalysis extracts live face bounds plus eye, nose, lip, and cheek contours with ML Kit FAST mode.
- Live face geometry now carries analysis-frame dimensions and rotation metadata. Facial focus points are converted back into camera-buffer UV coordinates and passed through the SurfaceTexture transform before GPU distortion.
- Preview `SurfaceRequest` transformation metadata is now observed. Its crop rectangle, output rotation, and front-camera mirroring are applied in the GPU texture-coordinate path.
- Live face focus is mapped between CameraX use cases using the analysis and preview sensor-to-buffer matrices, so differing analysis/preview resolutions and crops no longer rely only on matching normalized coordinates.
- Live analysis uses a 480×360 target, FAST mode, KEEP_ONLY_LATEST backpressure, a dedicated executor, and lifecycle cleanup.
- Camera preview displays a live face-detection indicator.

## Development constraints

- Keep the repository without a license file unless the owner explicitly requests one.
- Do not build or publish APK files during development. APK generation is deferred until the owner confirms that development is complete.

## Roadmap

1. Verify face-to-preview alignment on physical devices across display rotations, crop modes, and front/back cameras; CameraX cross-use-case matrix mapping and GPU output transforms are implemented.
2. Add effect stacking, movable effect centers, photo export, and video recording.
3. Optimize memory, frame rate, and thermal behavior for entry-level Android devices.
4. Add automated unit and instrumentation coverage.

## Technical direction

The bundled ML Kit detector supports offline use after installation. Photo effects currently use CPU bitmap warping. The live camera is rendered through OpenGL ES and face-centered distortion is connected using rotation-aware UV mapping plus CameraX crop and mirroring metadata. Physical-device visual verification remains outstanding.
