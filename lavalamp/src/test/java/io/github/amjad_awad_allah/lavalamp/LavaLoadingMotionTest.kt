package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaLoadingMotionTest {
    private val motion = LavaLoadingMotion
    private val phases = List(100) { it / 100f }

    @Test
    fun `the loop repeats without a jump`() {
        for (i in 0 until motion.BLOB_COUNT - 1) {
            assertEquals(motion.dropletX(i, 0f, false), motion.dropletX(i, 1f, false), 1e-3f)
            assertEquals(motion.dropletY(i, 0f, false), motion.dropletY(i, 1f, false), 1e-3f)
        }
        assertEquals(motion.wave(0.3f, 0.5f, 0f, false), motion.wave(0.3f, 0.5f, 1f, false), 1e-3f)
        assertEquals(motion.bubbleDepth(1, 0.5f, 0f, false), motion.bubbleDepth(1, 0.5f, 1f, false), 1e-3f)
    }

    @Test
    fun `droplets never leave the indicator`() {
        for (phase in phases) for (i in 0 until motion.BLOB_COUNT - 1) {
            val inside = motion.DROPLET_RADIUS..1f - motion.DROPLET_RADIUS
            assertTrue(motion.dropletX(i, phase, false) in inside)
            assertTrue(motion.dropletY(i, phase, false) in inside)
        }
    }

    @Test
    fun `the surface matches the progress`() {
        assertEquals(0.5f, motion.surface(0.5f), 1e-6f)
        for (percent in 0..100) assertEquals(1f - percent / 100f, motion.surface(percent / 100f), 0.031f)
    }

    @Test
    fun `nothing shows when empty and no gap when full`() {
        for (phase in phases) for (x in phases) {
            assertTrue(motion.surface(0f) + motion.wave(x, 0f, phase, false) > 1f)
            assertTrue(motion.surface(1f) + motion.wave(x, 1f, phase, false) < 0f)
        }
        for (phase in phases) for (i in 0 until motion.BUBBLE_COUNT) {
            assertTrue(motion.surface(0f) + motion.bubbleDepth(i, 0f, phase, false) - motion.BUBBLE_RADIUS > 1f)
        }
    }

    @Test
    fun `reduced motion keeps bubbles in the liquid`() {
        for (phase in phases) assertEquals(motion.BUBBLE_RADIUS, motion.bubbleDepth(0, 0.5f, phase, true), 0f)
    }
}
