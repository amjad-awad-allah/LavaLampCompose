package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Bends an image like jelly. A grid of nodes covers it, each of which hangs on a spring at its place and pulls its
 * neighbors along, so the picture stays in one piece whatever moves it. Lengths are in the units of [LavaChamber].
 */
internal class LavaImageWarp {
    /** Cells of the grid. Nodes are at their corners, so there is one more in each direction. */
    var columns = 0
        private set
    var rows = 0
        private set

    /** Place of the image at rest. */
    var bounds = Rect.Zero
        private set

    /** No node is away from its place, so the image can be drawn as it is. */
    var isAtRest = true
        private set

    // Displacement and velocity of each node, row by row
    private var x = FloatArray(0)
    private var y = FloatArray(0)
    private var vx = FloatArray(0)
    private var vy = FloatArray(0)
    private var pullX = FloatArray(0)
    private var pullY = FloatArray(0)

    /** Part of the image under the finger, as its place at rest, or null if the finger does not hold any. */
    private var grabbed: Offset? = null
    private var wasTouching = false

    private val nodeCount get() = (columns + 1) * (rows + 1)

    /** Shorter side of the image, which all distances are measured by. */
    private val unit get() = bounds.minDimension

    /** Fits the grid to an image at [newBounds]. A different place or size ends all movement. */
    fun resize(newBounds: Rect) {
        if (newBounds == bounds || newBounds.isEmpty) return
        bounds = newBounds
        val cell = maxOf(bounds.width, bounds.height) / MAX_CELLS
        columns = (bounds.width / cell).roundToInt().coerceAtLeast(2)
        rows = (bounds.height / cell).roundToInt().coerceAtLeast(2)
        x = FloatArray(nodeCount)
        y = FloatArray(nodeCount)
        vx = FloatArray(nodeCount)
        vy = FloatArray(nodeCount)
        pullX = FloatArray(nodeCount)
        pullY = FloatArray(nodeCount)
        grabbed = null
        isAtRest = true
    }

    private fun restX(node: Int) = bounds.left + bounds.width * (node % (columns + 1)) / columns
    private fun restY(node: Int) = bounds.top + bounds.height * (node / (columns + 1)) / rows

    /** Writes the current place of all nodes as x and y in turn, the way a mesh is drawn from. */
    fun copyPlacesTo(places: FloatArray) {
        for (node in 0 until nodeCount) {
            places[2 * node] = restX(node) + x[node]
            places[2 * node + 1] = restY(node) + y[node]
        }
    }

    val placesSize get() = 2 * nodeCount

    /** Throws several parts of the image in random directions. */
    fun shake(influence: Float) {
        if (nodeCount <= 1 || influence <= 0f) return
        repeat(SHAKE_KICKS) {
            val centerX = bounds.left + Random.nextFloat() * bounds.width
            val centerY = bounds.top + Random.nextFloat() * bounds.height
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = unit * SHAKE_SPEED * influence * (0.6f + 0.4f * Random.nextFloat())
            for (node in 0 until nodeCount) {
                val share = falloff(hypot(restX(node) - centerX, restY(node) - centerY))
                vx[node] += sin(angle) * speed * share
                vy[node] += sin(angle + PI.toFloat() / 2f) * speed * share
            }
        }
        isAtRest = false
    }

    /**
     * Advances the image by [seconds].
     *
     * @param touch Place of the finger, or null if there is none.
     * @param strength restoration strength. Without any, the image stays the way it was bent.
     * @param tilt Force of a tilted device.
     */
    fun step(seconds: Float, touch: Offset?, touchInfluence: Float, strength: Float, tilt: Offset, isCalm: Boolean) {
        if (nodeCount <= 1 || seconds <= 0f) return
        updateGrab(touch, touchInfluence)
        if (isAtRest && grabbed == null && hypot(tilt.x, tilt.y) < MIN_TILT) return

        isAtRest = false
        val stiffness = SPRING * strength / DEFAULT_STRENGTH
        // At least critical when calm, so that nothing swings
        val damping = if (strength == 0f) PUTTY_DAMPING else if (isCalm) maxOf(DAMPING, 2f * sqrt(stiffness)) else DAMPING
        val steps = (seconds / SUBSTEP_SECONDS).roundToInt().coerceIn(1, MAX_SUBSTEPS)
        val dt = (seconds / steps).coerceAtMost(SUBSTEP_SECONDS * 1.5f)
        repeat(steps) { move(dt, touch, touchInfluence, stiffness, damping, tilt) }

        if (grabbed == null) {
            val limit = unit * REST_DISTANCE
            val isStill = (0 until nodeCount).all { abs(vx[it]) + abs(vy[it]) < limit }
            if (isStill && (0 until nodeCount).all { abs(x[it]) + abs(y[it]) < limit }) {
                x.fill(0f); y.fill(0f); vx.fill(0f); vy.fill(0f)
                isAtRest = true
            }
        }
    }

