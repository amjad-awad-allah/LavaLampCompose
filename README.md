# 🌋 LavaLamp for Jetpack Compose

[![Maven Central](https://img.shields.io/maven-central/v/io.github.amjad-awad-allah/LavaLampCompose.svg?style=for-the-badge&label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.amjad-awad-allah/LavaLampCompose)
[![CI](https://github.com/amjad-awad-allah/LavaLampCompose/actions/workflows/ci.yml/badge.svg)](https://github.com/amjad-awad-allah/LavaLampCompose/actions/workflows/ci.yml)
[![Platform](https://img.shields.io/badge/Compose%20BOM-2025.02.00-purple.svg?style=for-the-badge&logo=jetpackcompose)](https://developer.android.com/jetpack/compose/bom)
[![Release Version](https://img.shields.io/badge/Release-v2.6.0-blue.svg?style=for-the-badge&logo=github)](https://github.com/amjad-awad-allah/LavaLampCompose)
[![License](https://img.shields.io/badge/License-MIT-orange.svg?style=for-the-badge)](https://opensource.org/licenses/MIT)

**LavaLamp** is a viscous fluid physics simulation library designed for **Jetpack Compose**. It provides organic fluid metaballs, 3D AGSL refraction shaders on supported Android versions, dynamic touch interaction, accelerometer tilt reactions, physical obstacle deflection, liquid image warping with spring-mass restoration, audio-reactive modulation, and ambient micro-particles. It also comes with ready-made components filled with the same liquid, from buttons and switches to a floating menu, a logo, and a screen transition.

> **Current Published Release:** `2.6.0` (Available on Maven Central)
>
> This page describes the upcoming version. What is new since `2.6.0` is listed in the [Changelog](#changelog) and will be available with the next release.

<table align="center">
  <tr>
    <td align="center"><b>Lava Lamp</b><br><img src="media/features/lava-lamp.gif" width="240" alt="Blobs drift, melt together, and change their style"/></td>
    <td align="center"><b>Split Choice</b><br><img src="media/features/incoming-call.gif" width="240" alt="A call is answered by pulling one liquid into the other"/></td>
    <td align="center"><b>Logo</b><br><img src="media/features/liquid-logo.gif" width="240" alt="Blobs gather to form a logo and melt again"/></td>
  </tr>
</table>

<p align="center">
  <a href="media/features/lavalamp-demo.mp4"><b>Watch the one-minute video</b></a> · <a href="#visual-demos--showcase"><b>See every feature in motion</b></a>
</p>

---

## 📋 Table of Contents

- [Installation](#installation)
- [Quick Start](#quick-start)
- [Key Features](#key-features)
- [Ready-Made Components](#ready-made-components)
  - [Loading Indicator](#loading-indicator)
  - [Button](#button)
  - [Card](#card)
  - [Switch](#switch)
  - [Slider](#slider)
  - [Navigation Bar](#navigation-bar)
  - [Split Choice](#split-choice)
  - [Floating Menu](#floating-menu)
  - [Logo](#logo)
  - [PIN Field](#pin-field)
  - [Pull to Refresh](#pull-to-refresh)
  - [Screen Transition](#screen-transition)
- [Configuration & API Reference](#configuration--api-reference)
  - [LavaLamp Parameters](#lavalamp-parameters)
  - [Presets & Enums](#presets--enums)
  - [Configuration Classes](#configuration-classes)
- [Interaction & Motion Capabilities](#interaction--motion-capabilities)
  - [Touch & Spring Pinch-Off](#touch--spring-pinch-off)
  - [Device Sensors (Tilt & Shake)](#device-sensors-tilt--shake)
  - [UI Obstacle Deflection](#ui-obstacle-deflection)
  - [Liquid Image Warp](#liquid-image-warp)
  - [Control from Code](#control-from-code)
- [Accessibility (Reduced Motion)](#accessibility-reduced-motion)
- [Performance Options](#performance-options)
  - [Framerate Limiting](#framerate-limiting-targetfps)
  - [Adaptive Quality](#adaptive-quality-quality)
- [Audio-Reactive Functionality](#audio-reactive-functionality)
- [Requirements & Compatibility](#requirements--compatibility)
- [R8 / ProGuard](#r8--proguard)
- [Visual Demos & Showcase](#visual-demos--showcase)
- [Upgrading to 3.0](#upgrading-to-30)
- [Upgrading from 2.6](#upgrading-from-26)
- [Changelog](#changelog)
- [License](#license)
- [Author & Contact](#author--contact)

---

## Installation

Ensure `mavenCentral()` is included in your repository declarations (typically in `settings.gradle.kts`):

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

Add the dependency to your application module's `build.gradle.kts` (Kotlin DSL):

```kotlin
dependencies {
    implementation("io.github.amjad-awad-allah:LavaLampCompose:2.6.0")
}
```

Or in `build.gradle` (Groovy DSL):

```groovy
dependencies {
    implementation 'io.github.amjad-awad-allah:LavaLampCompose:2.6.0'
}
```

---

## Quick Start

Add `LavaLamp` to any Compose layout with standard sizing:

```kotlin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.amjad_awad_allah.lavalamp.LavaLamp

@Composable
fun SimpleLavaScreen() {
    // Default ambient fluid background with interactive touch and sensor controls
    LavaLamp(modifier = Modifier.fillMaxSize())
}
```

To follow the colors of your app theme, see [`LavaLampColors`](#lavalampcolors). To put liquid into a button, a card, or a loading indicator, see [Ready-Made Components](#ready-made-components).

---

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

---

## Ready-Made Components

### Loading Indicator

```kotlin
LavaLoadingIndicator()                          // Unknown duration
LavaLoadingIndicator(progress = { uploaded })   // From 0f to 1f
```

Without a progress, drops circle, melt together, and part. With one, liquid rises in a round glass.

- 48 dp by default and usable from 24 dp; change it with `Modifier.size()`.
- `colors` takes any list of colors, for example `listOf(scheme.primary, scheme.tertiary, scheme.secondary)`.
- Screen readers announce the loading state and the progress.
- `reducedMotion = true` calms the motion, and "Remove animations" in the system settings stops it.
- On API 30 and lower the drops overlap softly instead of melting together.

### Button

```kotlin
LavaButton(onClick = { save() }) { contentColor ->
    Text("Save", color = contentColor)
}
```

- The liquid gathers under the finger and swings back. Frames are only drawn while it moves.
- `LavaButtonDefaults.colors(palette)` adjusts any palette until black or white text on it reaches a contrast of 4.5. Use `LavaButtonColors` to set exact colors yourself.
- It is a regular button for touch, keyboard, and screen readers, at least 48 dp high.
- `reducedMotion = true` calms the motion, and "Remove animations" in the system settings stops it.

### Card

```kotlin
LavaCard(Modifier.fillMaxWidth()) { contentColor ->
    Text("Balance", color = contentColor)
}
```

- Slow liquid behind any content, clipped to `shape`. It does not react to touch or tilt.
- It takes its size from the content unless the modifier sets one.
- It stops while the card is scrolled off the screen or the app is in the background.
- At most 30 frames per second, on the same frames for all cards, and at `LavaQuality.MEDIUM` by default.
- `LavaCardDefaults.colors(palette)` keeps text readable, like that of the button.
- `reducedMotion = true` shows a still picture, and so does "Remove animations" in the system settings.

### Switch

```kotlin
LavaSwitch(checked = isOn, onCheckedChange = { isOn = it })
```

- A drop flows to the other side and takes on the colors of the lamp.
- The first of the `colors` is the drop, the second the track. `uncheckedColor` is for both while the switch is off.
- In a row that is clickable as a whole, use `Modifier.toggleable` on the row and pass `onCheckedChange = null`.

### Slider

```kotlin
LavaSlider(value = volume, onValueChange = { volume = it })
LavaSlider(value = stars, onValueChange = { stars = it }, valueRange = 1f..5f, steps = 3)
```

- The drop stays exactly under the finger, and the liquid behind it follows.
- `steps` counts the values between both ends, as in Material. `onValueChangeFinished` is called when the finger lifts.
- It works with the arrow keys, is mirrored in right-to-left layouts, and does not get in the way of vertical scrolling.
- Give it a name for screen readers with `Modifier.semantics { contentDescription = "Volume" }`.

### Navigation Bar

```kotlin
LavaNavigationBar(
    selectedIndex = tab,
    itemCount = tabs.size,
    onItemClick = { tab = it },
    contentPadding = WindowInsets.navigationBars.asPaddingValues()
) { index, contentColor ->
    Icon(tabs[index].icon, contentDescription = null, tint = contentColor)
    Text(tabs[index].name, color = contentColor)
}
```

- A drop flows to the selected item. Works best with three to five.
- `LavaNavigationBarDefaults.colors(palette, container)` keeps all items readable. Pass the surface color of your theme as the `container`.

The switch, the slider, and the navigation bar only draw frames while the liquid moves. `reducedMotion = true` keeps the drop from stretching and swinging, "Remove animations" in the system settings makes it change places at once, and on API 30 and lower it has a plain edge.

### Split Choice

For a choice that must not happen by accident, such as answering or declining a call.

```kotlin
var choice by remember { mutableStateOf<LavaSplitSide?>(null) }

LavaSplitChoice(
    choice = choice,
    onChoose = { choice = it },
    modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(36.dp)),
    start = { contentColor -> Text("Answer", color = contentColor) },
    end = { contentColor -> Text("Decline", color = contentColor) }
)
```

- Two liquids touch along a flowing border and exchange drops all the time. Dragging from one side towards the other pulls a drop into the other liquid, which flows back past it. Once it is far enough in, both liquids mix, and the chosen one floods the rest.
- Letting go earlier pulls the drop back, and a tap only moves the liquid.
- The border leans by `slant`. `surfaceDip = 0.2f` gives the liquids a surface at the top that slopes down to where they meet, for the lower part of a screen.
- Set `choice` back to `null` to ask again.
- `LavaSplitChoiceDefaults.colors(start, end)` keeps the content readable on any two palettes.
- Both sides are buttons for keyboards and screen readers, which need no dragging.
- `reducedMotion = true` calms the liquid. With "Remove animations" in the system settings it stands still, but still follows the finger.
- It is a component for your own screens. Only the default phone app can replace the system's call screen.

### Floating Menu

```kotlin
var isOpen by remember { mutableStateOf(false) }

LavaFloatingMenu(
    isExpanded = isOpen,
    onExpandedChange = { isOpen = it },
    itemCount = actions.size,
    onItemClick = { index -> actions[index].run() },
    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
    item = { index, contentColor -> Icon(actions[index].icon, actions[index].name, tint = contentColor) }
) { contentColor ->
    Icon(Icons.Default.Add, "More actions", tint = contentColor)
}
```

- The drops leave the button one after the other, and flow back into it. Works best with two to five.
- It always takes the space of the open menu, but touches between the drops reach what is behind it.
- The button, an action, and the Escape key close it. For the back gesture, add a `BackHandler(enabled = isOpen)`.
- It takes its colors from `LavaButtonDefaults.colors(palette)`, which keeps the icons readable.
- `reducedMotion = true` keeps the drops from stretching and swinging, and "Remove animations" in the system settings shows them at once.

### Logo

```kotlin
var isFormed by remember { mutableStateOf(false) }

LavaLogo(
    painter = painterResource(R.drawable.logo),
    contentDescription = "Acme",
    isFormed = isFormed,
    modifier = Modifier.size(200.dp)
)
```

- Blobs drift about, gather to form the picture while `isFormed` is true, and melt again.
- Only the transparency of the picture counts, so use a vector or an image without a background. The finished shape has its exact outline, filled with flowing `colors`.
- A new `painter` lets the blobs melt first and then gather in the new shape.
- `blobCount` goes up to 40. More blobs follow fine shapes better on the way.
- `reducedMotion = true` calms the blobs and lets the finished shape stand still. With "Remove animations" in the system settings it appears at once.

### PIN Field

```kotlin
LavaPinField(value = pin, onValueChange = { pin = it }, isError = isWrong)
LavaPinField(value = code, onValueChange = { code = it }, length = 6, showDigits = true)
```

- A drop falls and splashes with each digit. A complete code melts together, and a wrong one falls apart and shakes.
- It is a real text field: it opens the number keyboard, takes pasted codes, and accepts digits of any language. `onValueChange` only gets the digits 0 to 9.
- For a screen with its own number keys, set `readOnly = true` and change `value` yourself.
- Screen readers treat it as a password unless `showDigits` is set. Name it with `Modifier.semantics { contentDescription = "PIN" }`.
- `reducedMotion = true` lets the drops grow in place without falling or shaking, and "Remove animations" in the system settings shows them at once.

### Pull to Refresh

```kotlin
LavaPullToRefresh(isRefreshing = isLoading, onRefresh = { reload() }) {
    LazyColumn(Modifier.fillMaxSize()) { /* … */ }
}
```

- A drop stretches from the top edge and comes off once the pull is long enough. Letting go then calls `onRefresh`, once for each pull.
- While `isRefreshing` is true, the drop splits into droplets that circle. Screen readers announce it as loading.
- The user can push the droplets away and keep scrolling.
- Pulling needs a pointer, so offer a button or menu item for refreshing as well.
- `reducedMotion = true` calms the droplets and keeps the list from bouncing.

### Screen Transition

```kotlin
LavaTransition(targetState = screen) { current ->
    when (current) {
        Screen.HOME -> HomeScreen()
        Screen.DETAILS -> DetailsScreen()
    }
}
```

- Liquid rises over the old screen and uncovers the new one. Use `direction = LavaTransitionDirection.DOWN` on the way back.
- Only one screen is composed at a time. They are exchanged while the liquid hides them.
- Going back in the middle of a transition turns the liquid around without a jump.
- State kept with `remember` is lost when a screen leaves, as in any `when`. Hoist it, or use a `SaveableStateHolder`.
- 900 ms by default. `reducedMotion = true` fades between the screens instead, and "Remove animations" in the system settings changes them at once.

---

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

The parameters of 2.x still work but are deprecated. See the [migration guide](docs/migration-3.0.md).

---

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

---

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

---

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

---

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

---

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

---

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

---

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

---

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

---

## R8 / ProGuard

No additional rules are required. The library uses no reflection, and Jetpack Compose ships its own R8 rules.

---

## Visual Demos & Showcase

The repository includes a sample application in the `app` module. Its home screen has three groups:

- **Example screens**: a music player, a sign-in form, an incoming call, and a PIN lock.
- **Components**: every ready-made component in use.
- **Make your own**: a lamp designer that copies its code, liquid images, and a performance test.

Each recording opens on its own, so this page stays light. All of them come from the sample application, and [the video](media/features/lavalamp-demo.mp4) shows most of them in one minute.

| Recording | What it shows | Size |
| :--- | :--- | :--- |
| [Lava Lamp](media/features/lava-lamp.gif) | Blobs drift, melt together, and change their style. | 5.2 MB |
| [Lamp Designer](media/features/lamp-designer.gif) | Change the lamp while it runs. | 5.6 MB |
| [Liquid Images](media/features/bending-picture.gif) | A picture bends like jelly and swings back. | 2.6 MB |
| [Floating Images](media/features/floating-images.gif) | Pictures float in the lamp instead of blobs, and scatter when shaken. | 5.3 MB |
| [Music Player](media/features/music-player.gif) | The liquid moves with the music. | 8.3 MB |
| [Sign In](media/features/sign-in.gif) | The lamp behind a form. | 7.4 MB |
| [Incoming Call](media/features/incoming-call.gif) | [Split Choice](#split-choice) | 5.7 MB |
| [PIN Lock](media/features/pin-lock.gif) | [PIN Field](#pin-field) | 1.2 MB |
| [Button, Card, and Loading](media/features/button-card-loading.gif) | [Button](#button), [Card](#card), [Loading Indicator](#loading-indicator) | 4.1 MB |
| [Switches and Sliders](media/features/switches-and-sliders.gif) | [Switch](#switch), [Slider](#slider), [Navigation Bar](#navigation-bar) | 3.1 MB |
| [Floating Menu](media/features/floating-menu.gif) | [Floating Menu](#floating-menu) | 0.6 MB |
| [Liquid Logo](media/features/liquid-logo.gif) | [Logo](#logo) | 8.1 MB |
| [Pull to Refresh](media/features/pull-to-refresh.gif) | [Pull to Refresh](#pull-to-refresh) | 2.8 MB |
| [Screen Transition](media/features/screen-transition.gif) | [Screen Transition](#screen-transition) | 7.9 MB |

---

## Upgrading to 3.0

Code written for 2.8 builds with warnings only, and Android Studio can convert it. See the [migration guide](docs/migration-3.0.md).

---

## Upgrading from 2.6

No code changes are needed, and libraries compiled against 2.6 keep working. These defaults look or behave differently:

- **Blob size**: Blobs are smaller, most of all in small containers. Raise `blobScale` to get closer to the previous size.
- **Flow**: Blobs spread out and wander instead of gathering in one lump.
- **Quality**: The lamp may lower its frame rate and resolution to save energy. Pass `quality = LavaQuality.HIGH` to turn this off.

---

## Changelog

### [v3.3.0] - Unreleased
- **Logo**: `LavaLogo` gathers its blobs into the shape of a logo or an icon and melts it again.

### [v3.2.0] - Unreleased
- **Liquid controls**: `LavaSwitch`, `LavaSlider`, and `LavaNavigationBar`.
- **Split choice**: `LavaSplitChoice` decides between two things, such as answering or declining a call, by pulling a drop of one liquid into the other.
- **Floating menu**: `LavaFloatingMenu` splits into a drop for each action.
- **PIN field**: a drop falls into `LavaPinField` with each digit.

### [v3.1.0] - Unreleased
- **Screen transition**: `LavaTransition` changes from one screen to the next behind a wave of liquid.
- **Pull to refresh**: `LavaPullToRefresh` stretches a drop from the edge of a list until it comes off.

### [v3.0.0] - Unreleased
- **Grouped parameters**: `LavaLamp` takes `appearance`, `physics`, `image`, `audio`, `particles`, and `colorMixing` instead of 16 separate parameters. The parameters of 2.x are deprecated and will be removed in 4.0.
- **Same look on every screen**: Blob sizes, speeds, and melting follow the screen density. Before, they were fixed in pixels, so blobs looked larger on screens with a low density and smaller on those with a high one.
- **Smaller public API**: `LavaBlob` and `LavaParticle` are internal now. Nothing accepted or returned them.
- **Liquid image**: `LavaFluidImage` bends the image as one smooth surface instead of moving rectangular slices, which tore it apart. `blobCount` has no effect on it anymore, and a `restorationStrength` of 0 leaves the image the way it was bent.
- **Shaking**: The parts of a blob that was split by a shake melt together again after a moment, so every shake is visible and not only the first.

### [v2.8.0] - Unreleased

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

### [v2.6.0] - 2026-07-04
- **Maven Central Release**: Officially published and available on Maven Central under coordinates `io.github.amjad-awad-allah:LavaLampCompose:2.6.0`.
- **Framerate Limiting (`targetFps`)**: Added API parameter to limit frame rate (e.g. to 30 FPS) to reduce battery and GPU/CPU consumption, especially on 120Hz screens.
- **Accessibility Reduced Motion (`reducedMotion`)**: Added API parameter to disable rapid movements, pulsing scale breathing, and shake-splitting for users with motion sensitivity.
- **Zero-Recomposition Drag**: Replaced Compose state touch tracking with `LavaTouchHolder` volatile references, eliminating recomposition during interactive drags.
- **RenderEffect Shader Optimization**: Decoupled uniform updates from `RenderEffect` chain rebuilds, updating refraction strength and specular properties directly on the GPU shader.
- **Draw Allocation & GC Optimizations**: Cached Cap/Base gradients and individual blob radial gradient brushes, avoiding object instantiations during draw phases.
- **Memory Safety & Loop Speed**: Defer-registered list additions/removals and updated physics and drawing loops to index-based iteration, eliminating per-frame Iterator allocations.
- **SPH Particle Pruning**: Applied squared-distance boundary check in particle physics interaction loops, avoiding unnecessary square root operations.

### [v2.5.9] - 2026-06-17
- **Performance & Allocation Optimization**: Cached metaball render effect chains, glass path assets, and metallic gradients.
- **HSV ThreadLocal Optimization**: Added `ThreadLocal` scratch arrays to eliminate per-pair `FloatArray` allocations inside the color mixing loop.
- **Lifecycle Privacy Safe**: Automatically pauses audio processor recording and sensor updates when application lifecycle transitions to `ON_PAUSE`.
- **Audio Thread ANR Prevented**: Prevented background audio thread blocking on thread joins by releasing native `AudioRecord` resources first.
- **SPH & Scale Boundaries**: Rescaled physics SPH loop parameters with `blobScale` to prevent overlapping visual collisions.
- **Bottle Neck Jitter Fixed**: Clamped radius boundary width inputs to prevent bounce jitter/oscillation on large blobs or narrow bottles.
- **Container Mode Default Change**: Switched default `containerMode` from `LavaContainerMode.GLASS_BOTTLE` to `LavaContainerMode.AMBIENT_BACKGROUND`.
- **Code Clean-up**: Removed obsolete `LavaLampComponent.kt`.

### [v2.5.8] - 2026-04-09
- **Root Stability Fix**: Aligned all dependencies with stable versions.
- **Target SDK**: Validated with SDK 35 and Compose BOM `2025.02.00`.
- **JitPack Deployment**: Optimized for reproducible builds on remote CI environments.

### [v2.5.7] - 2026-04-09
- **Plugin Fix**: Explicitly added missing `kotlin-android` plugin to build files for script compilation.
- **Stability**: Fixed `kotlinOptions` unresolved references.

### [v2.5.6] - 2026-02-16
- **Build Fix**: Resolved Kotlin script compilation error in `build.gradle.kts`.
- **Compatibility**: Verified builds with Gradle 9.4.1.

### [v2.5.5] - 2026-02-09
- **JVM Upgrade**: Configured Java 17 / JVM Target 17.
- **Gradle 9 Compatibility**: Configured for Gradle 9.x compatibility.

### [v2.5.4] - 2026-01-06
- **Sync Fix**: Internal build synchronization adjustments.

### [v2.5.3] - 2025-09-30
- **Compatibility Fix**: Standardized `compileSdk` and `targetSdk` on 35 for stable toolchain compatibility.
- **AGP Baseline**: Set minimum Android Gradle Plugin requirement to 8.7.3.

### [v2.5.1] - 2025-09-07
- **Build Fix**: Fixed Kotlin DSL syntax in `build.gradle.kts` for `singleVariant`.
- **Publishing**: Configured `maven-publish` plugin for artifact generation.

### [v2.5.0] - 2025-08-20
- **Audio-Reactive Mode**: Real-time audio-driven viscous physics modulating bubble scale, speed, and visual dynamics.
- **Ambient Micro-Particles**: Integrated glowing neon dust layer that reacts to fluid currents, gravity, and touch.
- **Liquid Image Warp Polish**: Slices textures into a continuous fluid grid with spring-mass restoration.
- **Microphone Decoupling**: Core library decoupled from microphone permissions; accepts numerical frequency bands directly.
- **Developer DX**: Added KDoc documentation and parameter validation checks.

### [v2.0.0] - 2025-05-19
- **SPH Physics**: Unified Volumetric SPH Cohesion Physics Engine.
- **LavaContainerMode API**: Added support for full-screen ambient backgrounds without the bottle container.
- **Gravity Inversion**: Added `lampRotation` API for inverting fluid flow.
- **Showcase Companion App**: Full interactive showcase app module.

---

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.

```text
MIT License

Copyright (c) 2026 Amjad Awadallah
```

---

## Author & Contact

- **Author**: Amjad Awadallah
- **LinkedIn**: [amjad-awad-allah](https://www.linkedin.com/in/amjad-awad-allah)
- **Website**: [amjadawadallah.com](https://amjadawadallah.com/)
- **GitHub**: [github.com/amjad-awad-allah](https://github.com/amjad-awad-allah)
- **Email**: amjad.awadallah93@gmail.com
