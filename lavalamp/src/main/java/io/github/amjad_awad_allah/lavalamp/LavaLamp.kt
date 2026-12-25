package io.github.amjad_awad_allah.lavalamp

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlobs
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawParticles
import kotlin.math.ceil

/**
 * A highly customizable, high-fidelity physics-based Lava Lamp component for Jetpack Compose.
 *
 * It features dynamic viscous fluid metaballs that stretch, merge, and split organically, 3D refraction
 * shaders, hardware accelerometer sloshing, physical obstacle deflection, and liquid image warp
 * with spring-based shape restoration.
 *
 * @param modifier Standard layout modifier to size and position the component.
 * @param blobCount The total number of dynamic liquid blobs to simulate. Must be greater than 0.
 * @param blobScale Multiplier to globally scale up or down the size of all metaballs, which are smaller in small containers. Must be positive.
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
 * @param colors Colors of the liquid and its background, for example taken from the app theme. Takes precedence over the colors of [mode] and its style; null uses those. Overlapping blobs keep these colors instead of glowing brighter. Changes fade in smoothly.
 * @param quality Balance between looks and battery. [LavaQuality.AUTO] saves energy in battery saver mode, on a hot device, and when frames are late; [targetFps] stays the upper limit.
 * @param state Pauses the lamp, adds blobs, or shakes it from code. See [rememberLavaLampState].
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
    reducedMotion: Boolean = false,
    colors: LavaLampColors? = null,
    quality: LavaQuality = LavaQuality.AUTO,
    state: LavaLampState = rememberLavaLampState()
) {
    require(blobCount > 0) { "LavaLamp: blobCount must be greater than 0 (provided: $blobCount)" }
    require(blobScale > 0f) { "LavaLamp: blobScale must be positive (provided: $blobScale)" }
    require(speed >= 0f) { "LavaLamp: speed cannot be negative (provided: $speed)" }
    require(flowIntensity >= 0f) { "LavaLamp: flowIntensity cannot be negative (provided: $flowIntensity)" }
    require(pulseSpeed >= 0f) { "LavaLamp: pulseSpeed cannot be negative (provided: $pulseSpeed)" }
    require(imageRestorationStrength >= 0f) { "LavaLamp: imageRestorationStrength cannot be negative (provided: $imageRestorationStrength)" }
    require(audioInfluence >= 0f) { "LavaLamp: audioInfluence cannot be negative (provided: $audioInfluence)" }
    require(particleCount >= 0) { "LavaLamp: particleCount cannot be negative (provided: $particleCount)" }

    val targetColors = remember(colors, mode) { colors ?: mode.colors() }
    val backgroundColor by animateColorAsState(
        targetValue = if (background == LavaBackground.Transparent) Color.Transparent else targetColors.background,
        animationSpec = ColorFade,
        label = "lava background"
    )
    val blobImages = (mode as? LavaMode.Png)?.images
    val customBackground = background as? LavaBackground.Custom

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

    LaunchedEffect(blobCount) { simulation.populateBlobs(blobCount, targetColors.blobs) }
    // Recolors in place, so that a new style does not restart the flow
    LaunchedEffect(targetColors.blobs) { simulation.recolorBlobs(targetColors.blobs) }
    LaunchedEffect(enableParticles, particleCount, size) {
        simulation.populateParticles(if (enableParticles) particleCount else 0, size.width, size.height)
    }
    if (state.isPaused) {
        // Nothing steps the simulation now, so changes that are visible in a still picture are applied here
        LaunchedEffect(simulation, blobCount, targetColors.blobs, enableParticles, particleCount, size, fluidImage) {
            simulation.settleStill()
        }
    }

    LavaSensorEffect(
        enabled = sensorReactive && !state.isPaused && (fluidImage == null || enableTiltDeformation),
        sensors = simulation.sensors
    )
    val governor = rememberLavaQualityGovernor(isActive = quality == LavaQuality.AUTO)
    val level = if (quality == LavaQuality.AUTO) governor.level else quality
    LavaFrameLoop(simulation, state, targetFps.coerceAtMost(level.maxFps), governor)

    val blobFactor = LavaChamber(size.width.toFloat(), size.height.toFloat()).blobFactor
    val metaballEffect = remember(viscosity, shaderConfig, fluidImage == null, blobFactor, level) {
        if (fluidImage == null) {
            val light = if (level == LavaQuality.LOW) shaderConfig.copy(enabled = false) else shaderConfig
            LavaMetaballEffect.create(LavaMelt.of(viscosity).scaledBy(blobFactor * level.renderScale), light)
        } else {
            null
        }
    }
    // Without the effect there is little to save, and image slices would only lose detail
    val renderScale = if (metaballEffect == null) 1f else level.renderScale

    // The presets are tuned to glow where blobs overlap. Theme colors have to stay recognizable instead, and would
    // add up to white, which is invisible on a light background.
    val blobBlendMode = if (colors == null) BlendMode.Plus else BlendMode.SrcOver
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
            val glassPath = remember(chamber) {
                with(chamber) { LavaRenderUtils.buildGlassBottlePath(lampWidth, lampHeight, glassTop, glassBottom, centerX, centerY) }
            }

            customBackground?.wholeImage?.let { image ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawImage(image = image, dstSize = size)
                }
            }

            if (isBottle) {
                val backdropColor by animateColorAsState(targetColors.chamberBackdrop, ColorFade, label = "lava chamber")
                GlassBottleBackdrop(chamber, glassPath, backdropColor, customBackground?.chamberImage)
            }
            val bottomColor by animateColorAsState(targetColors.blobs.first(), ColorFade, label = "lava bottom")
            val topColor by animateColorAsState(targetColors.blobs.last(), ColorFade, label = "lava top")
            val bottomPoolBrush = remember(bottomColor, chamber) {
                reservoirBrush(bottomColor, Offset(chamber.centerX, chamber.glassBottom + 20f), chamber.lampWidth * 0.45f)
            }
            val topPoolBrush = remember(topColor, chamber) {
                reservoirBrush(topColor, Offset(chamber.centerX, chamber.glassTop - 15f), chamber.lampWidth * 0.32f)
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .lavaTouchDetector(interactive, simulation.touch)
                    .renderAt(renderScale)
                    .graphicsLayer { renderEffect = metaballEffect }
            ) {
                scale(renderScale, pivot = Offset.Zero) {
                    if (isBottle) {
                        clipPath(glassPath) {
                            // Glowing reservoirs at both ends of the bottle
                            drawCircle(bottomPoolBrush, chamber.lampWidth * 0.45f, Offset(chamber.centerX, chamber.glassBottom + 20f))
                            drawCircle(topPoolBrush, chamber.lampWidth * 0.32f, Offset(chamber.centerX, chamber.glassTop - 15f))
                            drawBlobs(simulation, config, chamber, blobImages, pulseSpeed, blobBlendMode)
                        }
                    } else {
                        drawBlobs(simulation, config, chamber, blobImages, pulseSpeed, blobBlendMode)
                    }
                }
            }

            if (enableParticles) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (isBottle) {
                        clipPath(glassPath) { drawParticles(simulation, targetColors.blobs) }
                    } else {
                        drawParticles(simulation, targetColors.blobs)
                    }
                }
            }

            if (hasChrome) GlassBottleChrome(chamber, glassPath, noisePaint)
        }
    }
}

/** Matches the fade of the blobs in [LavaSimulation.recolorBlobs]. */
private val ColorFade = tween<Color>(durationMillis = (LavaSimulation.RECOLOR_SECONDS * 1000).toInt())

