package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaPinMotionTest {
    private val motion = LavaPinMotion(4, 0)

    private fun settle(isCalm: Boolean = false, onFrame: () -> Unit = {}) {
        repeat(300) {
            if (motion.isSettled) return
            motion.step(1 / 60f, isCalm)
            onFrame()
        }
        throw AssertionError("still moving")
    }

    @Test
    fun `a drop falls into its cell, splashes, and rests`() {
        motion.update(1, false)
        assertEquals(LavaPinMotion.START_HEIGHT, motion.drops[0].y, 0f)
        var hasSplashed = false
        settle { hasSplashed = hasSplashed || motion.drops[0].splashTime < 0.1f }
        assertTrue(hasSplashed)
        assertEquals(1f, motion.drops[0].size, 0f)
        assertEquals(0f, motion.drops[0].y, 0f)
        assertEquals(0f, motion.drops[1].size, 0f)
    }

    @Test
    fun `a complete code melts together only after the last drop has landed`() {
        motion.update(4, false)
        settle { if (motion.drops.any { it.isFalling }) assertEquals(0f, motion.union, 0f) }
        assertEquals(1f, motion.union, 0f)
        motion.update(3, false)
        settle()
        assertEquals(0f, motion.union, 0f)
        assertEquals(0f, motion.drops[3].size, 0f)
    }

    @Test
    fun `an error parts the drops and shakes them once`() {
        motion.update(4, false)
        settle()
        motion.update(4, true)
        var widest = 0f
        settle { widest = maxOf(widest, motion.shake) }
        assertTrue(widest > 0.05f)
        assertEquals(0f, motion.shake, 0f)
        assertEquals(0f, motion.union, 0f)
        assertEquals(1f, motion.alarm, 0f)
        motion.update(4, true)
        assertTrue(motion.isSettled)
    }

    @Test
    fun `calm drops neither fall nor shake`() {
        motion.update(4, true)
        settle(isCalm = true) {
            assertEquals(0f, motion.shake, 0f)
            motion.drops.forEach { assertEquals(0f, it.y, 0f) }
        }
        assertEquals(1f, motion.drops[3].size, 0f)
    }

    @Test
    fun `digits that are there from the start do not fall`() {
        val filled = LavaPinMotion(4, 2)
        assertTrue(filled.isSettled)
        assertEquals(1f, filled.drops[1].size, 0f)
        assertFalse(filled.drops[2].isFilled)
    }
}
