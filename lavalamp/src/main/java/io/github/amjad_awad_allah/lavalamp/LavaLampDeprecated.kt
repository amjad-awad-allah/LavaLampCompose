@file:JvmMultifileClass
@file:JvmName("LavaLampKt")

package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap

/**
 * The parameters of 2.x. They work as before, but are grouped by topic in 3.0. Removed in 4.0.
 *
 * Of two functions that fit a call equally well, the compiler takes the one without low priority. Calls that only use
 * parameters both have in common would be ambiguous otherwise.
 */
@Deprecated(
    "Parameters are grouped by topic since 3.0. See docs/migration-3.0.md.",
    ReplaceWith(
        "LavaLamp(" +
            "modifier = modifier, " +
            "blobCount = blobCount, " +
            "blobScale = blobScale, " +
            "speed = speed, " +
            "interactive = interactive, " +
            "sensorReactive = sensorReactive, " +
            "gravityMode = gravityMode, " +
            "containerMode = containerMode, " +
            "mode = mode, " +
            "background = background, " +
            "colors = colors, " +
            "appearance = LavaAppearance(glassStyle, viscosity, shaderConfig, noiseOverlay, lampRotation), " +
            "physics = LavaPhysics(flowIntensity, pulseSpeed, physicsConfig), " +
            "image = fluidImage?.let { LavaFluidImage(it, imageRestorationStrength, enableTiltDeformation) }, " +
            "audio = LavaAudio(audioFrequencyBands, audioInfluence), " +
            "particles = if (enableParticles) LavaParticles(particleCount) else null, " +
            "colorMixing = if (enableColorMixing) LavaColorMixing(colorMixingRate) else null, " +
            "obstacles = obstacles, " +
            "quality = quality, " +
            "targetFps = targetFps, " +
            "reducedMotion = reducedMotion, " +
            "state = state)",
        "io.github.amjad_awad_allah.lavalamp.LavaAppearance",
        "io.github.amjad_awad_allah.lavalamp.LavaPhysics",
        "io.github.amjad_awad_allah.lavalamp.LavaFluidImage",
        "io.github.amjad_awad_allah.lavalamp.LavaAudio",
        "io.github.amjad_awad_allah.lavalamp.LavaParticles",
        "io.github.amjad_awad_allah.lavalamp.LavaColorMixing"
    )
)
@Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")
@kotlin.internal.LowPriorityInOverloadResolution
@Composable
fun LavaLamp(
    modifier: Modifier = Modifier,
    blobCount: Int = 10,
    blobScale: Float = 1.0f,
    speed: Float = 1.0f,
    flowIntensity: Float = 0.5f,
    interactive: Boolean = true,
    sensorReactive: Boolean = true,
    noiseOverlay: Boolean = true,
    lampRotation: Float = 0f,
    gravityMode: LavaGravity = LavaGravity.UP,
    containerMode: LavaContainerMode = LavaContainerMode.AMBIENT_BACKGROUND,
    glassStyle: LavaGlassStyle = LavaGlassStyle.REALISTIC_3D,
    viscosity: LavaViscosity = LavaViscosity.STANDARD,
    pulseSpeed: Float = 0f,
    mode: LavaMode = LavaMode.Vector(LavaLampStyle.CYBERPUNK),
    background: LavaBackground = LavaBackground.StyleBackdrop,
    physicsConfig: LavaPhysicsConfig = LavaPhysicsConfig(),
    shaderConfig: LavaShaderConfig = LavaShaderConfig(),
    obstacles: List<Rect> = emptyList(),
    fluidImage: ImageBitmap? = null,
    imageRestorationStrength: Float = 0.05f,
    enableTiltDeformation: Boolean = true,
    audioInfluence: Float = 0f,
    audioFrequencyBands: List<Float> = emptyList(),
    enableParticles: Boolean = false,
    particleCount: Int = 80,
    enableColorMixing: Boolean = false,
    colorMixingRate: Float = 0.5f,
    targetFps: Int = 60,
    reducedMotion: Boolean = false,
    colors: LavaLampColors? = null,
    quality: LavaQuality = LavaQuality.AUTO,
    state: LavaLampState = rememberLavaLampState()
) {
    LavaLamp(
        modifier = modifier,
        blobCount = blobCount,
        blobScale = blobScale,
        speed = speed,
        interactive = interactive,
        sensorReactive = sensorReactive,
        gravityMode = gravityMode,
        containerMode = containerMode,
        mode = mode,
        background = background,
        colors = colors,
        appearance = LavaAppearance(glassStyle, viscosity, shaderConfig, noiseOverlay, lampRotation),
        physics = LavaPhysics(flowIntensity, pulseSpeed, physicsConfig),
        image = fluidImage?.let { LavaFluidImage(it, imageRestorationStrength, enableTiltDeformation) },
        audio = LavaAudio(audioFrequencyBands, audioInfluence),
        particles = if (enableParticles) LavaParticles(particleCount) else null,
        colorMixing = if (enableColorMixing) LavaColorMixing(colorMixingRate) else null,
        obstacles = obstacles,
        quality = quality,
        targetFps = targetFps,
        reducedMotion = reducedMotion,
        state = state
    )
}

