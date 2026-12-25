package io.github.amjad_awad_allah.lavalamp

import android.view.Surface
import kotlin.math.exp

/**
 * Converts raw accelerometer readings into the tilt values consumed by the physics loop.
 *
 * - **Horizontal** tilt follows the absolute device angle, so leaning the device keeps biasing the fluid.
 * - **Vertical** tilt is measured relative to how the device is currently being held. A device held upright
 *   reads a constant ~9.81 m/s² on its vertical axis; using that value directly would overpower
 *   [LavaGravity]. The resting posture is learned slowly, so only *changes* in pitch slosh the fluid.
 */
internal class LavaTiltFilter {
    var tiltX = 0f
        private set
    var tiltY = 0f
        private set

    private var restingY = 0f
    private var lastTimestampNanos = 0L
    private var hasRestingPosture = false

    /** Forgets the learned posture. Call when the sensor is (re)registered. */
    fun reset() {
        tiltX = 0f
        tiltY = 0f
        restingY = 0f
        lastTimestampNanos = 0L
        hasRestingPosture = false
    }

    /**
     * @param x Raw accelerometer X in device coordinates.
     * @param y Raw accelerometer Y in device coordinates.
     * @param displayRotation One of the [Surface] `ROTATION_*` constants.
     */
    fun update(x: Float, y: Float, displayRotation: Int, timestampNanos: Long) {
        // The sensor axes are fixed to the device, not to the screen content.
        val screenX = when (displayRotation) {
            Surface.ROTATION_90 -> -y
            Surface.ROTATION_180 -> -x
            Surface.ROTATION_270 -> y
            else -> x
        }
        val screenY = when (displayRotation) {
            Surface.ROTATION_90 -> x
            Surface.ROTATION_180 -> -y
            Surface.ROTATION_270 -> -x
            else -> y
        }

        if (!hasRestingPosture) {
            restingY = screenY
            hasRestingPosture = true
        } else {
            val elapsedSeconds = ((timestampNanos - lastTimestampNanos) / 1_000_000_000f).coerceAtLeast(0f)
            val follow = 1f - exp(-elapsedSeconds / POSTURE_TIME_CONSTANT_SECONDS)
            restingY += (screenY - restingY) * follow
        }
        lastTimestampNanos = timestampNanos

        tiltX = tiltX * 0.85f + (-screenX * TILT_GAIN) * 0.15f
        tiltY = tiltY * 0.85f + ((screenY - restingY) * TILT_GAIN) * 0.15f
    }

    private companion object {
        const val TILT_GAIN = 18f
        const val POSTURE_TIME_CONSTANT_SECONDS = 2f
    }
}