    /** Takes hold of the part of the image where a new touch begins. */
    private fun updateGrab(touch: Offset?, touchInfluence: Float) {
        if (touch == null) {
            grabbed = null
        } else if (!wasTouching && touchInfluence > 0f) {
            var nearest = 0
            var least = Float.MAX_VALUE
            for (node in 0 until nodeCount) {
                val distance = hypot(restX(node) + x[node] - touch.x, restY(node) + y[node] - touch.y)
                if (distance < least) {
                    least = distance
                    nearest = node
                }
            }
            // Within the image, wherever it is now
            if (least < unit / 8f) grabbed = Offset(touch.x - x[nearest], touch.y - y[nearest])
        }
        wasTouching = touch != null
    }

    private fun move(dt: Float, touch: Offset?, touchInfluence: Float, stiffness: Float, damping: Float, tilt: Offset) {
        val held = grabbed
        var dragX = 0f
        var dragY = 0f
        if (held != null && touch != null) {
            dragX = (touch.x - held.x) * touchInfluence
            dragY = (touch.y - held.y) * touchInfluence
            // Beyond this distance, the picture would fold over itself
            val distance = hypot(dragX, dragY)
            if (distance > 0f) {
                val limit = unit * MAX_DRAG
                val factor = limit * tanh(distance / limit) / distance
                dragX *= factor
                dragY *= factor
            }
        }

        val coupling = if (stiffness > 0f) COUPLING else 0f
        val perRow = columns + 1
        for (node in 0 until nodeCount) {
            val column = node % perRow
            val row = node / perRow
            val left = if (column > 0) node - 1 else node
            val right = if (column < columns) node + 1 else node
            val above = if (row > 0) node - perRow else node
            val below = if (row < rows) node + perRow else node
            var forceX = coupling * (x[left] + x[right] + x[above] + x[below] - 4f * x[node]) - stiffness * x[node]
            var forceY = coupling * (y[left] + y[right] + y[above] + y[below] - 4f * y[node]) - stiffness * y[node]

            // The middle sags the most, as if the image was held at its edges
            val sag = 0.25f + 0.75f * sin(PI.toFloat() * column / columns) * sin(PI.toFloat() * row / rows)
            forceX += tilt.x * sag
            forceY += tilt.y * sag

            var drag = damping
            if (held != null) {
                val share = falloff(hypot(restX(node) - held.x, restY(node) - held.y))
                forceX += FINGER_SPRING * share * (dragX * share - x[node])
                forceY += FINGER_SPRING * share * (dragY * share - y[node])
                drag += FINGER_DAMPING * share
            }
            pullX[node] = forceX - drag * vx[node]
            pullY[node] = forceY - drag * vy[node]
        }
        for (node in 0 until nodeCount) {
            vx[node] += pullX[node] * dt
            vy[node] += pullY[node] * dt
            x[node] += vx[node] * dt
            y[node] += vy[node] * dt
        }
    }

    /** Share of a push that arrives at the given distance from it. */
    private fun falloff(distance: Float): Float {
        val spread = distance / (unit * REACH)
        return exp(-0.5f * spread * spread)
    }

    companion object {
        /** Cells along the longer side. Enough for smooth curves. */
        const val MAX_CELLS = 28

        private const val DEFAULT_STRENGTH = 0.05f
        private const val SPRING = 45f
        private const val COUPLING = 700f
        private const val DAMPING = 4.5f
        private const val PUTTY_DAMPING = 14f

        private const val FINGER_SPRING = 700f
        private const val FINGER_DAMPING = 38f

        /** Relative to the shorter side of the image, like the ones below. */
        private const val REACH = 0.24f
        private const val MAX_DRAG = 0.34f
        private const val REST_DISTANCE = 0.0008f
        private const val SHAKE_SPEED = 1.1f
        private const val SHAKE_KICKS = 5

        private const val MIN_TILT = 1f
        private const val SUBSTEP_SECONDS = 1f / 120f
        private const val MAX_SUBSTEPS = 8
    }
}
