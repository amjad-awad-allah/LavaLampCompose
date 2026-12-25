package io.github.amjad_awad_allah.lavalamp

import androidx.annotation.IntRange
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Default values of [LavaLogo]. */
object LavaLogoDefaults {
    val Colors: List<Color> = listOf(Color(0xFF7C5CFF), Color(0xFFFF5C9A), Color(0xFFFFA35C), Color(0xFF3CC8F0))

    /** Enough for most icons. More follow fine shapes better on the way. */
    const val BlobCount: Int = 28
}

/**
 * Blobs that drift about, gather to form a logo or an icon, and melt again.
 *
 * ```
 * var isFormed by remember { mutableStateOf(false) }
 * LavaLogo(painterResource(R.drawable.logo), "Acme", isFormed, Modifier.size(200.dp))
 * ```
 *
 * The finished shape has exactly the outline of the [painter], filled with flowing [colors]. Changing [isFormed] on the
 * way turns the blobs around. A new [painter] lets them melt first, and then gather in the new shape. On API 30 and lower
 * the blobs overlap instead of melting together.
 *
 * @param painter Gives the shape: whatever it leaves transparent stays empty. Its own colors do not matter. Use a
 * vector or an image with a transparent background that is already loaded.
 * @param contentDescription What screen readers say, or null if the logo is only decoration.
 * @param isFormed Whether the blobs form the shape or drift.
 * @param modifier Size and place. The shape is fitted into it, and the blobs drift in all of it.
 * @param colors Colors of the blobs. Must not be empty.
 * @param blobCount Number of blobs, from 1 to 40.
 * @param reducedMotion Calms the blobs, and lets the finished shape stand still, for users who are sensitive to motion. If
 * animations are turned off in the system settings, the logo appears and melts at once.
 */
@Composable
fun LavaLogo(
    painter: Painter,
    contentDescription: String?,
    isFormed: Boolean,
    modifier: Modifier = Modifier,
    colors: List<Color> = LavaLogoDefaults.Colors,
    @IntRange(from = 1, to = 40) blobCount: Int = LavaLogoDefaults.BlobCount,
    reducedMotion: Boolean = false
) {
    require(colors.isNotEmpty()) { "LavaLogo: colors must not be empty" }
    require(blobCount in 1..MAX_BLOBS) { "LavaLogo: blobCount must be between 1 and $MAX_BLOBS (provided: $blobCount)" }
    val motion = remember { LavaLogoMotion(isFormed) }
    val shapes = remember { LogoShapes() }
    LaunchedEffect(painter, blobCount) {
        val picture = painter.toMask(LavaLogoPlan.GRID)
        val plan = withContext(Dispatchers.Default) {
            val pixels = picture.toPixelMap()
            LavaLogoPlan.of(picture.width, picture.height, blobCount) { x, y -> pixels[x, y].alpha > 0.5f }
        }
        shapes.offer(LogoShape(painter, plan))
    }
    Motion(motion, shapes, isFormed, reducedMotion)

    val description = if (contentDescription == null) {
        Modifier
    } else {
        Modifier.semantics { this.contentDescription = contentDescription; role = Role.Image }
    }
    Box(modifier.defaultMinSize(24.dp, 24.dp).then(description), propagateMinConstraints = true) {
        val shape = shapes.shown
        if (shape != null) Blobs(motion, shape.plan, colors)
        Spacer(Modifier.drawWithCache { drawFinishedShape(motion, shape?.painter ?: painter, shape?.plan, colors) })
    }
}

private class LogoShape(val painter: Painter, val plan: LavaLogoPlan)

/** The shape that is shown, and the one that follows once the blobs have left it. */
private class LogoShapes {
    var shown by mutableStateOf<LogoShape?>(null)
        private set
    var next by mutableStateOf<LogoShape?>(null)
        private set

    fun offer(shape: LogoShape) {
        // painterResource() sometimes returns a new painter for the same picture, which is nothing to melt for
        if (shown == null || shown?.plan == shape.plan) {
            shown = shape
            next = null
        } else {
            next = shape
        }
    }

    fun showNext() {
        shown = next ?: return
        next = null
    }
}

