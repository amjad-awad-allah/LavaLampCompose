package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** How far a [LavaLogo] is formed. The places of the blobs only depend on this and on the time, so it can turn around at any moment. */
internal class LavaLogoMotion(isFormed: Boolean) {
    /** Seconds of motion so far, for everything that drifts by itself. */
    var time = 0f
        private set

    /** 0 for loose blobs, 1 for the finished shape. */
    var form = if (isFormed) 1f else 0f
        private set

    /** Changes with every movement. Drawing reads it to be repeated. */
    var tick by mutableIntStateOf(0)
        private set

    /** Radius of the drifting blobs, relative to the longer side of the picture. Changes smoothly from one picture to the next. */
    var driftRadius = 0f
        private set

    private var isCalm = false

    /** @param evenRadius see [LavaLogoPlan.evenRadius], or 0 if there is no shape yet. */
    fun step(seconds: Float, isFormed: Boolean, isCalm: Boolean, evenRadius: Float) {
        val dt = seconds.coerceIn(0f, MAX_STEP_SECONDS)
        this.isCalm = isCalm
        time += dt * if (isCalm) 0.35f else 1f
        form = (form + if (isFormed) dt / FORM_SECONDS else -dt / MELT_SECONDS).coerceIn(0f, 1f)
        driftRadius = if (driftRadius == 0f) evenRadius else driftRadius + (evenRadius - driftRadius) * (1f - exp(-5f * dt))
        tick++
    }

    /** Ends all motion at once, for a system without animations. */
    fun snapTo(isFormed: Boolean, evenRadius: Float) {
        driftRadius = evenRadius
        form = if (isFormed) 1f else 0f
        tick++
    }

    /** How much of its way from drifting to its place in the shape a blob has behind it. They do not all leave at once. */
    fun arrival(index: Int): Float {
        val start = 0.28f * ((index * 0.618f) % 1f)
        return smooth((form - start) / 0.46f)
    }

    /** How far the exact shape has grown out of the blobs. */
    val sharpness: Float get() = smooth((form - 0.66f) / 0.34f)

    /** Horizontal place of a drifting blob, from 0 to 1. */
    fun driftX(index: Int): Float {
        val phase = index * 2.399f
        return 0.5f + 0.5f * (0.62f * sin(time * (0.31f + 0.05f * (index % 5)) + phase) + 0.38f * sin(time * (0.53f + 0.04f * (index % 3)) + phase * 1.7f))
    }

    /** Vertical place of a drifting blob, from 0 to 1. */
    fun driftY(index: Int): Float {
        val phase = index * 1.618f + 1f
        return 0.5f + 0.5f * (0.62f * sin(time * (0.37f + 0.05f * (index % 4)) + phase * 1.3f) + 0.38f * sin(time * (0.61f + 0.03f * (index % 7)) + phase * 2.1f))
    }

    /** Blobs fly in an arc. Part of the distance that this one is beside the straight way. */
    fun arc(index: Int): Float =
        if (isCalm) 0f else 0.22f * sin(arrival(index) * PI.toFloat()) * if (index % 2 == 0) 1f else -1f

    companion object {
        const val FORM_SECONDS = 1.6f
        const val MELT_SECONDS = 1.2f
        private const val MAX_STEP_SECONDS = 0.066f

        private fun smooth(x: Float): Float {
            val t = x.coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
