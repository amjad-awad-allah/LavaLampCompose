# Reference

All parameters and options of `LavaLamp`. [Back to the README](../README.md)

- [Key Features](#key-features)
- [Configuration & API Reference](#configuration--api-reference)
- [Interaction & Motion Capabilities](#interaction--motion-capabilities)
- [Accessibility (Reduced Motion)](#accessibility-reduced-motion)
- [Performance Options](#performance-options)
- [Audio-Reactive Functionality](#audio-reactive-functionality)
- [Requirements & Compatibility](#requirements--compatibility)
- [R8 / ProGuard](#r8--proguard)

## Key Features

- 💧 **Viscous Fluid Dynamics**: Organic metaballs that wander on paths of their own, meet, melt together, and part again, driven by buoyancy, SPH-style soft repulsion, and light cohesion.
- 🧩 **Ready-Made Components**: `LavaLoadingIndicator`, `LavaButton`, `LavaCard`, `LavaSwitch`, `LavaSlider`, `LavaNavigationBar`, `LavaSplitChoice`, `LavaFloatingMenu`, `LavaPinField`, `LavaPullToRefresh`, `LavaLogo`, and `LavaTransition` between screens.
- 🎨 **Theme Colors**: Seven presets, or the colors of your own light or dark theme, with smooth changes between them.
- 🎛️ **Control from Code**: Pause and resume the lamp, add blobs, shake it, or start over.
- 🔋 **Adaptive Quality**: Saves energy in battery saver mode, on a hot device, and when frames are late.
- ⚡ **3D AGSL Refraction Shaders**: Hardware-accelerated Blinn-Phong lighting, real-time normal estimation from alpha channels, specular highlights, and edge glows on Android 13+ (API 33+), with automatic fallbacks for earlier API levels.
- 👆 **Tactile Touch Interaction**: Drag, stretch, fling, and split metaballs with viscous neck pinching and spring recoil.
- 📱 **Accelerometer Tilt & Shake**: Dynamic sloshing responding to device orientation and shake emulsification.
- 🚧 **UI Obstacle Deflection**: Fluid deflects organically around specified `Rect` bounding boxes (e.g., buttons, cards).
- 🖼️ **Liquid Image Warp**: Bends any `ImageBitmap` like jelly under touch, tilt, and shaking, always in one piece, and lets it swing back into shape.
- 🎙️ **Audio-Reactive Modulation**: Modulates blob scale, buoyancy, and visual dynamics using normalized frequency bands.
- ✨ **Ambient Micro-Particles**: Floating glowing dust layer that drifts with convection, gravity, and fluid drag.
- ♿ **Reduced Motion Support**: Dampens fluid speed, disables rapid scale breathing, and suppresses shake splitting for users with motion sensitivity.
- 🔄 **Lifecycle Aware**: Physics execution and sensor listeners pause automatically when the app is backgrounded.

## Configuration & API Reference

### LavaLamp Parameters

The `LavaLamp` Composable provides fine-grained control over simulation, appearance, and interaction:

```kotlin
@Composable
fun LavaLamp(
    modifier: Modifier = Modifier,
    blobCount: Int = 10,
    blobScale: Float = 1f,
    speed: Float = 1f,
    interactive: Boolean = true,
    sensorReactive: Boolean = true,
    gravityMode: LavaGravity = LavaGravity.UP,
    containerMode: LavaContainerMode = LavaContainerMode.AMBIENT_BACKGROUND,
    mode: LavaMode = LavaMode.Vector(LavaLampStyle.CYBERPUNK),
    background: LavaBackground = LavaBackground.StyleBackdrop,
    colors: LavaLampColors? = null,
    appearance: LavaAppearance = LavaAppearance(),
    physics: LavaPhysics = LavaPhysics(),
    image: LavaFluidImage? = null,
    audio: LavaAudio? = null,
    particles: LavaParticles? = null,
    colorMixing: LavaColorMixing? = null,
    obstacles: List<Rect> = emptyList(),
    quality: LavaQuality = LavaQuality.AUTO,
    targetFps: Int = 60,
    reducedMotion: Boolean = false,
    state: LavaLampState = rememberLavaLampState()
)
```

| Parameter | Type | Default | Description & Validation |
| :--- | :--- | :--- | :--- |
| `modifier` | `Modifier` | `Modifier` | Standard layout modifier. |
| `blobCount` | `Int` | `10` | Number of blobs at the start (`> 0`). |
| `blobScale` | `Float` | `1f` | Scales the size of all blobs, which are 19 to 30 dp in radius and smaller in small containers (`> 0f`). |
| `speed` | `Float` | `1f` | Scales how fast the liquid moves (`>= 0f`). |
| `interactive` | `Boolean` | `true` | Enables touch drag, fling, and neck stretching. |
| `sensorReactive` | `Boolean` | `true` | Enables device accelerometer tilt and shake dynamics. |
| `gravityMode` | `LavaGravity` | `UP` | Direction of fluid flow (`UP`, `DOWN`, or `ZERO_GRAVITY`). |
| `containerMode` | `LavaContainerMode` | `AMBIENT_BACKGROUND` | Display mode (`AMBIENT_BACKGROUND` or `GLASS_BOTTLE`). |
| `mode` | `LavaMode` | `Vector(CYBERPUNK)` | Visual style: preset vector colors, custom colors, or PNG assets. |
| `background` | `LavaBackground` | `StyleBackdrop` | Backdrop style: style color, transparent, or custom bitmaps. |
| `colors` | `LavaLampColors?` | `null` | Colors of the liquid and its background, for example from the app theme. Takes precedence over the colors of `mode`; changes fade in. |
| `appearance` | `LavaAppearance` | `LavaAppearance()` | Glass, viscosity, shader, grain, and rotation. |
| `physics` | `LavaPhysics` | `LavaPhysics()` | Liveliness of the flow, pulse, and forces. |
| `image` | `LavaFluidImage?` | `null` | Shows an image that turns liquid. See [Liquid Image Warp](#liquid-image-warp). |
| `audio` | `LavaAudio?` | `null` | Sound that the liquid reacts to. See [Audio-Reactive Functionality](#audio-reactive-functionality). |
| `particles` | `LavaParticles?` | `null` | Adds glowing dust. |
| `colorMixing` | `LavaColorMixing?` | `null` | Lets blobs that touch take on each other's color. |
| `obstacles` | `List<Rect>` | `emptyList()` | Rectangles in pixels that blobs flow around. |
| `quality` | `LavaQuality` | `AUTO` | Balance between looks and battery. See [Adaptive Quality](#adaptive-quality-quality). |
| `targetFps` | `Int` | `60` | Upper limit for the frame rate at any quality (`>= 1`). |
| `reducedMotion` | `Boolean` | `false` | Dampens motion, disables scale breathing, pulse, tilt, and shake splitting. |
| `state` | `LavaLampState` | `rememberLavaLampState()` | Controls the lamp from code. See [Control from Code](#control-from-code). |

The parameters of 2.x still work but are deprecated. See the [migration guide](migration-3.0.md).

### Presets & Enums

#### `LavaLampStyle`
Preset color palettes with coordinated fluid, background, and chamber colors:
- `CYBERPUNK` (Default): Violet, blue, magenta, and cyan.
- `VOLCANIC`: Crimson, orange, and fiery red.
- `LIQUID_MERCURY`: Cool lavender, light steel blue, and slate grey.
- `AURORA_FOREST`: Vibrant teal, spring green, and deep midnight blue.
- `CLASSIC_70S`: Warm vintage yellow, amber, and burnt orange.
- `DEEP_OCEAN`: Deep bioluminescent blues and azure.
- `COTTON_CANDY`: Soft pastel pinks, baby blue, and light violet.

#### `LavaLampColors`
Pass the colors of your theme and the lamp follows light and dark mode, fading over when they change:

```kotlin
val scheme = MaterialTheme.colorScheme

LavaLamp(
    modifier = Modifier.fillMaxSize(),
    colors = LavaLampColors(
        blobs = listOf(scheme.primary, scheme.tertiary, scheme.secondary),
        background = scheme.surface,
        chamberBackdrop = scheme.primaryContainer // Only used by GLASS_BOTTLE
    )
)
```

The library does not depend on Material, so any design system works. Unlike the presets, overlapping blobs keep these colors instead of glowing brighter, which keeps them visible on light backgrounds. `LavaLampStyle.toColors()` turns a preset into `LavaLampColors`.

#### `LavaMode`
```kotlin
sealed interface LavaMode {
    data class Vector(
        val style: LavaLampStyle = LavaLampStyle.CYBERPUNK,
        val customColors: List<Color>? = null
    ) : LavaMode

    data class Png(val images: List<ImageBitmap>) : LavaMode
}
```

#### `LavaBackground`
```kotlin
sealed interface LavaBackground {
    object StyleBackdrop : LavaBackground
    object Transparent : LavaBackground
    data class Custom(
        val chamberImage: ImageBitmap? = null,
        val wholeImage: ImageBitmap? = null
    ) : LavaBackground
}
```

#### Other Enums
- **`LavaContainerMode`**: `AMBIENT_BACKGROUND` (free-flowing full-screen fluid) or `GLASS_BOTTLE` (classic skeuomorphic lamp).
- **`LavaGravity`**: `UP` (buoyant rising wax), `DOWN` (falling liquid), or `ZERO_GRAVITY` (calm floating drift).
- **`LavaGlassStyle`**: `REALISTIC_3D` (specular reflections and metallic caps) or `FLAT_2D` (clean minimal silhouette).
- **`LavaViscosity`**: `WATER` (fast-separating droplets), `STANDARD` (classic wax), or `THICK_HONEY` (elastic stretching and broad cohesion).

### Configuration Classes

Everything that belongs to one topic is in one class. Options that are off by default are `null` until you pass one:

```kotlin
LavaLamp(
    modifier = Modifier.fillMaxSize(),
    appearance = LavaAppearance(viscosity = LavaViscosity.THICK_HONEY),
    physics = LavaPhysics(flowIntensity = 0.3f),
    particles = LavaParticles(count = 60)
)
```

| Class | Property | Default | Description |
| :--- | :--- | :--- | :--- |
| `LavaAppearance` | `glassStyle` | `REALISTIC_3D` | Glass of the bottle: `REALISTIC_3D` or `FLAT_2D`. |
| | `viscosity` | `STANDARD` | From how far away blobs melt together. Needs API 31+; does not change how they move. |
| | `shader` | `LavaShaderConfig()` | Refraction and light on the liquid (API 33+). |
| | `noiseOverlay` | `true` | Fine grain over the glass. Only for `GLASS_BOTTLE` with `REALISTIC_3D`. |
| | `rotation` | `0f` | Tilt of the whole picture in degrees. |
| `LavaPhysics` | `flowIntensity` | `0.5f` | Liveliness of the flow: scales how fast the simulation evolves, on top of `speed` (`>= 0f`). |
| | `pulseSpeed` | `0f` | Rhythmic pulse in radians per simulated second (`0f` to disable, `>= 0f`). |
| | `forces` | `LavaPhysicsConfig()` | Damping, repulsion, and the influence of touch and shaking. |
| `LavaFluidImage` | `bitmap` | | The image to show. |
| | `restorationStrength` | `0.05f` | Stiffness of the springs that pull the image back into shape (`>= 0f`). `0f` leaves it the way it was bent. |
| | `tiltDeformation` | `true` | Whether tilting and shaking the device bend the image. |
| `LavaAudio` | `bands` | | Loudness of the frequency bands in `[0..1]`, for example bass, mids, and highs. |
| | `influence` | `1f` | Strength of the reaction: size and glow up to `1f`, speed beyond that (`>= 0f`). |
| `LavaParticles` | `count` | `80` | Number of particles (`>= 0`). |
| `LavaColorMixing` | `rate` | `0.5f` | How fast the colors approach each other. |

#### `LavaPhysicsConfig`
```kotlin
data class LavaPhysicsConfig(
    val damping: Float = 0.95f,
    val softRepulsion: Float = 120f,
    val smoothingWeight: Float = 0.05f,
    val touchInfluence: Float = 1.0f,
    val shakeInfluence: Float = 1.0f
)
```

#### `LavaShaderConfig`
```kotlin
data class LavaShaderConfig(
    val enabled: Boolean = true,
    val refractionStrength: Float = 12f,
    val specularIntensity: Float = 0.75f,
    val specularPower: Float = 25f,
    val lightDirectionX: Float = 0.5f,
    val lightDirectionY: Float = -0.5f
)
```

## Interaction & Motion Capabilities

### Touch & Spring Pinch-Off

When `interactive = true`:
- Dragging pulls fluid metaballs toward the touch point.
- Moving away stretches a liquid neck between the parent blob and a spawned daughter droplet.
- If pulled beyond the pinch-off threshold (`parent.baseRadius * 2.3f`), the neck snaps with surface tension recoil and flings the droplet.
- If released before pinch-off, the droplet retracts and re-merges into the parent blob.
- A pinched-off droplet takes its liquid from the parent, and blobs that have become small stretch without dividing further.

```kotlin
LavaLamp(
    modifier = Modifier.fillMaxSize(),
    interactive = true,
    physics = LavaPhysics(forces = LavaPhysicsConfig(touchInfluence = 1.2f))
)
```

### Device Sensors (Tilt & Shake)

When `sensorReactive = true`:
- **Tilt**: The accelerometer biases horizontal fluid drift according to device angle. Vertically it follows changes in pitch relative to how the device is held: raising the device lets the liquid flow down, laying it back pushes it up. Once the device is held still for a few seconds, `gravityMode` decides again.
- **Shake**: Detecting acceleration jerks above `13.5 m/s²` triggers fluid emulsification, splitting larger blobs into smaller droplets and scattering them with opposite velocities. After a moment, the parts of each blob find each other and melt together again, so that every shake has something to split.

```kotlin
LavaLamp(
    modifier = Modifier.fillMaxSize(),
    sensorReactive = true,
    gravityMode = LavaGravity.UP
)
```

### UI Obstacle Deflection

Metaballs dynamically slide and deflect around interactive UI components when provided with layout bounding boxes:

```kotlin
var buttonBounds by remember { mutableStateOf<Rect?>(null) }

Box(modifier = Modifier.fillMaxSize()) {
    LavaLamp(
        modifier = Modifier.fillMaxSize(),
        obstacles = listOfNotNull(buttonBounds)
    )

    Button(
        onClick = { /* Handle action */ },
        modifier = Modifier
            .align(Alignment.Center)
            .onGloballyPositioned { coordinates ->
                buttonBounds = coordinates.boundsInParent()
            }
    ) {
        Text("Deflection Target")
    }
}
```

### Liquid Image Warp

Any `ImageBitmap` can take the place of the blobs. It bends like jelly under a finger, sags when the device is tilted, wobbles when it is shaken, and swings back into shape:

```kotlin
@Composable
fun FluidImageDisplay(imageBitmap: ImageBitmap) {
    LavaLamp(
        modifier = Modifier.fillMaxSize(),
        image = LavaFluidImage(imageBitmap, restorationStrength = 0.05f) // Higher values swing back faster
    )
}
```

The image stays in one piece however far it is dragged. `blobCount`, `blobScale`, and `obstacles` have no effect on it.

### Control from Code

```kotlin
val lava = rememberLavaLampState()
LavaLamp(state = lava)

lava.pause()   // Keeps the picture, requests no frames, and releases the sensor
lava.resume()  // Goes on from the same place
lava.addBlob(at = Offset(x, y), color = Color.Red)
lava.shake()
lava.reset()
```

Positions are pixels relative to the lamp. What you ask for while the lamp is paused happens once it moves again. A lamp holds at most 40 blobs.

## Accessibility (Reduced Motion)

`LavaLamp` includes built-in support for users who are sensitive to motion or visual animations:

```kotlin
LavaLamp(
    modifier = Modifier.fillMaxSize(),
    reducedMotion = true
)
```

When `reducedMotion` is enabled:
- Physics simulation delta speed is dampened by 75% (`speed * 0.25f`).
- Rapid scale breathing and `pulseSpeed` oscillations are completely disabled.
- Blobs stop wandering and only follow `gravityMode`.
- Device tilt and shake-induced blob splitting are suppressed.

You can connect this directly to system accessibility settings:

```kotlin
val context = LocalContext.current
val isReducedMotionPreferred = remember(context) {
    android.provider.Settings.Global.getFloat(
        context.contentResolver,
        android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE,
        1.0f
    ) == 0f
}

LavaLamp(
    modifier = Modifier.fillMaxSize(),
    reducedMotion = isReducedMotionPreferred
)
```

## Performance Options

### Framerate Limiting (`targetFps`)
By default, `LavaLamp` runs at 60 FPS. For ambient backgrounds, battery preservation, or high-refresh-rate displays (90Hz / 120Hz), you can cap the frame budget using `targetFps`:

```kotlin
LavaLamp(
    modifier = Modifier.fillMaxSize(),
    targetFps = 30 // Caps physics and render loop to 30 FPS
)
```

### Adaptive Quality (`quality`)

| Level | Frame rate | Resolution of the liquid | Light and refraction |
|---|---|---|---|
| `HIGH` | Up to `targetFps` | Full | On |
| `MEDIUM` | Up to 60 | Half the width and height | On |
| `LOW` | Up to 30 | Half the width and height | Off |

`LavaQuality.AUTO`, the default, starts with `HIGH`. It changes to `MEDIUM` when frames are late again and again or the device gets warm (API 29+), and to `LOW` in battery saver mode or when the device is hot. It goes down within seconds and up slowly. The resolution only matters on API 31+, where the liquid melts together.

On a 120 Hz phone with Android 16, a full-screen lamp took this much GPU time per second:

| Level | GPU time per second | Compared to `HIGH` |
|---|---|---|
| `HIGH` | 299 ms | |
| `MEDIUM` | 211 ms | 29% less |
| `LOW` | 73 ms | 76% less |

The sample app has a Performance Test screen that measures this on your own device.

### Resource Management
- **Lifecycle Integration**: The internal simulation uses `repeatOnLifecycle(Lifecycle.State.STARTED)` and `RESUMED` for sensor listeners, pausing execution and releasing accelerometer listeners when the app is backgrounded.
- **Input Decoupling**: Sensor and touch events are processed through internal holders (`LavaTouchHolder`, `LavaSensorHolder`), decoupling high-frequency gestures and sensor callbacks from Compose recomposition.
- **SPH Distance Pruning**: Pairwise fluid interaction loops perform squared-distance boundary checks before calculating square roots, optimizing per-frame interaction math.

## Audio-Reactive Functionality

The `LavaLamp` Composable accepts numerical audio amplitudes directly, remaining completely decoupled from microphone permissions and hardware audio recording:

```kotlin
LavaLamp(
    modifier = Modifier.fillMaxSize(),
    audio = LavaAudio(bands = listOf(bassAmplitude, midAmplitude, trebleAmplitude))
)
```

### Optional Helper: `LavaAudioProcessor`

For applications that choose to analyze live microphone input, the library includes an optional DSP utility class:

```kotlin
val context = LocalContext.current
val audioProcessor = remember { LavaAudioProcessor(context) }
var frequencyBands by remember { mutableStateOf(listOf(0f, 0f, 0f)) }

DisposableEffect(Unit) {
    audioProcessor.onSpectrumUpdated = { bass, mids, highs, _ ->
        frequencyBands = listOf(bass, mids, highs)
    }
    audioProcessor.start()
    onDispose {
        audioProcessor.stop()
    }
}

LavaLamp(
    modifier = Modifier.fillMaxSize(),
    audio = LavaAudio(bands = frequencyBands)
)
```

> **Note**: If your app uses `LavaAudioProcessor` with microphone recording, you must declare the permission in your app's `AndroidManifest.xml` and request it at runtime:
> ```xml
> <uses-permission android:name="android.permission.RECORD_AUDIO" />
> ```

## Requirements & Compatibility

| Requirement | Supported Level | Notes |
| :--- | :--- | :--- |
| **Minimum SDK** | `minSdk = 24` (Android 7.0) | Core fluid simulation and Skia canvas blending fallback. |
| **Target SDK** | `targetSdk = 35` (Android 15) | Validated with modern Android toolchains. |
| **3D AGSL Shaders** | Android 13+ (API 33+) | Hardware-accelerated 3D refraction and specular highlights. |
| **Hardware Blur** | Android 12 & 12L (API 31–32) | Hardware-accelerated `RenderEffect` blur and thresholding. |
| **Fallback Rendering** | API 24–30 | Soft blobs that overlap instead of melting together. |
| **Java Version** | Java 17 / JVM 17 | Compatible with modern Gradle toolchains. |
| **Compose BOM** | `2025.02.00` | Works with Jetpack Compose Foundation and Graphics. |

## R8 / ProGuard

No additional rules are required. The library uses no reflection, and Jetpack Compose ships its own R8 rules.
