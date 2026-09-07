# Compose Runtime & Performance Audit — LavaLampCompose

## 1. Executive Summary
This document records the comprehensive static performance audit and Compose runtime analysis conducted during **Phase 7** for `LavaLampCompose`.

The evaluation focused on:
1. Compose recomposition scope and snapshot state read boundaries.
2. VSYNC frame clock synchronization and simulation loop efficiency.
3. Garbage collection pressure and memory allocation in continuous 60/120Hz hot paths.
4. AGSL shader compilation, uniform transmission, and `RenderEffect` lifecycle.
5. Sensor event batching, threading, and audio DSP pipeline performance.

**Audit Conclusion:**
The baseline architecture exhibits zero-allocation hot paths in its physics integration loop, leverages hardware VSYNC throttling via `withFrameNanos`, avoids recomposition during animation by isolating `time` state reads to the `Canvas` `DrawScope`, and caches expensive AGSL and native paint resources. No speculative micro-optimizations were introduced, fully complying with the "Measure -> Identify -> Propose -> Change only when justified -> Verify" principle.

---

## 2. Compose Recomposition & State Reads

### 2.1 State Read Isolation
- **Observation:** In Jetpack Compose, state reads inside layout/composable scopes trigger recomposition, whereas state reads inside `DrawScope` or `Modifier.graphicsLayer` trigger only draw or layout invalidations.
- **Implementation:**
  - The animation time state:
    ```kotlin
    var time by remember { mutableFloatStateOf(0f) }
    ```
  - Mutated strictly inside `LaunchedEffect(lifecycleOwner, blobs)`:
    ```kotlin
    time += delta
    ```
  - Read **exclusively** within the `Canvas` draw lambda:
    ```kotlin
    val drawTime = time
    val pulseFactor = if (pulseSpeed > 0f) (1f + 0.15f * sin(time * pulseSpeed)) else 1f
    ```
- **Result:** Updating `time` every frame does **not** trigger recomposition of `LavaLamp`. Only the metaball Canvas draw phase is invalidated and executed.

### 2.2 Dynamic Input Handling (rememberUpdatedState)
- The composable accepts dynamic collections and configurations:
  - `obstacles: List<Rect>`
  - `audioFrequencyBands: List<Float>`
  - `physicsConfig: LavaPhysicsConfig`
  - `gravityMode: LavaGravity`
- **Audit:**
  These parameters are wrapped in `rememberUpdatedState`:
  ```kotlin
  val currentObstacles by rememberUpdatedState(obstacles)
  val currentAudioBands by rememberUpdatedState(audioFrequencyBands)
  ```
- **Finding:** Because `obstacles` and `audioFrequencyBands` are not keys in `LaunchedEffect(lifecycleOwner, blobs)`, rapid updates to obstacle bounds or audio frequency spectrums **do not restart** the physics coroutine or frame loop. The simulation smoothly incorporates the newest values on the next frame tick.

---

## 3. Simulation & Frame Loop Architecture

### 3.1 Frame Clock Synchronization
- The physics engine coroutine uses `withFrameNanos`:
  ```kotlin
  val currentTime = withFrameNanos { it }
  ```
  This ties computation directly to the Android Choreographer display VSYNC pulses.

### 3.2 Target FPS Throttling & Battery Conservation
- Frame pacing is handled through:
  ```kotlin
  val targetFpsVal = currentTargetFps.coerceAtLeast(1)
  val frameIntervalNanos = 1_000_000_000L / targetFpsVal
  if (accumulatedTimeNanos < frameIntervalNanos) {
      val remainingMillis = (frameIntervalNanos - accumulatedTimeNanos) / 1_000_000L
      if (remainingMillis >= 3L) {
          kotlinx.coroutines.delay(remainingMillis - 1L)
      }
      continue
  }
  ```
- **Finding:** If running on a 120Hz display with `targetFps = 60` (or `targetFps = 30`), excess frames are skipped and the coroutine cooperatively suspends via `delay()`, reducing CPU and battery consumption.

### 3.3 Lifecycle Safety
- Simulation runs inside:
  ```kotlin
  lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED)
  ```
- **Finding:** When the activity/fragment is backgrounded or hidden, the simulation coroutine pauses immediately, releasing Choreographer frame callbacks.

---

## 4. Allocation Audit in Hot Paths

### 4.1 Physics Loop
- **Iterators:** All particle and blob loops use primitive indexed iteration:
  `for (i in 0 until activeCount)`, `for (j in i + 1 until activeCount)`, and `for (oIdx in 0 until obstaclesCount)`.
  Zero iterator objects (`java.util.Iterator`) are created.
