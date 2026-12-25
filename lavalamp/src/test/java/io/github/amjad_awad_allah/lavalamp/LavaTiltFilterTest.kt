package io.github.amjad_awad_allah.lavalamp

import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LavaTiltFilterTest {
    private val gravity = 9.81f
    private var now = 1_000_000_000L

    private fun LavaTiltFilter.hold(x: Float, y: Float, seconds: Float, rotation: Int = Surface.ROTATION_0) {
        repeat((seconds / 0.06f).toInt()) {
            now += 60_000_000L
            update(x, y, rotation, now)
        }
    }

    @Test
    fun holdingTheDeviceUprightProducesNoVerticalTilt() {
        val filter = LavaTiltFilter()
        repeat(100) {
            filter.hold(0f, gravity, 0.06f)
            assertEquals(0f, filter.tiltY, 0.001f)
        }
    }

    @Test
    fun changingPitchSloshesAndThenSettles() {
        val filter = LavaTiltFilter()
        filter.hold(0f, 0f, 2f)
        filter.hold(0f, gravity, 0.6f)
        assertTrue("Pitch change should be felt, was ${filter.tiltY}", filter.tiltY > 50f)
        filter.hold(0f, gravity, 25f)
        assertEquals(0f, filter.tiltY, 1f)
    }

    @Test
    fun horizontalTiltFollowsTheAbsoluteAngle() {
        val filter = LavaTiltFilter()
        filter.hold(2f, gravity, 20f)
        assertEquals(-2f * 18f, filter.tiltX, 0.1f)
    }

    @Test
    fun uprightDeviceIsNeutralInEveryScreenOrientation() {
        val uprightReadings = mapOf(
            Surface.ROTATION_0 to (0f to gravity),
            Surface.ROTATION_90 to (gravity to 0f),
            Surface.ROTATION_180 to (0f to -gravity),
            Surface.ROTATION_270 to (-gravity to 0f)
        )
        for ((rotation, reading) in uprightReadings) {
            val filter = LavaTiltFilter()
            filter.hold(reading.first, reading.second, 3f, rotation)
            assertTrue("rotation=$rotation tiltX=${filter.tiltX}", abs(filter.tiltX) < 0.01f)
            assertTrue("rotation=$rotation tiltY=${filter.tiltY}", abs(filter.tiltY) < 0.01f)
        }
    }

    @Test
    fun resetForgetsThePreviousPosture() {
        val filter = LavaTiltFilter()
        filter.hold(3f, 0f, 3f)
        filter.reset()
        filter.hold(0f, gravity, 0.06f)
        assertEquals(0f, filter.tiltX, 0.001f)
        assertEquals(0f, filter.tiltY, 0.001f)
    }
}