@Composable
private fun Motion(motion: LavaLogoMotion, shapes: LogoShapes, isFormed: Boolean, isCalm: Boolean) {
    LaunchedEffect(motion, shapes.shown, shapes.next, isFormed, isCalm) {
        val timeScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        val evenRadius = shapes.shown?.plan?.evenRadius ?: 0f
        if (timeScale == 0f) {
            shapes.showNext()
            motion.snapTo(isFormed, shapes.shown?.plan?.evenRadius ?: 0f)
            return@LaunchedEffect
        }
        val target = isFormed && shapes.next == null
        var last = withInfiniteAnimationFrameNanos { it }
        // A finished shape that stands still needs no frames until it melts
        while (!isCalm || !target || motion.form < 1f) {
            withInfiniteAnimationFrameNanos { now ->
                motion.step((now - last) / 1_000_000_000f / timeScale, target, isCalm, evenRadius)
                last = now
            }
            if (motion.form == 0f) shapes.showNext()
        }
    }
}

/** The blobs on their way, until the finished shape has covered them. */
@Composable
private fun Blobs(motion: LavaLogoMotion, plan: LavaLogoPlan, colors: List<Color>) {
    val effects = remember { LavaEffectCache(LogoLight) }
    val paints = remember(colors, plan) { plan.paints(colors) }
    Spacer(
        Modifier
            .graphicsLayer { renderEffect = effects.forBlobRadius(plan.fit(size).unit * plan.evenRadius * MELT) }
            .drawWithCache {
                val fit = plan.fit(size)
                val isMelted = effects.forBlobRadius(fit.unit * plan.evenRadius * MELT) != null
                onDrawBehind {
                    @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
                    if (motion.sharpness == 1f) return@onDrawBehind
                    plan.circles.forEachIndexed { i, circle ->
                        val radius = blobRadius(motion, plan, i) * fit.unit
                        if (radius > 0.5f) {
                            val margin = radius.coerceAtMost(size.minDimension / 2f)
                            val home = fit.origin + Offset(circle.x, circle.y) * fit.unit
                            val drift = Offset(
                                margin + (size.width - 2f * margin) * motion.driftX(i),
                                margin + (size.height - 2f * margin) * motion.driftY(i)
                            )
                            val way = home - drift
                            val beside = Offset(-way.y, way.x) * motion.arc(i)
                            val arrival = motion.arrival(i)
                            val paint = paints[i][(arrival * (COLOR_STEPS - 1)).roundToInt()]
                            drawDrop(paint, drift + way * arrival + beside, radius, isMelted)
                        }
                    }
                }
            }
    )
}

private fun blobRadius(motion: LavaLogoMotion, plan: LavaLogoPlan, index: Int): Float {
    val home = plan.circles[index].radius
    val drifting = motion.driftRadius * (0.85f + 0.3f * ((index * 0.37f) % 1f))
    return (drifting + (home - drifting) * motion.arrival(index)) / SOLID_SCALE
}

/** Every blob takes on the color that the finished shape has at its place, in steps. */
private fun LavaLogoPlan.paints(colors: List<Color>): List<List<LavaDropPaint>> {
    val width = minOf(1f, aspect)
    val height = width / aspect
    return circles.mapIndexed { i, circle ->
        val place = (circle.x * width + circle.y * height) / (width * width + height * height) * colors.size
        val from = place.toInt().coerceIn(0, colors.size - 1)
        val target = lerp(colors[from], colors[(from + 1) % colors.size], (place - from).coerceIn(0f, 1f))
        List(COLOR_STEPS) { step -> LavaDropPaint(lerp(colors[i % colors.size], target, step / (COLOR_STEPS - 1f))) }
    }
}

