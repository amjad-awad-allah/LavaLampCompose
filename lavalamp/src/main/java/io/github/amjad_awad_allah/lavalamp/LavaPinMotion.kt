package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** The drops of a [LavaPinField]. Lengths are in widths of a cell, heights are positive below its middle. */
internal class LavaPinMotion(val length: Int, initialCount: Int) {
    class Drop {
        /** Height of the drop, 0 at rest. */
        var y = 0f
        var velocity = 0f

        /** From 0 for none to 1. */
        var size = 0f
        var isFilled = false
        var isFalling = false

        /** Seconds since the drop hit the bottom of its cell. The droplets of the splash follow from it. */
        var splashTime = Float.MAX_VALUE
    }

    val drops = List(length) { Drop() }

    /** How far the drops of a complete code have melted together, from 0 to 1. */
    var union = 0f
        private set

    /** From 0 to 1 for an error. */
    var alarm = 0f
        private set

    /** Shift of everything to the side, while an error shakes it. */
    var shake = 0f
        private set

    /** Changes with every movement. Drawing reads it to be repeated. */
    var tick by mutableIntStateOf(0)
        private set

    /** True while nothing moves and no frames are needed. */
    var isSettled by mutableStateOf(true)
        private set

    private var isError = false
    private var shakeTime = Float.MAX_VALUE

    init {
        update(initialCount, false)
        snapToTarget()
    }

    fun update(count: Int, isError: Boolean) {
        drops.forEachIndexed { index, drop ->
            val isFilled = index < count
            if (isFilled == drop.isFilled) return@forEachIndexed
            drop.isFilled = isFilled
            drop.isFalling = isFilled
            drop.splashTime = Float.MAX_VALUE
            if (isFilled) {
                drop.y = START_HEIGHT
                drop.velocity = 0f
                drop.size = 0.15f
            }
            isSettled = false
        }
        if (isError != this.isError) {
            this.isError = isError
            if (isError) shakeTime = 0f
            isSettled = false
        }
    }

    /** Ends all motion at once, for a system without animations. */
    fun snapToTarget() {
        for (drop in drops) {
            drop.y = 0f
            drop.velocity = 0f
            drop.size = if (drop.isFilled) 1f else 0f
            drop.isFalling = false
            drop.splashTime = Float.MAX_VALUE
        }
        union = unionTarget()
        alarm = if (isError) 1f else 0f
        shakeTime = Float.MAX_VALUE
        shake = 0f
        isSettled = true
        tick++
    }

    /** @param isCalm lets the drops grow in place, without falling, splashing, or shaking. */
    fun step(seconds: Float, isCalm: Boolean) {
        if (isSettled) return
        var left = seconds.coerceIn(0f, MAX_STEP_SECONDS)
        while (left > 0f) {
            val dt = left.coerceAtMost(SUBSTEP_SECONDS)
            left -= dt
            for (drop in drops) step(drop, dt, isCalm)
            if (drops.none { it.isFalling }) union = approach(union, unionTarget(), dt / 0.3f)
            alarm = approach(alarm, if (isError) 1f else 0f, dt / 0.2f)
            if (shakeTime < SHAKE_SECONDS) shakeTime += dt
        }
        shake = if (isCalm || shakeTime >= SHAKE_SECONDS) 0f else 0.22f * sin(shakeTime * 38f) * exp(-shakeTime * 6f)
        tick++
        if (isAtRest()) snapToTarget()
    }

    private fun step(drop: Drop, dt: Float, isCalm: Boolean) {
        if (isCalm) {
            drop.y = 0f
            drop.velocity = 0f
            drop.isFalling = false
        }
        drop.size = approach(drop.size, if (drop.isFilled) 1f else 0f, dt / 0.2f)
        if (drop.splashTime < SPLASH_SECONDS) drop.splashTime += dt
        when {
            drop.isFalling -> {
                drop.velocity += GRAVITY * dt
                drop.y += drop.velocity * dt
                if (drop.y >= 0f) {
                    drop.isFalling = false
                    drop.splashTime = 0f
                    drop.velocity *= 0.35f
                }
            }
            drop.isFilled -> {
                drop.velocity += (-drop.y * STIFFNESS - drop.velocity * 2f * 0.4f * sqrt(STIFFNESS)) * dt
                drop.y += drop.velocity * dt
            }
        }
    }

    private fun isAtRest() = union == unionTarget() && alarm == (if (isError) 1f else 0f) && shakeTime >= SHAKE_SECONDS &&
        drops.all {
            !it.isFalling && it.size == (if (it.isFilled) 1f else 0f) && it.splashTime >= SPLASH_SECONDS &&
                (!it.isFilled || abs(it.y) < 0.004f && abs(it.velocity) < 0.05f)
        }

    /** A code that is wrong falls apart again. */
    private fun unionTarget() = if (!isError && drops.all { it.isFilled }) 1f else 0f

    private fun approach(value: Float, target: Float, step: Float) =
        if (value < target) (value + step).coerceAtMost(target) else (value - step).coerceAtLeast(target)

    companion object {
        /** Where a drop starts to fall. */
        const val START_HEIGHT = -1f
        const val SPLASH_SECONDS = 0.4f
        private const val GRAVITY = 26f
        private const val STIFFNESS = 420f
        private const val SHAKE_SECONDS = 0.7f
        private const val SUBSTEP_SECONDS = 1f / 240f
        private const val MAX_STEP_SECONDS = 0.066f
    }
}
