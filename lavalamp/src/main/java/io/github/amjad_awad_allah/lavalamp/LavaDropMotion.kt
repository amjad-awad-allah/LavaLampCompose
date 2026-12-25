package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlob
import kotlinx.coroutines.currentCoroutineContext
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * A drop that moves along a line, for [LavaSwitch], [LavaSlider], and [LavaNavigationBar]. Its [head] hurries to the
 * target, and its [tail] is pulled after it. Positions are in any unit of which a thousandth cannot be seen.
 */
internal class LavaDropMotion(initial: Float) {
    var head = initial
        private set
    var tail = initial
        private set

    /** Changes with every movement. Drawing reads it to be repeated. */
    var tick by mutableIntStateOf(0)
        private set

    /** True while nothing moves and no frames are needed. */
    var isSettled by mutableStateOf(true)
        private set

    private var target = initial
    private var headVelocity = 0f
    private var tailVelocity = 0f

    /** @param isHeld whether a finger moves the drop. The head stays exactly under it then. */
    fun moveTo(position: Float, isHeld: Boolean = false) {
        target = position
        if (isHeld && head != position) {
            head = position
            headVelocity = 0f
            tick++
        }
        if (head != target || tail != target) isSettled = false
    }

    /** Ends all motion at once, for a system without animations. */
    fun snapToTarget() {
        head = target
        tail = target
        headVelocity = 0f
        tailVelocity = 0f
        isSettled = true
        tick++
    }

    fun step(seconds: Float, isCalm: Boolean) {
        if (isSettled) return
        var left = seconds.coerceIn(0f, MAX_STEP_SECONDS)
        while (left > 0f) {
            val dt = left.coerceAtMost(SUBSTEP_SECONDS)
            headVelocity += pull(target - head, headVelocity, HEAD_STIFFNESS, if (isCalm) 1f else HEAD_DAMPING) * dt
            head += headVelocity * dt
            if (isCalm) {
                tail = head
                tailVelocity = headVelocity
            } else {
                tailVelocity += pull(head - tail, tailVelocity, TAIL_STIFFNESS, TAIL_DAMPING) * dt
                tail += tailVelocity * dt
            }
            left -= dt
        }
        tick++
        val isStill = abs(headVelocity) + abs(tailVelocity) < 0.02f
        if (isStill && abs(target - head) + abs(target - tail) < 0.002f) snapToTarget()
    }

    private fun pull(distance: Float, velocity: Float, stiffness: Float, damping: Float) =
        distance * stiffness - velocity * 2f * damping * sqrt(stiffness)

    private companion object {
        const val HEAD_STIFFNESS = 420f
        const val HEAD_DAMPING = 0.72f
        const val TAIL_STIFFNESS = 260f
        const val TAIL_DAMPING = 0.85f
        const val SUBSTEP_SECONDS = 1f / 240f
        const val MAX_STEP_SECONDS = 0.066f
    }
}

/** A drop that is at [target] when it enters the composition and flows to every new one. */
@Composable
internal fun rememberLavaDrop(target: Float, isCalm: Boolean, isHeld: Boolean = false): LavaDropMotion {
    val drop = remember { LavaDropMotion(target) }
    val calm = remember { booleanArrayOf(isCalm) }
    SideEffect {
        calm[0] = isCalm
        drop.moveTo(target, isHeld)
    }
    // One loop for as long as anything moves. New targets are picked up by it.
    LaunchedEffect(drop, drop.isSettled) {
        val timeScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        if (timeScale == 0f) drop.snapToTarget()
        var last = if (drop.isSettled) 0L else withFrameNanos { it }
        while (!drop.isSettled) {
            withFrameNanos { now ->
                drop.step((now - last) / 1_000_000_000f / timeScale, calm[0])
                last = now
            }
        }
    }
    return drop
}

/**
 * Draws a drop that is stretched from [tail] to [head], and tied off in between when it is stretched too far.
 *
 * @param isMelted whether the layer has the effect that melts circles together. Without it, soft circles would be too
 * vague for a control, so the drop gets a clear edge.
 */
internal fun DrawScope.drawStretchedDrop(
    head: Offset,
    tail: Offset,
    radius: Float,
    headPaint: LavaDropPaint,
    tailPaint: LavaDropPaint,
    isMelted: Boolean
) {
    val distance = (head - tail).getDistance()
    if (distance > radius * 0.05f) {
        val neck = 1f - distance / (radius * 4.5f)
        if (neck > 0f) {
            for (part in 1..2) {
                val at = tail + (head - tail) * (part / 3f)
                drawDrop(tailPaint, at, radius * (0.45f + 0.35f * neck) * neck.coerceAtMost(0.8f) / 0.8f, isMelted)
            }
        }
        drawDrop(tailPaint, tail, radius * TAIL_RADIUS, isMelted)
    }
    drawDrop(headPaint, head, radius, isMelted)
}

internal fun DrawScope.drawDrop(paint: LavaDropPaint, at: Offset, radius: Float, isMelted: Boolean) {
    if (isMelted) {
        drawBlob(paint.soft, at.x, at.y, radius)
    } else {
        drawCircle(paint.color, radius * SOLID_SCALE, at)
    }
}

/** Color of a drop, with a clear edge or with the soft one that melts. */
internal class LavaDropPaint(val color: Color) {
    val soft: Brush = LavaRenderer.blobBrush(color)
}

private const val TAIL_RADIUS = 0.74f

/** Radius of the visible drop relative to that of the soft circle it is made from. */
internal const val SOLID_SCALE = 0.86f
