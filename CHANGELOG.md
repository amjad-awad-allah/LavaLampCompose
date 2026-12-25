# Changelog

## [v3.3.0] - 2026-12-26
- **Logo**: `LavaLogo` gathers its blobs into the shape of a logo or an icon and melts it again.

## [v3.2.0] - Released with 3.3.0
- **Liquid controls**: `LavaSwitch`, `LavaSlider`, and `LavaNavigationBar`.
- **Split choice**: `LavaSplitChoice` decides between two things, such as answering or declining a call, by pulling a drop of one liquid into the other.
- **Floating menu**: `LavaFloatingMenu` splits into a drop for each action.
- **PIN field**: a drop falls into `LavaPinField` with each digit.

## [v3.1.0] - Released with 3.3.0
- **Screen transition**: `LavaTransition` changes from one screen to the next behind a wave of liquid.
- **Pull to refresh**: `LavaPullToRefresh` stretches a drop from the edge of a list until it comes off.

## [v3.0.0] - Released with 3.3.0
- **Grouped parameters**: `LavaLamp` takes `appearance`, `physics`, `image`, `audio`, `particles`, and `colorMixing` instead of 16 separate parameters. The parameters of 2.x are deprecated and will be removed in 4.0.
- **Same look on every screen**: Blob sizes, speeds, and melting follow the screen density. Before, they were fixed in pixels, so blobs looked larger on screens with a low density and smaller on those with a high one.
- **Smaller public API**: `LavaBlob` and `LavaParticle` are internal now. Nothing accepted or returned them.
- **Liquid image**: `LavaFluidImage` bends the image as one smooth surface instead of moving rectangular slices, which tore it apart. `blobCount` has no effect on it anymore, and a `restorationStrength` of 0 leaves the image the way it was bent.
- **Shaking**: The parts of a blob that was split by a shake melt together again after a moment, so every shake is visible and not only the first.

## [v2.8.0] - Released with 3.3.0

**New**
- **Loading indicator**: `LavaLoadingIndicator`, with or without a known progress.
- **Button**: `LavaButton`, filled with liquid that reacts to the finger, with legible colors from any palette.
- **Card**: `LavaCard`, a container with slow liquid behind its content that stops when it is scrolled off the screen.
- **Theme colors**: New `colors` parameter and `LavaLampColors`, so the lamp can follow the app theme, including light backgrounds.
- **Control from code**: `rememberLavaLampState()` pauses and resumes the lamp, adds blobs, shakes, and resets it. A paused lamp requests no frames.
- **Adaptive quality**: New `quality` parameter. By default the lamp saves energy in battery saver mode, on a hot device, and when frames are late.

**Changed**
- **Livelier flow**: Blobs wander on paths of their own, meet, melt together, and part again, instead of gathering in one dense lump. In the glass bottle they circulate instead of collecting at the top.
- **Smaller blobs**: About 10% smaller on a full screen and up to 40% in small containers.
- **Smooth color changes**: Switching style or colors fades over 0.6 seconds instead of jumping.
- **Dependencies**: Compose UI is exposed as an `api` dependency, and the unused Material 3 dependency was removed.
- **Internals**: The simulation, drawing, and effects are separate from the `LavaLamp` composable. CI checks the public API for unintended changes.

**Fixed**
- **Gravity while holding the device**: Vertical tilt is measured relative to the resting posture, so an upright device no longer pushes blobs against `gravityMode`. Raising the device lets the liquid flow down, and tilt follows the screen orientation.
- **Touch**: Liquid follows a finger held below it. Tapping a blob no longer replaces it with its smaller daughter droplet, additional fingers no longer make blobs jump, and disabling `interactive` mid-touch releases the blob.
- **Pinch-off**: The neck now snaps at the documented `2.3f` ratio and flings the daughter instead of the parent. Dividing conserves the amount of liquid and is limited, so dragging no longer adds blobs without end.
- **`targetFps`**: Fixed displays running slightly above 60 Hz dropping to 30 FPS, and 90/144 Hz displays missing the target.
- **`shaderConfig`**: Refraction, specular, and light changes now apply immediately at runtime (API 33+).
- **Micro-particles**: Now visible on API 31+, where the metaball blur used to erase them.
- **`fluidImage`**: Slices settle exactly on the source image, any `blobCount` covers it without holes, and removing the image restores the regular blobs.
- **Runtime changes**: `enableColorMixing` and `colorMixingRate` can be changed while running, and shaking no longer splits an image that was loaded late.
- **Frame-rate independent physics**: Blobs move at the same pace at any `targetFps`.
- **Narrow glass bottles**: Blobs wider than the glass rest in the middle instead of jittering between the walls.
- **`reducedMotion`**: Now also disables visible breathing, `pulseSpeed`, and device tilt.
- **`audioInfluence`**: `0f` now fully disables audio reactivity, and movement only speeds up while there is sound.
- **Shader edges**: Blob edges are now smooth instead of jagged, because the shader returns premultiplied colors.
- **`LavaAudioProcessor`**: Handles an unavailable or lost microphone without crashing or spinning, `stop()` no longer blocks the calling thread, and bands return to `0` when recording stops.
- **Documentation**: Clarified what `flowIntensity`, `viscosity`, `pulseSpeed`, `noiseOverlay`, and `LavaMode.Png` do.
- **Crash fix**: An empty `customColors` list falls back to the style colors.

