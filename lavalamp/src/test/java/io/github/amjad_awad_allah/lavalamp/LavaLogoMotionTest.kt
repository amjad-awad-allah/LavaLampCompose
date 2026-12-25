package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaLogoMotionTest {
    private val motion = LavaLogoMotion(isFormed = false)

    private fun run(seconds: Float, isFormed: Boolean, onFrame: () -> Unit = {}) = repeat((seconds * 60).toInt()) {
        motion.step(1 / 60f, isFormed, isCalm = false, evenRadius = 0.1f)
        onFrame()
    }

    @Test
    fun `all blobs are in place before the exact shape is complete`() {
        run(LavaLogoMotion.FORM_SECONDS + 0.1f, isFormed = true) {
            if (motion.sharpness > 0.5f) for (i in 0 until 40) assertEquals(1f, motion.arrival(i), 0.05f)
        }
        assertEquals(1f, motion.sharpness, 0f)
    }

    @Test
    fun `it turns around on the way without a jump`() {
        run(0.8f, isFormed = true)
        var last = motion.arrival(3)
        run(2f, isFormed = false) {
            assertEquals(last, motion.arrival(3), 0.06f)
            last = motion.arrival(3)
        }
        assertEquals(0f, motion.form, 0f)
    }

    @Test
    fun `drifting blobs stay in the container and move all the time`() {
        val before = List(40) { motion.driftX(it) }
        run(30f, isFormed = false) {
            for (i in 0 until 40) assertTrue(motion.driftX(i) in 0f..1f && motion.driftY(i) in 0f..1f)
        }
        assertTrue(before.indices.count { before[it] != motion.driftX(it) } > 35)
    }

    @Test
    fun `without animations it is there at once`() {
        motion.snapTo(isFormed = true, evenRadius = 0.1f)
        assertEquals(1f, motion.sharpness, 0f)
        motion.snapTo(isFormed = false, evenRadius = 0.1f)
        assertEquals(0f, motion.sharpness, 0f)
    }

    @Test
    fun `the size of the drops follows a new picture smoothly`() {
        run(0.1f, isFormed = false)
        assertEquals(0.1f, motion.driftRadius, 0f)
        motion.step(1 / 60f, isFormed = false, isCalm = false, evenRadius = 0.2f)
        assertTrue(motion.driftRadius in 0.1f..0.12f)
    }
}
