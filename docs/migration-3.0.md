# Migrating from 2.x to 3.0

Code written for 2.8 builds on 3.0 with deprecation warnings only. The old parameters will be removed in 4.0.

## Convert automatically

In Android Studio, place the cursor on a deprecated `LavaLamp` call, press Alt+Enter, and choose the suggested replacement. It can also be applied to the whole project. Look over the result: arguments you did not pass before can be left out.

## Where the parameters went

| 2.x | 3.0 |
| :--- | :--- |
| `glassStyle`, `viscosity`, `noiseOverlay` | `appearance = LavaAppearance(glassStyle, viscosity, noiseOverlay)` |
| `shaderConfig` | `appearance = LavaAppearance(shader = ...)` |
| `lampRotation` | `appearance = LavaAppearance(rotation = ...)` |
| `flowIntensity`, `pulseSpeed` | `physics = LavaPhysics(flowIntensity, pulseSpeed)` |
| `physicsConfig` | `physics = LavaPhysics(forces = ...)` |
| `fluidImage` | `image = LavaFluidImage(bitmap)` |
| `imageRestorationStrength` | `image = LavaFluidImage(bitmap, restorationStrength = ...)` |
| `enableTiltDeformation` | `image = LavaFluidImage(bitmap, tiltDeformation = ...)` |
| `audioFrequencyBands`, `audioInfluence` | `audio = LavaAudio(bands, influence)` |
| `enableParticles`, `particleCount` | `particles = LavaParticles(count)`, or `null` for none |
| `enableColorMixing`, `colorMixingRate` | `colorMixing = LavaColorMixing(rate)`, or `null` for none |

All other parameters keep their name and meaning.

```kotlin
// 2.x
LavaLamp(
    viscosity = LavaViscosity.WATER,
    flowIntensity = 0.3f,
    enableParticles = true,
    particleCount = 60
)

// 3.0
LavaLamp(
    appearance = LavaAppearance(viscosity = LavaViscosity.WATER),
    physics = LavaPhysics(flowIntensity = 0.3f),
    particles = LavaParticles(count = 60)
)
```

## What looks different

- Blobs are between 19 and 30 dp in radius instead of a fixed number of pixels, and speeds follow the same scale. On a screen with 480 dpi nothing changes. On lower densities blobs get smaller than before, on higher ones larger. Adjust with `blobScale`.
- `LavaAudio` reacts with full strength by default. The old `audioInfluence` was `0f`, which turned the reaction off.
- `LavaFluidImage` bends the image in one piece. The slices of 2.x are gone, and with them the effect of `blobCount` on images. A restoration strength of 0 leaves the image the way it was bent, instead of letting slices float away.
- The parts of a blob that was split by a shake melt together again after a moment.

## What was removed

`LavaBlob` and `LavaParticle` are internal. No function accepted or returned them.