## [v2.6.0] - 2026-07-04
- **Maven Central Release**: Officially published and available on Maven Central under coordinates `io.github.amjad-awad-allah:LavaLampCompose:2.6.0`.
- **Framerate Limiting (`targetFps`)**: Added API parameter to limit frame rate (e.g. to 30 FPS) to reduce battery and GPU/CPU consumption, especially on 120Hz screens.
- **Accessibility Reduced Motion (`reducedMotion`)**: Added API parameter to disable rapid movements, pulsing scale breathing, and shake-splitting for users with motion sensitivity.
- **Zero-Recomposition Drag**: Replaced Compose state touch tracking with `LavaTouchHolder` volatile references, eliminating recomposition during interactive drags.
- **RenderEffect Shader Optimization**: Decoupled uniform updates from `RenderEffect` chain rebuilds, updating refraction strength and specular properties directly on the GPU shader.
- **Draw Allocation & GC Optimizations**: Cached Cap/Base gradients and individual blob radial gradient brushes, avoiding object instantiations during draw phases.
- **Memory Safety & Loop Speed**: Defer-registered list additions/removals and updated physics and drawing loops to index-based iteration, eliminating per-frame Iterator allocations.
- **SPH Particle Pruning**: Applied squared-distance boundary check in particle physics interaction loops, avoiding unnecessary square root operations.

## [v2.5.9] - 2026-06-17
- **Performance & Allocation Optimization**: Cached metaball render effect chains, glass path assets, and metallic gradients.
- **HSV ThreadLocal Optimization**: Added `ThreadLocal` scratch arrays to eliminate per-pair `FloatArray` allocations inside the color mixing loop.
- **Lifecycle Privacy Safe**: Automatically pauses audio processor recording and sensor updates when application lifecycle transitions to `ON_PAUSE`.
- **Audio Thread ANR Prevented**: Prevented background audio thread blocking on thread joins by releasing native `AudioRecord` resources first.
- **SPH & Scale Boundaries**: Rescaled physics SPH loop parameters with `blobScale` to prevent overlapping visual collisions.
- **Bottle Neck Jitter Fixed**: Clamped radius boundary width inputs to prevent bounce jitter/oscillation on large blobs or narrow bottles.
- **Container Mode Default Change**: Switched default `containerMode` from `LavaContainerMode.GLASS_BOTTLE` to `LavaContainerMode.AMBIENT_BACKGROUND`.
- **Code Clean-up**: Removed obsolete `LavaLampComponent.kt`.

## [v2.5.8] - 2026-04-09
- **Root Stability Fix**: Aligned all dependencies with stable versions.
- **Target SDK**: Validated with SDK 35 and Compose BOM `2025.02.00`.
- **JitPack Deployment**: Optimized for reproducible builds on remote CI environments.

## [v2.5.7] - 2026-04-09
- **Plugin Fix**: Explicitly added missing `kotlin-android` plugin to build files for script compilation.
- **Stability**: Fixed `kotlinOptions` unresolved references.

## [v2.5.6] - 2026-02-16
- **Build Fix**: Resolved Kotlin script compilation error in `build.gradle.kts`.
- **Compatibility**: Verified builds with Gradle 9.4.1.

## [v2.5.5] - 2026-02-09
- **JVM Upgrade**: Configured Java 17 / JVM Target 17.
- **Gradle 9 Compatibility**: Configured for Gradle 9.x compatibility.

## [v2.5.4] - 2026-01-06
- **Sync Fix**: Internal build synchronization adjustments.

## [v2.5.3] - 2025-09-30
- **Compatibility Fix**: Standardized `compileSdk` and `targetSdk` on 35 for stable toolchain compatibility.
- **AGP Baseline**: Set minimum Android Gradle Plugin requirement to 8.7.3.

## [v2.5.1] - 2025-09-07
- **Build Fix**: Fixed Kotlin DSL syntax in `build.gradle.kts` for `singleVariant`.
- **Publishing**: Configured `maven-publish` plugin for artifact generation.

## [v2.5.0] - 2025-08-20
- **Audio-Reactive Mode**: Real-time audio-driven viscous physics modulating bubble scale, speed, and visual dynamics.
- **Ambient Micro-Particles**: Integrated glowing neon dust layer that reacts to fluid currents, gravity, and touch.
- **Liquid Image Warp Polish**: Slices textures into a continuous fluid grid with spring-mass restoration.
- **Microphone Decoupling**: Core library decoupled from microphone permissions; accepts numerical frequency bands directly.
- **Developer DX**: Added KDoc documentation and parameter validation checks.

## [v2.0.0] - 2025-05-19
- **SPH Physics**: Unified Volumetric SPH Cohesion Physics Engine.
- **LavaContainerMode API**: Added support for full-screen ambient backgrounds without the bottle container.
- **Gravity Inversion**: Added `lampRotation` API for inverting fluid flow.
- **Showcase Companion App**: Full interactive showcase app module.

---

## Upgrading to 3.0

Code written for 2.8 builds with warnings only, and Android Studio can convert it. See the [migration guide](docs/migration-3.0.md).

## Upgrading from 2.6

No code changes are needed, and libraries compiled against 2.6 keep working. These defaults look or behave differently:

- **Blob size**: Blobs are smaller, most of all in small containers. Raise `blobScale` to get closer to the previous size.
- **Flow**: Blobs spread out and wander instead of gathering in one lump.
- **Quality**: The lamp may lower its frame rate and resolution to save energy. Pass `quality = LavaQuality.HIGH` to turn this off.
