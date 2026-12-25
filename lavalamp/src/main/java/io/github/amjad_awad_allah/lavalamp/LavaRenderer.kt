package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

/** Draws the state of a [LavaSimulation]. Reads its clock, so the draw phase repeats on every simulation step. */
internal object LavaRenderer {

    /** @param images textures for [LavaMode.Png], or null to draw gradients, which are combined with [blendMode]. */
    fun DrawScope.drawBlobs(
        simulation: LavaSimulation,
        config: LavaSimulationConfig,
        chamber: LavaChamber,
        images: List<ImageBitmap>?,
        pulseSpeed: Float,
        blendMode: BlendMode
    ) {
        val time = simulation.time
        @Suppress("UNUSED_VARIABLE") val redrawTick = simulation.revision
        config.fluidImage?.let { image ->
            drawWarpedImage(image, simulation.imageWarp)
            return
        }

        simulation.blobs.forEachIndexed { index, blob ->
            if (blob.x == -1f) return@forEachIndexed // Not placed yet

            // 0 disables the reaction; above 1 only the dance speed keeps increasing
            val band = if (config.audioBands.isNotEmpty()) {
                config.audioBands[index % config.audioBands.size].coerceIn(0f, 1f) * config.audioInfluence.coerceAtMost(1f)
            } else {
                0f
            }
            val radius = visibleRadius(blob, simulation, config, time, pulseSpeed, band)
            if (!images.isNullOrEmpty()) {
                drawImage(
                    image = images[blob.imageIndex % images.size],
                    dstOffset = IntOffset((blob.x - radius).toInt(), (blob.y - radius).toInt()),
                    dstSize = IntSize((radius * 2).toInt(), (radius * 2).toInt())
                )
            } else {
                drawGradientBlob(blob, radius, visibleColor(blob, chamber, band), blendMode)
            }
        }
    }

    /** Glowing dust. Belongs outside the metaball layer, whose blur and threshold would erase shapes this small. */
    fun DrawScope.drawParticles(simulation: LavaSimulation, colors: List<Color>) {
        // Particles are not snapshot state: reading the clock redraws them on every simulation step
        @Suppress("UNUSED_VARIABLE") val redrawTick = simulation.time + simulation.revision

        val particles = simulation.particles
        for (i in 0 until particles.size) {
            val p = particles[i]
            val colorIndex = (p.speedPhase * 5f).toInt().coerceAtLeast(0)
            val baseColor = colors[colorIndex % colors.size]
            drawCircle(
                color = Color(
                    red = baseColor.red * 0.4f + 0.6f,
                    green = baseColor.green * 0.4f + 0.6f,
                    blue = baseColor.blue * 0.4f + 0.6f,
                    alpha = p.alpha
                ),
                radius = p.radius,
                center = Offset(p.x, p.y)
            )
        }
    }

    /** Radius with breathing, pulse, sound, stretching, and the recoil after a pinch-off applied. */
    private fun visibleRadius(
        blob: LavaBlob,
        simulation: LavaSimulation,
        config: LavaSimulationConfig,
        time: Float,
        pulseSpeed: Float,
        band: Float
    ): Float {
        val pulse = if (pulseSpeed > 0f && !config.reducedMotion) 1f + 0.15f * sin(time * pulseSpeed) else 1f
        val breathing = if (config.reducedMotion) 0f else 0.12f
        var radius = blob.baseRadius * simulation.blobScale * pulse * (1f + band * 1.5f) *
            (1f + breathing * sin(time * blob.scaleSpeed + blob.scalePhase))

        if (blob.connectedBlobId != -1) {
            val blobs = simulation.blobs
            for (i in 0 until blobs.size) {
                val sibling = blobs[i]
                if (sibling.id == blob.connectedBlobId) {
                    val limit = blob.baseRadius * 2.3f
                    val stretch = (hypot(sibling.x - blob.x, sibling.y - blob.y) / limit).coerceIn(0f, 1f)
                    radius *= (1.0f - stretch * 0.28f)
                    break
                }
            }
        }

        if (blob.snapRecoilTime != -1f) {
            val t = blob.snapRecoilTime
            radius *= 1f - 0.24f * cos(t * 16f) * exp(-t * 4.5f)
        }
        return radius
    }

