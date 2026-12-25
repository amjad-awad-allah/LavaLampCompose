@file:JvmMultifileClass
@file:JvmName("LavaLampKt")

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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlobs
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawParticles
import kotlin.math.ceil

/**
 * A lava lamp whose blobs rise, meet, melt together, and part again. They react to touch, tilting, and shaking.
 *
 * ```
 * LavaLamp(Modifier.fillMaxSize(), blobCount = 8, physics = LavaPhysics(pulseSpeed = 2f))
 * ```
 *
 * Sizes and speeds follow the density of the screen, so that the lamp looks alike on every device.
 *
 * @param blobCount Number of blobs at the start. Must be greater than 0.
 * @param blobScale Scales the size of all blobs, which are 19 to 30 dp in radius and smaller in small containers. Must be positive.
 * @param speed Scales how fast the liquid moves. Cannot be negative.
 * @param interactive Lets users drag, fling, and stretch blobs.
 * @param sensorReactive Lets tilting and shaking the device move the liquid.
 * @param gravityMode Where the liquid flows: [LavaGravity.UP] like in a real lamp, [LavaGravity.DOWN], or [LavaGravity.ZERO_GRAVITY].
 * @param containerMode Fills the whole area ([LavaContainerMode.AMBIENT_BACKGROUND]) or a [LavaContainerMode.GLASS_BOTTLE].
 * @param mode Draws blobs in the colors of a preset ([LavaMode.Vector]) or images ([LavaMode.Png]).
 * @param background What is behind the liquid: the color of the style, nothing, or images.
 * @param colors Colors of the liquid and its background, for example taken from the app theme. Takes precedence over the colors of [mode] and its style; null uses those. Overlapping blobs keep these colors instead of glowing brighter. Changes fade in smoothly.
 * @param appearance Look of the glass and of the surface of the liquid.
 * @param physics Liveliness, pulse, and forces.
 * @param image Shows an image that turns liquid instead of blobs.
 * @param audio Sound that the liquid reacts to.
 * @param particles Adds glowing dust.
 * @param colorMixing Lets blobs that touch take on each other's color.
 * @param obstacles Rectangles that the blobs flow around, such as the bounds of buttons. In pixels, relative to the lamp.
 * @param quality Balance between looks and battery. [LavaQuality.AUTO] saves energy in battery saver mode, on a hot device, and when frames are late.
 * @param targetFps Upper limit for the frame rate at any [quality].
 * @param reducedMotion Calms the liquid and turns off shaking, tilting, breathing, and pulsing, for users who are sensitive to motion.
 * @param state Pauses the lamp, adds blobs, or shakes it from code. See [rememberLavaLampState].
 */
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
) {
    require(blobCount > 0) { "LavaLamp: blobCount must be greater than 0 (provided: $blobCount)" }
    require(blobScale > 0f) { "LavaLamp: blobScale must be positive (provided: $blobScale)" }
    require(speed >= 0f) { "LavaLamp: speed cannot be negative (provided: $speed)" }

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
        flowIntensity = physics.flowIntensity,
        interactive = interactive,
        gravityMode = gravityMode,
        containerMode = containerMode,
        physics = physics.forces,
        obstacles = obstacles,
        fluidImage = image?.bitmap,
        imageRestorationStrength = image?.restorationStrength ?: 0f,
        tiltDeformation = image?.tiltDeformation ?: true,
        audioInfluence = audio?.influence ?: 0f,
        audioBands = audio?.bands.orEmpty(),
        particlesEnabled = particles != null,
        colorMixing = colorMixing != null,
        colorMixingRate = colorMixing?.rate ?: 0f,
        reducedMotion = reducedMotion
    )
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current.density
    val chamber = remember(size, density) { LavaChamber.ofPixels(size.width, size.height, density) }
    val simulation = remember { LavaSimulation(config) }
    SideEffect {
        simulation.config = config
        simulation.chamber = chamber
    }

    LaunchedEffect(blobCount) { simulation.populateBlobs(blobCount, targetColors.blobs) }
    // Recolors in place, so that a new style does not restart the flow
    LaunchedEffect(targetColors.blobs) { simulation.recolorBlobs(targetColors.blobs) }
    LaunchedEffect(particles, chamber) { simulation.populateParticles(particles?.count ?: 0, chamber) }
    if (state.isPaused) {
        // Nothing steps the simulation now, so changes that are visible in a still picture are applied here
        LaunchedEffect(simulation, blobCount, targetColors.blobs, particles, chamber, image) {
            simulation.settleStill()
        }
    }

    LavaSensorEffect(
        enabled = sensorReactive && !state.isPaused && (image == null || image.tiltDeformation),
        sensors = simulation.sensors
    )
    val governor = rememberLavaQualityGovernor(isActive = quality == LavaQuality.AUTO)
    val level = if (quality == LavaQuality.AUTO) governor.level else quality
    LavaFrameLoop(simulation, state, targetFps.coerceAtMost(level.maxFps), governor)

    val viscosity = appearance.viscosity
    val shader = appearance.shader
    val blobPixels = chamber.blobFactor * chamber.pixelsPerUnit
    val metaballEffect = remember(viscosity, shader, image == null, blobPixels, level) {
        if (image == null) {
            val light = if (level == LavaQuality.LOW) shader.copy(enabled = false) else shader
            LavaMetaballEffect.create(LavaMelt.of(viscosity).scaledBy(blobPixels * level.renderScale), light)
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
    val hasChrome = isBottle && appearance.glassStyle == LavaGlassStyle.REALISTIC_3D
    val noisePaint = rememberNoisePaint(enabled = appearance.noiseOverlay && hasChrome)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = appearance.rotation }
            .background(backgroundColor)
            .onSizeChanged { size = it }
    ) {
        if (size.width > 0 && size.height > 0) {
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
                scale(renderScale * chamber.pixelsPerUnit, pivot = Offset.Zero) {
                    if (isBottle) {
                        clipPath(glassPath) {
                            // Glowing reservoirs at both ends of the bottle
                            drawCircle(bottomPoolBrush, chamber.lampWidth * 0.45f, Offset(chamber.centerX, chamber.glassBottom + 20f))
                            drawCircle(topPoolBrush, chamber.lampWidth * 0.32f, Offset(chamber.centerX, chamber.glassTop - 15f))
                            drawBlobs(simulation, config, chamber, blobImages, physics.pulseSpeed, blobBlendMode)
                        }
                    } else {
                        drawBlobs(simulation, config, chamber, blobImages, physics.pulseSpeed, blobBlendMode)
                    }
                }
            }

            if (particles != null) {
                LavaCanvas(chamber) {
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

/** Fills the lamp and draws in the units of [chamber]. */
@Composable
internal fun LavaCanvas(chamber: LavaChamber, onDraw: DrawScope.() -> Unit) {
    Canvas(Modifier.fillMaxSize()) { scale(chamber.pixelsPerUnit, pivot = Offset.Zero) { onDraw() } }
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
