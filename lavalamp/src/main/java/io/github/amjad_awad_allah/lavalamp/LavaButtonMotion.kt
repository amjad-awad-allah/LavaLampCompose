package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Motion of the liquid in a [LavaButton]: every blob hangs on a spring between its home and the pressed point.
 * All lengths are fractions of the button height, so x runs from 0 to [aspect]. Main thread only.
 */
internal class LavaButtonMotion(var isCalm: Boolean = false) {
    var aspect = 0f
        private set
    var count = 0
        private set

    /** Changes with every movement. Drawing reads it to be repeated. */
    var tick by mutableIntStateOf(0)
        private set

    /** True once nothing moves anymore and no further frames are needed. */
    var isSettled = true
        private set

    private val x = FloatArray(MAX_BLOBS)
    private val y = FloatArray(MAX_BLOBS)
    private val vx = FloatArray(MAX_BLOBS)
    private val vy = FloatArray(MAX_BLOBS)
    private val targetX = FloatArray(MAX_BLOBS)
    private val targetY = FloatArray(MAX_BLOBS)

    fun x(index: Int) = x[index]
    fun y(index: Int) = y[index]
    fun radius(index: Int) = if (index % 2 == 0) MAX_RADIUS else 0.36f

    private fun homeX(index: Int) = (index + 0.5f) / count * aspect
    private fun homeY(index: Int) = if (index % 2 == 0) 0.92f else 0.1f

    fun resize(newAspect: Float) {
        if (newAspect == aspect || newAspect <= 0f || !newAspect.isFinite()) return
        aspect = newAspect
        count = (aspect * 1.6f).roundToInt().coerceIn(MIN_BLOBS, MAX_BLOBS)
        release()
        snapToTargets()
    }

    /** Pulls the blobs towards a point. They get a push as well, so that a short tap is visible. */
    fun press(pressX: Float, pressY: Float) {
        for (i in 0 until count) {
            val dx = pressX - homeX(i)
            val dy = pressY - homeY(i)
            val pull = (if (isCalm) 0.25f else 0.7f) * exp(-(dx * dx + dy * dy) / (2f * REACH * REACH))
            targetX[i] = homeX(i) + dx * pull
            targetY[i] = homeY(i) + dy * pull
            if (!isCalm) {
                vx[i] += dx * pull * PUSH
                vy[i] += dy * pull * PUSH
            }
        }
        isSettled = false
    }

    fun release() {
        for (i in 0 until count) {
            targetX[i] = homeX(i)
            targetY[i] = homeY(i)
        }
        isSettled = false
    }

    /** Ends all motion at once, for a system without animations. */
    fun snapToTargets() {
        for (i in 0 until count) {
            x[i] = targetX[i]
            y[i] = targetY[i]
            vx[i] = 0f
            vy[i] = 0f
        }
        isSettled = true
        tick++
    }

    fun step(seconds: Float) {
        if (isSettled) return
        var left = seconds.coerceIn(0f, 0.066f)
        while (left > 0f) {
            val dt = left.coerceAtMost(MAX_STEP)
            integrate(dt)
            left -= dt
        }
        tick++
        for (i in 0 until count) {
            val isMoving = abs(vx[i]) + abs(vy[i]) > 0.02f || abs(targetX[i] - x[i]) + abs(targetY[i] - y[i]) > 0.004f
            if (isMoving) return
        }
        snapToTargets()
    }

    private fun integrate(dt: Float) {
        val damping = 2f * (if (isCalm) 1f else 0.42f) * sqrt(STIFFNESS)
        for (i in 0 until count) {
            vx[i] += ((targetX[i] - x[i]) * STIFFNESS - vx[i] * damping) * dt
            vy[i] += ((targetY[i] - y[i]) * STIFFNESS - vy[i] * damping) * dt
            x[i] += vx[i] * dt
            y[i] += vy[i] * dt
        }
    }

    companion object {
        const val MIN_BLOBS = 4
        const val MAX_BLOBS = 6
        const val MAX_RADIUS = 0.44f
        private const val REACH = 1.1f
        private const val PUSH = 7f
        private const val STIFFNESS = 110f
        private const val MAX_STEP = 1f / 120f
    }
}
