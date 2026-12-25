package io.github.amjad_awad_allah.lavalamp

import androidx.annotation.FloatRange
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlob

/** Default values of [LavaLoadingIndicator]. */
object LavaLoadingIndicatorDefaults {
    /** Colors used when none are given. */
    val Colors: List<Color> = LavaLampStyle.CYBERPUNK.colors

    /** Color of the empty part, a faint tint of the first liquid color. */
    fun trackColor(colors: List<Color>): Color = colors.first().copy(alpha = 0.16f)
}

/**
 * Shows that something of unknown length is in progress: droplets circle, split from a drop, and melt back into it.
 *
 * On API 30 and lower the drops overlap softly instead of melting together.
 *
 * @param modifier Use it to change the size, which is 48 dp by default. Works from 24 dp.
 * @param colors Colors of the drops, for example from the app theme. Must not be empty.
 * @param reducedMotion Slows down and keeps the drops together, for users who are sensitive to motion. If animations
 * are turned off in the system settings, the indicator stands still in any case.
 */
@Composable
fun LavaLoadingIndicator(
    modifier: Modifier = Modifier,
    colors: List<Color> = LavaLoadingIndicatorDefaults.Colors,
    reducedMotion: Boolean = false
) {
    require(colors.isNotEmpty()) { "LavaLoadingIndicator: colors must not be empty" }
    val phase = rememberLoopPhase(reducedMotion)
    val brushes = remember(colors) {
        List(LavaLoadingMotion.BLOB_COUNT) { LavaRenderer.blobBrush(colors[it % colors.size]) }
    }

    Box(
        modifier
            .progressSemantics()
            .size(DefaultSize)
            .meltingLayer(LavaLoadingMotion.DROPLET_RADIUS)
            .drawBehind {
                val unit = size.minDimension
                val left = (size.width - unit) / 2f
                val top = (size.height - unit) / 2f
                for (i in 0 until LavaLoadingMotion.BLOB_COUNT - 1) {
                    drawBlob(
                        brush = brushes[i + 1],
                        x = left + unit * LavaLoadingMotion.dropletX(i, phase.value, reducedMotion),
                        y = top + unit * LavaLoadingMotion.dropletY(i, phase.value, reducedMotion),
                        radius = unit * LavaLoadingMotion.DROPLET_RADIUS
                    )
                }
                drawBlob(brushes[0], left + unit / 2f, top + unit / 2f, unit * LavaLoadingMotion.CENTER_RADIUS)
            }
    )
}

/**
 * Shows how much of something is done: liquid rises in a round container, with waves and jumping bubbles.
 *
 * @param progress Returns the finished part from 0 to 1; values outside are clamped. It is read while drawing, so
 * frequent changes do not recompose. The liquid jumps to a new value; animate it for a smooth rise.
 * @param modifier Use it to change the size, which is 48 dp by default. Works from 24 dp.
 * @param colors The first colors the surface, the second the depth. Must not be empty; more than two are ignored.
 * @param trackColor Color of the empty container.
 * @param reducedMotion Calms the waves and keeps the bubbles in, for users who are sensitive to motion.
 */
@Composable
fun LavaLoadingIndicator(
    @FloatRange(from = 0.0, to = 1.0) progress: () -> Float,
    modifier: Modifier = Modifier,
    colors: List<Color> = LavaLoadingIndicatorDefaults.Colors,
    trackColor: Color = LavaLoadingIndicatorDefaults.trackColor(colors),
    reducedMotion: Boolean = false
) {
    require(colors.isNotEmpty()) { "LavaLoadingIndicator: colors must not be empty" }
    val phase = rememberLoopPhase(reducedMotion)
    fun current() = progress().let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }

    Box(
        modifier
            .semantics(mergeDescendants = true) { progressBarRangeInfo = ProgressBarRangeInfo(current(), 0f..1f) }
            .size(DefaultSize)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .meltingLayer(LavaLoadingMotion.BUBBLE_RADIUS)
                .drawWithCache {
                    val liquid = Brush.verticalGradient(listOf(colors.first(), colors[1 % colors.size]))
                    val bubble = LavaRenderer.blobBrush(colors.first())
                    val path = Path()
                    onDrawBehind {
                        val part = current()
                        val surface = size.height * LavaLoadingMotion.surface(part)
                        for (i in 0 until LavaLoadingMotion.BUBBLE_COUNT) {
                            drawBlob(
                                brush = bubble,
                                x = size.width * LavaLoadingMotion.bubbleX(i),
                                y = surface + size.height * LavaLoadingMotion.bubbleDepth(i, part, phase.value, reducedMotion),
                                radius = size.minDimension * LavaLoadingMotion.BUBBLE_RADIUS
                            )
                        }
                        // Relative to the surface, which therefore always has the color of the bubbles
                        path.rewind()
                        path.moveTo(0f, size.height * 1.2f)
                        for (i in 0..WAVE_SEGMENTS) {
                            val x = i / WAVE_SEGMENTS.toFloat()
                            path.lineTo(x * size.width, size.height * LavaLoadingMotion.wave(x, part, phase.value, reducedMotion))
                        }
                        path.lineTo(size.width, size.height * 1.2f)
                        path.close()
                        translate(top = surface) { drawPath(path, liquid) }
                    }
                }
        )
    }
}

private val DefaultSize = 48.dp
private const val WAVE_SEGMENTS = 24

/** Softer light than on a lamp, so that small shapes keep their color. */
private val IndicatorLight = LavaShaderConfig(specularIntensity = 0.35f)

/** Position in the loop from 0 to 1. Follows the system's animation scale, including "remove animations". */
@Composable
private fun rememberLoopPhase(reducedMotion: Boolean): State<Float> =
    rememberInfiniteTransition(label = "lava loading").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (reducedMotion) 6000 else 2400, easing = LinearEasing)),
        label = "phase"
    )

/** Draws the content in a layer that melts blobs with a radius of [blobRadius] times the size. */
@Composable
private fun Modifier.meltingLayer(blobRadius: Float): Modifier {
    val effects = remember { LavaEffectCache(IndicatorLight) }
    return graphicsLayer { renderEffect = effects.forBlobRadius(size.minDimension * blobRadius) }
}
