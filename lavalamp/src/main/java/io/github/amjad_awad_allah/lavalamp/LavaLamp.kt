package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlobs
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawParticles
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * A highly customizable, high-fidelity physics-based Lava Lamp component for Jetpack Compose.
 *
 * It features dynamic viscous fluid metaballs that stretch, merge, and split organically, 3D refraction
 * shaders, hardware accelerometer sloshing, physical obstacle deflection, and liquid image warp
 * with spring-based shape restoration.
 *
 * @param modifier Standard layout modifier to size and position the component.
 * @param blobCount The total number of dynamic liquid blobs to simulate. Must be greater than 0.
 * @param blobScale Multiplier to globally scale up or down the size of all metaballs. Must be positive.
 * @param speed Physics simulation time delta multiplier to speed up or slow down movement. Cannot be negative.
 * @param flowIntensity Liveliness of the flow: scales how fast the whole simulation evolves, on top of [speed]. Cannot be negative.
 * @param interactive When true, lets users touch, drag, fling, and stretch metaballs.
 * @param sensorReactive When true, uses device accelerometer sensor data to slosh liquid dynamically.
 * @param noiseOverlay Adds a premium cinematic analog micro-grain matte overlay. Only drawn for a [LavaContainerMode.GLASS_BOTTLE] with [LavaGlassStyle.REALISTIC_3D].
 * @param lampRotation Rotational tilt offset in degrees for the entire visual canvas.
 * @param gravityMode Direction of gravity/buoyancy: [LavaGravity.UP] (Classic), [LavaGravity.DOWN], or [LavaGravity.ZERO_GRAVITY].
 * @param containerMode Renders either inside a classic skeuomorphic [LavaContainerMode.GLASS_BOTTLE] or full-screen [LavaContainerMode.AMBIENT_BACKGROUND].
 * @param glassStyle Style of glass/reflections when using [LavaContainerMode.GLASS_BOTTLE]: [LavaGlassStyle.REALISTIC_3D] or flat [LavaGlassStyle.FLAT_2D].
 * @param viscosity Visual cohesion of neighboring blobs (blur and threshold mapping; needs API 31+, does not affect the physics): [LavaViscosity.WATER], [LavaViscosity.STANDARD], or [LavaViscosity.THICK_HONEY].
 * @param pulseSpeed Rhythmical breathing speed in radians per simulated second, so it also follows [speed] and [flowIntensity] (0f to disable). Cannot be negative.
 * @param mode Renders either procedural color-gradient vectors ([LavaMode.Vector]) or custom floating PNG assets ([LavaMode.Png]).
 * @param background Renders styled gradient backdrops ([LavaBackground.StyleBackdrop]), transparent ([LavaBackground.Transparent]), or custom textures ([LavaBackground.Custom]).
 * @param physicsConfig Advanced parameters to fine-tune damping, touch influence, and soft repulsion weights.
 * @param shaderConfig Parameters to customize the 3D AGSL refraction strength, specular shininess, and light vectors.
 * @param obstacles Interactive bounding rectangles (e.g. from UI buttons/cards) that metaballs physically deflect around.
 * @param fluidImage A source bitmap image to liquefy, slice, and warp under physical forces before smoothly restoring back to its original layout.
 * @param imageRestorationStrength Proportional spring stiffness pulling image slices back to their original rest coordinate (0f to disable). Cannot be negative.
 * @param enableTiltDeformation Allows device accelerometer tilt sloshing when in fluid image mode.
 * @param audioInfluence Strength of the response to [audioFrequencyBands]: blob size and glow up to 1f, and movement speed beyond that (0f disables audio reactivity). Cannot be negative.
 * @param audioFrequencyBands Normalized frequency band amplitudes in range [0..1] (e.g. Bass, Mid, Treble) used to modulate blob dynamics and buoyancy.
 * @param enableParticles When true, enables micro-particle dust effects drifting through the fluid chamber.
 * @param particleCount The total number of micro-particles to simulate when [enableParticles] is true. Cannot be negative.
 * @param enableColorMixing When true, dynamically blends colors of adjacent blobs on proximity and collision.
 * @param colorMixingRate Rate of HSV color convergence when [enableColorMixing] is enabled.
 * @param targetFps Target frames per second for physics computation and rendering (default: 60).
 * @param reducedMotion When true, dampens fluid movement and disables shake, tilt, breathing, and pulse dynamics for accessibility.
 */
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
    obstacles: List<androidx.compose.ui.geometry.Rect> = emptyList(),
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
    require(blobCount > 0) { "LavaLamp: blobCount must be greater than 0 (provided: $blobCount)" }
    require(blobScale > 0f) { "LavaLamp: blobScale must be positive (provided: $blobScale)" }
    require(speed >= 0f) { "LavaLamp: speed cannot be negative (provided: $speed)" }
    require(flowIntensity >= 0f) { "LavaLamp: flowIntensity cannot be negative (provided: $flowIntensity)" }
    require(pulseSpeed >= 0f) { "LavaLamp: pulseSpeed cannot be negative (provided: $pulseSpeed)" }
    require(imageRestorationStrength >= 0f) { "LavaLamp: imageRestorationStrength cannot be negative (provided: $imageRestorationStrength)" }
    require(audioInfluence >= 0f) { "LavaLamp: audioInfluence cannot be negative (provided: $audioInfluence)" }
    require(particleCount >= 0) { "LavaLamp: particleCount cannot be negative (provided: $particleCount)" }

    // Metallic cap, base, and backdrop colors of the PNG mode come from the default style
    val style = when (mode) {
        is LavaMode.Vector -> mode.style
        is LavaMode.Png -> LavaLampStyle.CYBERPUNK
    }
    val activeColors = when (mode) {
        is LavaMode.Vector -> mode.customColors?.takeIf { it.isNotEmpty() } ?: mode.style.colors
        is LavaMode.Png -> style.colors
    }
    val blobImages = (mode as? LavaMode.Png)?.images
    val customBackground = background as? LavaBackground.Custom
    val backgroundColor = if (background == LavaBackground.Transparent) Color.Transparent else style.backgroundColor

    val config = LavaSimulationConfig(
        blobScale = blobScale,
        speed = speed,
        flowIntensity = flowIntensity,
        interactive = interactive,
        gravityMode = gravityMode,
        containerMode = containerMode,
        physics = physicsConfig,
        obstacles = obstacles,
        fluidImage = fluidImage,
        imageRestorationStrength = imageRestorationStrength,
        tiltDeformation = enableTiltDeformation,
        audioInfluence = audioInfluence,
        audioBands = audioFrequencyBands,
        particlesEnabled = enableParticles,
        colorMixing = enableColorMixing,
        colorMixingRate = colorMixingRate,
        reducedMotion = reducedMotion
    )
    var size by remember { mutableStateOf(IntSize.Zero) }
    val simulation = remember { LavaSimulation(config) }
    SideEffect {
        simulation.config = config
        simulation.resize(size.width, size.height)
    }

    LaunchedEffect(blobCount) { simulation.populateBlobs(blobCount, activeColors) }
    // Recolors in place, so that a new style does not restart the flow
    LaunchedEffect(activeColors) { simulation.recolorBlobs(activeColors) }
    LaunchedEffect(enableParticles, particleCount, size) {
        simulation.populateParticles(if (enableParticles) particleCount else 0, size.width, size.height)
    }

    LavaSensorEffect(
        enabled = sensorReactive && (fluidImage == null || enableTiltDeformation),
        sensors = simulation.sensors
    )
    LavaFrameLoop(simulation, targetFps)

    // The shader is compiled once; the effect is rebuilt when one of its inputs changes
    val shader = remember(shaderConfig.enabled) { LavaMetaballEffect.createShader(shaderConfig) }
    val metaballEffect = remember(viscosity, shaderConfig, fluidImage == null, shader) {
        if (fluidImage == null) LavaMetaballEffect.create(LavaMelt.of(viscosity), shaderConfig, shader) else null
    }

    val isBottle = containerMode == LavaContainerMode.GLASS_BOTTLE
    val hasChrome = isBottle && glassStyle == LavaGlassStyle.REALISTIC_3D
    val noisePaint = rememberNoisePaint(enabled = noiseOverlay && hasChrome)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = lampRotation }
            .background(backgroundColor)
            .onSizeChanged { size = it }
    ) {
        if (size.width > 0 && size.height > 0) {
            val chamber = remember(size) { LavaChamber(size.width.toFloat(), size.height.toFloat()) }
            val bottomPoolBrush = remember(activeColors, chamber) {
                reservoirBrush(activeColors.first(), Offset(chamber.centerX, chamber.glassBottom + 20f), chamber.lampWidth * 0.45f)
            }
            val topPoolBrush = remember(activeColors, chamber) {
                reservoirBrush(activeColors.last(), Offset(chamber.centerX, chamber.glassTop - 15f), chamber.lampWidth * 0.32f)
            }
            val glassPath = remember(chamber) {
                with(chamber) { LavaRenderUtils.buildGlassBottlePath(lampWidth, lampHeight, glassTop, glassBottom, centerX, centerY) }
            }

            customBackground?.wholeImage?.let { image ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawImage(image = image, dstSize = size)
                }
            }

            if (isBottle) {
                GlassBottleBackdrop(chamber, glassPath, style.chamberBackdrop, customBackground?.chamberImage)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .lavaTouchDetector(interactive, simulation.touch)
                    .graphicsLayer { renderEffect = metaballEffect }
            ) {
                if (isBottle) {
                    clipPath(glassPath) {
                        // Glowing reservoirs at both ends of the bottle
                        drawCircle(bottomPoolBrush, chamber.lampWidth * 0.45f, Offset(chamber.centerX, chamber.glassBottom + 20f))
                        drawCircle(topPoolBrush, chamber.lampWidth * 0.32f, Offset(chamber.centerX, chamber.glassTop - 15f))
                        drawBlobs(simulation, config, chamber, blobImages, pulseSpeed)
                    }
                } else {
                    drawBlobs(simulation, config, chamber, blobImages, pulseSpeed)
                }
            }

            if (enableParticles) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (isBottle) {
                        clipPath(glassPath) { drawParticles(simulation, activeColors) }
                    } else {
                        drawParticles(simulation, activeColors)
                    }
                }
            }

            if (hasChrome) GlassBottleChrome(chamber, glassPath, noisePaint)
        }
    }
}

/** Glow of the liquid that collects at one end of the bottle. */
private fun reservoirBrush(color: Color, center: Offset, radius: Float) = Brush.radialGradient(
    0.0f to color,
    0.45f to color,
    0.75f to color.copy(alpha = 0.6f),
    1.0f to Color.Transparent,
    center = center,
    radius = radius
)

/** Steps [simulation] on display frames, at most [targetFps] times per second, while the app is visible. */
@Composable
private fun LavaFrameLoop(simulation: LavaSimulation, targetFps: Int) {
    val currentTargetFps by rememberUpdatedState(targetFps)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, simulation) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val frameLimiter = LavaFrameLimiter()
            simulation.onLoopStarted()
            while (isActive) {
                val elapsedSeconds = frameLimiter.onFrame(withFrameNanos { it }, currentTargetFps)
                if (elapsedSeconds == LavaFrameLimiter.SKIP) {
                    // Sleep through long gaps, waking early enough not to miss the frame that is due.
                    val sleepMillis = frameLimiter.remainingNanos / 1_000_000L - 8L
                    if (sleepMillis > 0L) delay(sleepMillis)
                    continue
                }
                simulation.step(elapsedSeconds.coerceAtMost(0.066f))
            }
        }
    }
}
