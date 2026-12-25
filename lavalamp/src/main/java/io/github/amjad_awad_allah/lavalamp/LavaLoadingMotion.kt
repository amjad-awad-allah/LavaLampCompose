package io.github.amjad_awad_allah.lavalamp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Choreography of [LavaLoadingIndicator]. A plain function of the position in the loop, without a simulation, so
 * that it repeats seamlessly and costs next to nothing. All lengths are fractions of the indicator size.
 */
internal object LavaLoadingMotion {
    /** Center drop plus the droplets that leave it and come back. */
    const val BLOB_COUNT = 4

    const val CENTER_RADIUS = 0.17f
    const val DROPLET_RADIUS = 0.13f
    private const val NEAR = 0.10f
    private const val FAR = 0.35f

    /** Bubbles that leave the surface of the determinate indicator. */
    const val BUBBLE_COUNT = 2
    const val BUBBLE_RADIUS = 0.10f

    /** Distance the liquid stays outside of the shape when empty or full, so that the soft edge is not seen. */
    private const val EDGE = 0.03f
    private const val WAVE_HEIGHT = 0.03f

    private const val TURN = 2f * PI.toFloat()

    /** Distance of droplet [index] from the center at [phase] (0..1) of the loop. [calm] keeps them close. */
    private fun distance(index: Int, phase: Float, calm: Boolean): Float {
        val swing = 0.5f - 0.5f * cos(TURN * (2f * phase + index / 3f))
        val far = if (calm) 0.22f else FAR
        return NEAR + (far - NEAR) * swing
    }

    private fun angle(index: Int, phase: Float): Float = TURN * (phase + index / 3f) - TURN / 4f

    fun dropletX(index: Int, phase: Float, calm: Boolean) = 0.5f + cos(angle(index, phase)) * distance(index, phase, calm)
    fun dropletY(index: Int, phase: Float, calm: Boolean) = 0.5f + sin(angle(index, phase)) * distance(index, phase, calm)

    /** Mean height of the surface, from below the shape at 0 to above it at 1, and exactly the middle at 0.5. */
    fun surface(progress: Float): Float = (1f - progress) + EDGE * (1f - 2f * progress)

    /** Offset of the surface from its mean at [x]: a wave that flattens towards empty and full. */
    fun wave(x: Float, progress: Float, phase: Float, calm: Boolean): Float {
        val height = WAVE_HEIGHT * sin(PI.toFloat() * progress) * (if (calm) 0.4f else 1f)
        return height * sin(TURN * (x + phase))
    }

    fun bubbleX(index: Int): Float = if (index == 0) 0.36f else 0.66f

    /**
     * Distance of a bubble below the mean surface. Bubbles jump out and sink back, but stay in the liquid when [calm]
     * or while the container is nearly empty or full.
     */
    fun bubbleDepth(index: Int, progress: Float, phase: Float, calm: Boolean): Float {
        val jump = sin(TURN * (phase + index * 0.5f)).coerceAtLeast(0f)
        val room = 4f * progress * (1f - progress)
        return BUBBLE_RADIUS - if (calm) 0f else 0.24f * jump * room
    }
}
