package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Motion of [LavaPullToRefresh]: how far the content is pulled down, and the drop in the gap above it. While
 * refreshing, the drop splits into the circling droplets of [LavaLoadingMotion]. Lengths are in dp. Main thread only.
 */
internal class LavaPullMotion {
    /** Distance of the content from its place. */
    var offset = 0f
        private set

    private var heldFrom = Float.NaN

    /** Where the content was when the finger took hold of it, or [offset] if it is not held. */
    val placedOffset get() = if (heldFrom.isNaN()) offset else heldFrom

    /** From 0, one drop, to 1, droplets that circle. */
    var split = 0f
        private set

    /** Position in the loop of the droplets. */
    var phase = 0f
        private set

    /** Changes with every movement. Drawing reads it to be repeated. */
    var tick by mutableIntStateOf(0)
        private set

    /** Whether there is a gap that the liquid shows in. */
    var isVisible by mutableStateOf(false)
        private set

    /** Whether nothing but the endless loop of the droplets moves. */
    var hasArrived = false
        private set

    private var velocity = 0f

    /** The drop has left the edge. Letting go now refreshes. */
    val isArmed get() = offset >= THRESHOLD

    /** From 0 at rest to 1 when the drop comes off. */
    private val pull get() = (offset / THRESHOLD).coerceIn(0f, 1f)

    /**
     * Follows the finger by [distance], positive to pull down. Pulling gets harder with the distance.
     *
     * @return the part that was used. The rest is left to the content.
     */
    fun drag(distance: Float, isRefreshing: Boolean): Float {
        val before = offset
        val used: Float
        if (isRefreshing) {
            // The gap can only be pushed away and brought back, like a part of the content
            offset = (offset + distance).coerceIn(0f, maxOf(offset, REST))
            used = offset - before
        } else {
            val finger = fingerDistance(offset)
            val next = (finger + distance).coerceAtLeast(0f)
            offset = LIMIT * (1f - exp(-next * GRIP / LIMIT))
            used = next - finger
        }
        velocity = 0f
        if (offset != before) publish()
        return used
    }

    private fun fingerDistance(offset: Float) = -LIMIT / GRIP * ln(1f - (offset / LIMIT).coerceAtMost(0.99f))

    fun hold() {
        heldFrom = offset
    }

    fun release() {
        heldFrom = Float.NaN
        tick++
    }

    private fun publish() {
        isVisible = offset > 0f
        tick++
    }

    /**
     * Moves the content towards [target], or only the droplets if it is null.
     *
     * @return true once everything rests. Droplets that can be seen while refreshing never do.
     */
    fun step(seconds: Float, target: Float?, isRefreshing: Boolean, isCalm: Boolean): Boolean {
        val time = seconds.coerceIn(0f, MAX_STEP_SECONDS)
        val goal = target ?: offset
        val damping = (if (isCalm) 2f else 1.5f) * sqrt(STIFFNESS)
        var left = if (target == null) 0f else time
        while (left > 0f) {
            val dt = left.coerceAtMost(SUBSTEP_SECONDS)
            velocity += ((goal - offset) * STIFFNESS - velocity * damping) * dt
            offset = (offset + velocity * dt).coerceAtLeast(0f)
            left -= dt
        }
        val splitGoal = if (isRefreshing) 1f else 0f
        split += (splitGoal - split) * (1f - exp(-time * SPLIT_RATE))
        phase = (phase + time / (if (isCalm) CALM_LOOP_SECONDS else LOOP_SECONDS)) % 1f

        hasArrived = abs(offset - goal) < 0.1f && abs(velocity) < 2f && abs(split - splitGoal) < 0.01f
        val rests = hasArrived && (!isRefreshing || goal == 0f)
        if (rests) snapTo(goal, isRefreshing) else publish()
        return rests
    }

    fun snapTo(target: Float, isRefreshing: Boolean) {
        offset = target
        velocity = 0f
        split = if (isRefreshing) 1f else 0f
        publish()
    }

    /** Height of the drop below the edge that it hangs from. */
    val dropY get() = lerp(-HIDDEN * (1f - pull) + offset * 0.5f * pull, offset * 0.5f, split)
    val dropRadius get() = lerp(8f + 8f * pull, LavaLoadingMotion.CENTER_RADIUS * INDICATOR_SIZE, split)

    /** The liquid at the edge: swells when pulled, and draws back when the drop comes off. */
    val poolRadius get() = 22f * (1f - split) * smoothstep(0f, 0.4f, pull) * (1f - 0.45f * smoothstep(0.6f, 1f, pull))

    /** The neck between the edge and the drop. It thins out until it breaks. */
    val neckRadius get() = 11f * (1f - split) * smoothstep(0.1f, 0.5f, pull) * (1f - smoothstep(0.55f, 1f, pull))

    val dropletRadius get() = LavaLoadingMotion.DROPLET_RADIUS * INDICATOR_SIZE * split

    /** Place of a droplet relative to the drop. */
    fun dropletX(index: Int, isCalm: Boolean) = (LavaLoadingMotion.dropletX(index, phase, isCalm) - 0.5f) * INDICATOR_SIZE * split
    fun dropletY(index: Int, isCalm: Boolean) = (LavaLoadingMotion.dropletY(index, phase, isCalm) - 0.5f) * INDICATOR_SIZE * split

    companion object {
        const val THRESHOLD = 72f

        /** Height of the gap while refreshing. */
        const val REST = 64f

        /** The content never gets further than this. */
        const val LIMIT = 160f

        const val INDICATOR_SIZE = 52f

        /** Size of the area that the liquid needs at the top edge. */
        const val WIDTH = 144f
        const val HEIGHT = 112f
        const val POOL_Y = -4f
        const val POOL_SPREAD = 19f

        /** Radius that the melting is tuned for. */
        const val MELT_RADIUS = 13f

        /** Share of the finger's way that the content follows at first. */
        private const val GRIP = 0.6f
        private const val HIDDEN = 10f

        private const val STIFFNESS = 220f
        private const val SPLIT_RATE = 9f
        private const val LOOP_SECONDS = 2.4f
        private const val CALM_LOOP_SECONDS = 6f
        private const val SUBSTEP_SECONDS = 1f / 120f
        private const val MAX_STEP_SECONDS = 1f / 15f

        private fun lerp(from: Float, to: Float, fraction: Float) = from + (to - from) * fraction

        private fun smoothstep(from: Float, to: Float, value: Float): Float {
            val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