/** The exact shape, which spreads from the middle of every blob until it is complete. */
private fun CacheDrawScope.drawFinishedShape(motion: LavaLogoMotion, painter: Painter, plan: LavaLogoPlan?, colors: List<Color>) =
    if (size.minDimension < 1f) {
        onDrawBehind {}
    } else {
        val fit = fit(painter.aspect(), size)
        val longSide = ceil(fit.unit).toInt()
        val mask = painter.toMask(longSide, this, layoutDirection)
        val litColors = colors.map { it.lit() }
        val base = Brush.linearGradient(litColors + litColors.first(), fit.origin, fit.origin + Offset(mask.width.toFloat(), mask.height.toFloat()))
        val currents = litColors.map { LavaRenderer.blobBrush(it) }
        val layer = Paint()
        val bounds = size.toRect()
        onDrawBehind {
            @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
            val sharpness = motion.sharpness
            if (sharpness == 0f) return@onDrawBehind
            layer.alpha = (sharpness * 3f).coerceAtMost(1f)
            drawIntoCanvas { it.saveLayer(bounds, layer) }
            if (sharpness == 1f || plan == null) {
                drawRect(base)
            } else {
                for (circle in plan.circles) {
                    drawCircle(base, circle.reach * fit.unit * sharpness, fit.origin + Offset(circle.x, circle.y) * fit.unit)
                }
            }
            drawCurrents(currents, motion.time, fit, (sharpness - 0.4f) / 0.6f)
            drawImage(mask, topLeft = fit.origin, blendMode = BlendMode.DstIn)
            // The mask only reaches as far as the picture, while the circles may be larger
            drawOutside(Rect(fit.origin, Size(mask.width.toFloat(), mask.height.toFloat())))
            drawIntoCanvas { it.restore() }
        }
    }

/** Colors that flow through the finished shape. */
private fun DrawScope.drawCurrents(brushes: List<Brush>, time: Float, fit: Fit, strength: Float) {
    if (strength <= 0f) return
    for (i in 0 until CURRENTS) {
        val phase = i * 2.4f
        drawBlob(
            brush = brushes[i % brushes.size],
            x = fit.origin.x + fit.unit * (0.5f + 0.42f * sin(time * (0.5f + 0.07f * i) + phase)),
            y = fit.origin.y + fit.unit * (0.5f + 0.42f * sin(time * (0.42f + 0.09f * i) + phase * 1.7f)),
            radius = fit.unit * 0.3f * strength,
            blendMode = BlendMode.SrcAtop
        )
    }
}

/** As bright as the light of the shader makes the blobs, so that the shape does not stand out while it grows. */
private fun Color.lit() = Color(
    red = (red * 1.1f).coerceAtMost(1f),
    green = (green * 1.1f).coerceAtMost(1f),
    blue = (blue * 1.1f).coerceAtMost(1f),
    alpha = alpha
)

private fun DrawScope.drawOutside(picture: Rect) {
    fun clear(left: Float, top: Float, right: Float, bottom: Float) {
        if (right > left && bottom > top) drawRect(Color.Black, Offset(left, top), Size(right - left, bottom - top), blendMode = BlendMode.Clear)
    }
    clear(0f, 0f, size.width, picture.top)
    clear(0f, picture.bottom, size.width, size.height)
    clear(0f, picture.top, picture.left, picture.bottom)
    clear(picture.right, picture.top, size.width, picture.bottom)
}

/** Where the picture is, and how many pixels its longer side has. */
private class Fit(val origin: Offset, val unit: Float)

private fun LavaLogoPlan.fit(size: Size) = fit(aspect, size)

private fun fit(aspect: Float, size: Size): Fit {
    val width = minOf(size.width, size.height * aspect)
    val height = width / aspect
    return Fit(Offset((size.width - width) / 2f, (size.height - height) / 2f), max(width, height))
}

private fun Painter.aspect(): Float {
    val size = intrinsicSize
    return if (size.isSpecified && size.width > 0f && size.height > 0f) (size.width / size.height).coerceIn(0.05f, 20f) else 1f
}

/** The picture with [longSide] pixels on its longer side. */
private fun Painter.toMask(longSide: Int, density: Density = Density(1f), layoutDirection: LayoutDirection = LayoutDirection.Ltr): ImageBitmap {
    val aspect = aspect()
    val width = (if (aspect >= 1f) longSide.toFloat() else longSide * aspect).roundToInt().coerceAtLeast(1)
    val height = (if (aspect >= 1f) longSide / aspect else longSide.toFloat()).roundToInt().coerceAtLeast(1)
    val mask = ImageBitmap(width, height)
    CanvasDrawScope().draw(density, layoutDirection, Canvas(mask), Size(width.toFloat(), height.toFloat())) { draw(size) }
    return mask
}

private const val MAX_BLOBS = 40
private const val CURRENTS = 6
private const val COLOR_STEPS = 9

/** Radius that the melting is made for, relative to that of the drifting blobs. Lower keeps small ones visible. */
private const val MELT = 0.8f

/** Soft light, so that the colors are about those of the finished shape. */
private val LogoLight = LavaShaderConfig(specularIntensity = 0.25f)