    /** Warmer at the bottom, cooler at the top, brighter when fast, and blended towards white by sound. */
    private fun visibleColor(blob: LavaBlob, chamber: LavaChamber, band: Float): Color {
        val verticalRatio = ((blob.y - chamber.glassTop) / chamber.lampHeight).coerceIn(0f, 1f)
        val speedFactor = hypot(blob.vx, blob.vy) / 380f // 380 is maxSpeed
        val red = blob.color.red * (0.8f + 0.2f * verticalRatio + 0.1f * speedFactor).coerceIn(0f, 1f)
        val green = blob.color.green * (0.9f + 0.1f * speedFactor).coerceIn(0f, 1f)
        val blue = blob.color.blue * (1.0f - 0.2f * verticalRatio + 0.1f * speedFactor).coerceIn(0f, 1f)
        val thermal = Color(red, green, blue, blob.color.alpha)
        if (band <= 0.05f) return thermal

        val white = band * 0.85f
        return Color(
            red = thermal.red * (1f - white) + white,
            green = thermal.green * (1f - white) + white,
            blue = thermal.blue * (1f - white) + white,
            alpha = thermal.alpha
        )
    }

    private fun DrawScope.drawWarpedImage(image: ImageBitmap, warp: LavaImageWarp) {
        if (warp.bounds.isEmpty) return // Not measured yet
        val canvas = drawContext.canvas.nativeCanvas
        if (warp.isAtRest) {
            val place = with(warp.bounds) { android.graphics.RectF(left, top, right, bottom) }
            canvas.drawBitmap(image.asAndroidBitmap(), null, place, imagePaint)
        } else {
            if (meshPlaces.size != warp.placesSize) meshPlaces = FloatArray(warp.placesSize)
            warp.copyPlacesTo(meshPlaces)
            canvas.drawBitmapMesh(image.asAndroidBitmap(), warp.columns, warp.rows, meshPlaces, 0, null, 0, imagePaint)
        }
    }

    // Drawing is on the main thread only, and copies both
    private val imagePaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
    private var meshPlaces = FloatArray(0)

    private fun DrawScope.drawGradientBlob(blob: LavaBlob, radius: Float, color: Color, blendMode: BlendMode) {
        // The brush is only rebuilt once the color has visibly changed
        val cached = blob.cachedBrushColor
        val needsNewBrush = cached == null ||
            abs(color.red - cached.red) > 0.015f ||
            abs(color.green - cached.green) > 0.015f ||
            abs(color.blue - cached.blue) > 0.015f ||
            abs(color.alpha - cached.alpha) > 0.015f
        if (needsNewBrush) {
            blob.cachedBrushColor = color
            blob.cachedBrush = blobBrush(color)
        }
        drawBlob(blob.cachedBrush ?: return, blob.x, blob.y, radius, blendMode)
    }

    /** Fill of a single blob with radius 1 around the origin. Its soft edge is what lets blobs melt together. */
    fun blobBrush(color: Color): Brush = Brush.radialGradient(
        0.0f to color,
        0.6f to color.copy(alpha = 0.7f),
        1.0f to Color.Transparent,
        center = Offset.Zero,
        radius = 1f
    )

    /** Draws a [blobBrush] at the given place and size. */
    fun DrawScope.drawBlob(brush: Brush, x: Float, y: Float, radius: Float, blendMode: BlendMode = BlendMode.SrcOver) {
        withTransform({
            translate(x, y)
            scale(radius, radius, pivot = Offset.Zero)
        }) {
            drawCircle(brush = brush, radius = 1f, center = Offset.Zero, blendMode = blendMode)
        }
    }
}