- **Vector & Math Operations:** Calculations in `LavaPhysicsMath` use primitive floats and in-place component updates on `LavaBlob` and `LavaParticle`.
- **HSV Color Interpolation:** `blendColorsHSV` and `lerpColorHSV` in `LavaShader.kt` use `ThreadLocal<FloatArray>` scratch buffers (`hsvScratchA` and `hsvScratchB`), avoiding per-pair `FloatArray` allocations during color mixing.

### 4.2 Rendering Hot Path
- **Cached Glass Paths:** `glassPath`, `basePath`, and `capPath` are remembered by `size` (`remember(size)`), rebuilt only upon component resize.
- **Brushes:**
  - `bottomPoolBrush` and `topPoolBrush` are remembered by `(activeColors, size)`.
  - `metallicBrush` is remembered by `size`.
  - Individual blob radial gradient brushes (`blob.cachedBrush`) are cached on the `LavaBlob` instance and only reallocated when the thermal/audio color delta exceeds `0.015f`.
- **Noise Overlay:** `noiseBitmap` and `noisePaint` are remembered by `noiseOverlay` and use `Bitmap.Config.ALPHA_8` (1 byte per pixel) with native repeat shaders.

---

## 5. AGSL & Shader Pipeline

- **Source Code Integrity:** `AGSL_SHADER` remains byte-for-byte identical to baseline.
- **Shader Compilation:** `android.graphics.RuntimeShader` is constructed inside `remember(shaderConfig.enabled)` only when enabled on API >= 33.
- **Uniform Updates:** Uniform updates (`threshold`, `refractionStrength`, `lightDir`, `specularIntensity`, etc.) are triggered through `LaunchedEffect` keys, executing only when configuration properties mutate, rather than per frame inside `graphicsLayer`.
- **RenderEffect Chain:** `cachedMetaballRenderEffect` is remembered by `(viscosity, shaderConfig.enabled, fluidImage == null, runtimeShader)` and referenced inside `graphicsLayerScope`, avoiding chain recreation during drawing.

---

## 6. Sensors & Audio

### 6.1 Accelerometer / Gyroscope
- Registered via `SensorManager.SENSOR_DELAY_UI` (~60ms interval).
- Updates write directly to primitive fields of `LavaSensorHolder` (`tiltX`, `tiltY`, `shakeTriggered`).
- Shake jerk calculation is throttled to 90ms intervals.
- Registration uses `repeatOnLifecycle(Lifecycle.State.RESUMED)` with zero recomposition triggers.

### 6.2 LavaAudioProcessor
- Buffer allocation: A single `ShortArray(bufferSize)` is allocated upon thread start.
- Signal Processing: `analyzeAudio` performs in-place low-pass, band-pass, and high-pass filtering without intermediate heap collections.
- Threading: Daemon thread configured with `THREAD_PRIORITY_BACKGROUND`.

---

## 7. Compose Stability Analysis

### 7.1 Parameter Stability Review
| Parameter / Type | Stability Status | Notes |
|---|---|---|
| Primitives (`blobCount`, `speed`, `reducedMotion`, etc.) | **Stable** | Standard Kotlin value types |
| Enums (`LavaGravity`, `LavaViscosity`, etc.) | **Stable** | Standard Kotlin enums |
| `LavaPhysicsConfig` | **Stable** | Data class with primitive `val` fields |
| `LavaShaderConfig` | **Stable** | Data class with primitive `val` fields |
| `LavaMode.Vector` | **Unstable** | Contains `customColors: List<Color>?` |
| `LavaMode.Png` | **Unstable** | Contains `images: List<ImageBitmap>` |
| `obstacles: List<Rect>` | **Unstable** | Standard `List` interface |
| `audioFrequencyBands: List<Float>` | **Unstable** | Standard `List` interface |

### 7.2 Recommendations for Future API Evolution (Post-Freeze)
- When public API freeze is relaxed in a major version release (e.g. v3.0.0):
  - Consider providing overloads accepting `ImmutableList<Rect>` or `ImmutableList<Float>` from `kotlinx.collections.immutable`.
  - Alternatively, annotate wrapper classes with `@Immutable`.
  - In modern Compose (Kotlin 2.0+ with Compose Compiler Strong Skipping Mode), standard collections with stable elements are treated as skippable by default.

---

## 8. Final Decision
No speculative code modifications were introduced in Phase 7. The current implementation already complies with modern Compose high-performance practices for real-time physics and rendering.
