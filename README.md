# <img src="media/icon.png" width="40" height="40" align="texttop" alt=""> LavaLamp for Jetpack Compose

[![Maven Central](https://img.shields.io/maven-central/v/io.github.amjad-awad-allah/LavaLampCompose?label=Maven%20Central)](https://central.sonatype.com/artifact/io.github.amjad-awad-allah/LavaLampCompose)
[![CI](https://github.com/amjad-awad-allah/LavaLampCompose/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/amjad-awad-allah/LavaLampCompose/actions/workflows/ci.yml)
[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84)](docs/reference.md#requirements--compatibility)
[![License: MIT](https://img.shields.io/badge/License-MIT-orange)](LICENSE)

**Living liquid for Jetpack Compose.** Blobs that rise, melt together, and part again, as a background or inside ready-made buttons, switches, menus, and more. They follow touch and tilt, take the colors of your theme, and save energy in battery saver mode.

<table>
  <tr>
    <td align="center" valign="top" width="33%"><img src="media/features/lava-lamp.webp" width="240" alt="Blobs that drift and melt"/><br><b>Lava Lamp</b><br>Blobs that drift and melt</td>
    <td align="center" valign="top" width="33%"><img src="media/features/incoming-call.webp" width="240" alt="Pull one liquid into the other"/><br><b><a href="docs/components.md#split-choice">Split Choice</a></b><br>Pull one liquid into the other</td>
    <td align="center" valign="top" width="33%"><img src="media/features/liquid-logo.webp" width="240" alt="Drops gather into your icon"/><br><b><a href="docs/components.md#logo">Logo</a></b><br>Drops gather into your icon</td>
  </tr>
</table>

A tour in one minute, with sound:

https://github.com/user-attachments/assets/3c672a74-e6a8-4ee6-a729-2f6af13362a5

> The published release is `2.6.0`. This page shows the upcoming version, which adds the ready-made components. See the [changelog](CHANGELOG.md).

## Installation

```kotlin
dependencies {
    implementation("io.github.amjad-awad-allah:LavaLampCompose:2.6.0")
}
```

It is on Maven Central, so `mavenCentral()` has to be in your repositories. Works from Android 7.0 (API 24), and looks best from Android 13, where the liquid has light and refraction.

## Quick Start

```kotlin
import io.github.amjad_awad_allah.lavalamp.LavaLamp

@Composable
fun SimpleLavaScreen() {
    LavaLamp(modifier = Modifier.fillMaxSize())
}
```

That is a full-screen lamp that reacts to touch, tilt, and shaking. In the upcoming version, a component is one line as well:

```kotlin
LavaSwitch(checked = isOn, onCheckedChange = { isOn = it })
```

## Gallery

<table>
  <tr>
    <td align="center" valign="top" width="33%"><img src="media/features/switches-and-sliders.webp" width="240" alt="Controls that stretch and flow"/><br><b><a href="docs/components.md#switch">Switch, Slider, Navigation Bar</a></b><br>Controls that stretch and flow</td>
    <td align="center" valign="top" width="33%"><img src="media/features/floating-menu.webp" width="240" alt="One button splits into many"/><br><b><a href="docs/components.md#floating-menu">Floating Menu</a></b><br>One button splits into many</td>
    <td align="center" valign="top" width="33%"><img src="media/features/pin-lock.webp" width="240" alt="Each digit is a drop"/><br><b><a href="docs/components.md#pin-field">PIN Field</a></b><br>Each digit is a drop</td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%"><img src="media/features/pull-to-refresh.webp" width="240" alt="Pull a drop off the edge"/><br><b><a href="docs/components.md#pull-to-refresh">Pull to Refresh</a></b><br>Pull a drop off the edge</td>
    <td align="center" valign="top" width="33%"><img src="media/features/screen-transition.webp" width="240" alt="A wave uncovers the next screen"/><br><b><a href="docs/components.md#screen-transition">Screen Transition</a></b><br>A wave uncovers the next screen</td>
    <td align="center" valign="top" width="33%"><img src="media/features/button-card-loading.webp" width="240" alt="Everyday parts, liquid inside"/><br><b><a href="docs/components.md#button">Button, Card, Loading</a></b><br>Everyday parts, liquid inside</td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%"><img src="media/features/bending-picture.webp" width="240" alt="A picture that bends like jelly"/><br><b><a href="docs/reference.md#liquid-image-warp">Liquid Image</a></b><br>A picture that bends like jelly</td>
    <td align="center" valign="top" width="33%"><img src="media/features/floating-images.webp" width="240" alt="They float like the blobs"/><br><b><a href="docs/reference.md#lavamode">Your Own Images</a></b><br>They float like the blobs</td>
    <td align="center" valign="top" width="33%"><img src="media/features/music-player.webp" width="240" alt="Liquid that moves with the music"/><br><b><a href="docs/reference.md#audio-reactive-functionality">Audio</a></b><br>Liquid that moves with the music</td>
  </tr>
  <tr>
    <td align="center" valign="top" width="33%"><img src="media/features/sign-in.webp" width="240" alt="Liquid that avoids your content"/><br><b><a href="docs/reference.md#ui-obstacle-deflection">Obstacles</a></b><br>Liquid that avoids your content</td>
    <td align="center" valign="top" width="33%"><img src="media/features/lamp-designer.webp" width="240" alt="Add blobs, shake, or pause"/><br><b><a href="docs/reference.md#control-from-code">Control from Code</a></b><br>Add blobs, shake, or pause</td>
    <td align="center" valign="middle" width="33%"><b>And more</b><br><a href="docs/reference.md#lavalampcolors">Theme colors</a><br><a href="docs/reference.md#accessibility-reduced-motion">Reduced motion</a><br><a href="docs/reference.md#adaptive-quality-quality">Adaptive quality</a><br><a href="docs/reference.md#lavalamp-parameters">All parameters</a></td>
  </tr>
</table>

Every recording is a screen of the sample app in the [`app`](app) module. Clone the repository and run it to try them.

## Documentation

- [Components](docs/components.md): code and options of each ready-made component
- [Reference](docs/reference.md): all parameters of `LavaLamp`, colors, touch and sensors, reduced motion, performance, and compatibility
- [Migrating to 3.0](docs/migration-3.0.md): what changes in code written for 2.x
- [Changelog](CHANGELOG.md)

## License

MIT, see [LICENSE](LICENSE). Copyright (c) 2026 Amjad Awadallah

## Author

Amjad Awadallah: [GitHub](https://github.com/amjad-awad-allah) · [LinkedIn](https://www.linkedin.com/in/amjad-awad-allah) · [amjadawadallah.com](https://amjadawadallah.com/) · amjad.awadallah93@gmail.com