/** Signature of 2.6, kept so that libraries compiled against it keep working. */
@Suppress("DEPRECATION")
@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@Composable
fun LavaLamp(
    modifier: Modifier = Modifier,
    blobCount: Int = 10,
    blobScale: Float = 1.0f,
    speed: Float = 1.0f,
    flowIntensity: Float = 0.5f,
    interactive: Boolean = true,
    sensorReactive: Boolean = true,
    noiseOverlay: Boolean = true,
    lampRotation: Float = 0f,
    gravityMode: LavaGravity = LavaGravity.UP,
    containerMode: LavaContainerMode = LavaContainerMode.AMBIENT_BACKGROUND,
    glassStyle: LavaGlassStyle = LavaGlassStyle.REALISTIC_3D,
    viscosity: LavaViscosity = LavaViscosity.STANDARD,
    pulseSpeed: Float = 0f,
    mode: LavaMode = LavaMode.Vector(LavaLampStyle.CYBERPUNK),
    background: LavaBackground = LavaBackground.StyleBackdrop,
    physicsConfig: LavaPhysicsConfig = LavaPhysicsConfig(),
    shaderConfig: LavaShaderConfig = LavaShaderConfig(),
    obstacles: List<Rect> = emptyList(),
    fluidImage: ImageBitmap? = null,
    imageRestorationStrength: Float = 0.05f,
    enableTiltDeformation: Boolean = true,
    audioInfluence: Float = 0f,
    audioFrequencyBands: List<Float> = emptyList(),
    enableParticles: Boolean = false,
    particleCount: Int = 80,
    enableColorMixing: Boolean = false,
    colorMixingRate: Float = 0.5f,
    targetFps: Int = 60,
    reducedMotion: Boolean = false
) {
    LavaLamp(
        modifier = modifier,
        blobCount = blobCount,
        blobScale = blobScale,
        speed = speed,
        flowIntensity = flowIntensity,
        interactive = interactive,
        sensorReactive = sensorReactive,
        noiseOverlay = noiseOverlay,
        lampRotation = lampRotation,
        gravityMode = gravityMode,
        containerMode = containerMode,
        glassStyle = glassStyle,
        viscosity = viscosity,
        pulseSpeed = pulseSpeed,
        mode = mode,
        background = background,
        physicsConfig = physicsConfig,
        shaderConfig = shaderConfig,
        obstacles = obstacles,
        fluidImage = fluidImage,
        imageRestorationStrength = imageRestorationStrength,
        enableTiltDeformation = enableTiltDeformation,
        audioInfluence = audioInfluence,
        audioFrequencyBands = audioFrequencyBands,
        enableParticles = enableParticles,
        particleCount = particleCount,
        enableColorMixing = enableColorMixing,
        colorMixingRate = colorMixingRate,
        targetFps = targetFps,
        reducedMotion = reducedMotion,
        colors = null,
        quality = LavaQuality.AUTO
    )
}

/** Signature of 2.7, kept so that libraries compiled against it keep working. */
@Suppress("DEPRECATION")
@Deprecated("Kept for binary compatibility", level = DeprecationLevel.HIDDEN)
@Composable
fun LavaLamp(
    modifier: Modifier = Modifier,
    blobCount: Int = 10,
    blobScale: Float = 1.0f,
    speed: Float = 1.0f,
    flowIntensity: Float = 0.5f,
    interactive: Boolean = true,
    sensorReactive: Boolean = true,
    noiseOverlay: Boolean = true,
    lampRotation: Float = 0f,
    gravityMode: LavaGravity = LavaGravity.UP,
    containerMode: LavaContainerMode = LavaContainerMode.AMBIENT_BACKGROUND,
    glassStyle: LavaGlassStyle = LavaGlassStyle.REALISTIC_3D,
    viscosity: LavaViscosity = LavaViscosity.STANDARD,
    pulseSpeed: Float = 0f,
    mode: LavaMode = LavaMode.Vector(LavaLampStyle.CYBERPUNK),
    background: LavaBackground = LavaBackground.StyleBackdrop,
    physicsConfig: LavaPhysicsConfig = LavaPhysicsConfig(),
    shaderConfig: LavaShaderConfig = LavaShaderConfig(),
    obstacles: List<Rect> = emptyList(),
    fluidImage: ImageBitmap? = null,
    imageRestorationStrength: Float = 0.05f,
    enableTiltDeformation: Boolean = true,
    audioInfluence: Float = 0f,
    audioFrequencyBands: List<Float> = emptyList(),
    enableParticles: Boolean = false,
    particleCount: Int = 80,
    enableColorMixing: Boolean = false,
    colorMixingRate: Float = 0.5f,
    targetFps: Int = 60,
    reducedMotion: Boolean = false,
    colors: LavaLampColors? = null
) {
    LavaLamp(
        modifier = modifier,
        blobCount = blobCount,
        blobScale = blobScale,
        speed = speed,
        flowIntensity = flowIntensity,
        interactive = interactive,
        sensorReactive = sensorReactive,
        noiseOverlay = noiseOverlay,
        lampRotation = lampRotation,
        gravityMode = gravityMode,
        containerMode = containerMode,
        glassStyle = glassStyle,
        viscosity = viscosity,
        pulseSpeed = pulseSpeed,
        mode = mode,
        background = background,
        physicsConfig = physicsConfig,
        shaderConfig = shaderConfig,
        obstacles = obstacles,
        fluidImage = fluidImage,
        imageRestorationStrength = imageRestorationStrength,
        enableTiltDeformation = enableTiltDeformation,
        audioInfluence = audioInfluence,
        audioFrequencyBands = audioFrequencyBands,
        enableParticles = enableParticles,
        particleCount = particleCount,
        enableColorMixing = enableColorMixing,
        colorMixingRate = colorMixingRate,
        targetFps = targetFps,
        reducedMotion = reducedMotion,
        colors = colors,
        quality = LavaQuality.AUTO
    )
}