/** Colors to use when the caller sets none. PNG blobs only need a background, taken from the default style. */
private fun LavaMode.colors(): LavaLampColors = when (this) {
    is LavaMode.Vector -> {
        val custom = customColors?.takeIf { it.isNotEmpty() }
        if (custom == null) style.toColors() else LavaLampColors(custom, style.backgroundColor, style.chamberBackdrop)
    }
    is LavaMode.Png -> LavaLampStyle.CYBERPUNK.toColors()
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

/**
 * Lays out what follows at [scale] times its size and stretches it back. An effect in there has fewer pixels to
 * compute: the layer it needs is as large as the layout, whatever it is stretched to later.
 */
internal fun Modifier.renderAt(scale: Float): Modifier = if (scale == 1f) this else layout { measurable, constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    // Rounded up, so that the stretched picture never ends short of the edge
    val placeable = measurable.measure(Constraints.fixed(ceil(width * scale).toInt(), ceil(height * scale).toInt()))
    layout(width, height) {
        placeable.placeWithLayer(0, 0) {
            scaleX = 1f / scale
            scaleY = 1f / scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

/**
 * Steps [simulation] on display frames, at most [targetFps] times per second, while the app is visible and the lamp
 * is not paused. Tells [governor] when the frames came.
 */
@Composable
private fun LavaFrameLoop(simulation: LavaSimulation, state: LavaLampState, targetFps: Int, governor: LavaQualityGovernor) {
    if (state.isPaused) return
    val currentTargetFps by rememberUpdatedState(targetFps)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, simulation, state) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            simulation.onLoopStarted()
            runFrameLoop({ currentTargetFps }, governor) { elapsedSeconds ->
                state.deliverTo(simulation)
                simulation.step(elapsedSeconds)
            }
        }
    }
}

/** Signature of 2.6, kept so that libraries compiled against it keep working. */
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
