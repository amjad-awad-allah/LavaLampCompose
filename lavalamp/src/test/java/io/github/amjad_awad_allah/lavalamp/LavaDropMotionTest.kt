package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaDropMotionTest {
    private val drop = LavaDropMotion(0f)

    private fun settle(isCalm: Boolean = false, onFrame: () -> Unit = {}): Int {
        for (frame in 1..600) {
            drop.step(1 / 60f, isCalm)
            onFrame()
            if (drop.isSettled) return frame
        }
        throw AssertionError("still moving")
    }

    @Test
    fun `the tail follows the head and both arrive`() {
        drop.moveTo(1f)
        repeat(6) { drop.step(1 / 60f, false) }
        assertTrue(drop.head > drop.tail + 0.2f)
        assertTrue(settle() < 90)
        assertEquals(1f, drop.head, 0f)
        assertEquals(1f, drop.tail, 0f)
    }

    @Test
    fun `calm drops neither stretch nor swing`() {
        drop.moveTo(1f)
        settle(isCalm = true) {
            assertEquals(drop.head, drop.tail, 0f)
            assertTrue(drop.head <= 1.001f)
        }
    }

    @Test
    fun `a held head is exactly under the finger`() {
        drop.moveTo(0.4f, isHeld = true)
        assertEquals(0.4f, drop.head, 0f)
        assertEquals(0f, drop.tail, 0f)
        drop.step(1 / 60f, false)
        assertEquals(0.4f, drop.head, 0.0001f)
        settle()
        assertEquals(0.4f, drop.tail, 0f)
    }

    @Test
    fun `turns around without a jump`() {
        drop.moveTo(1f)
        repeat(6) { drop.step(1 / 60f, false) }
        val before = drop.head
        drop.moveTo(0f)
        assertEquals(before, drop.head, 0f)
        settle()
        assertEquals(0f, drop.head, 0f)
    }

    @Test
    fun `an unchanged target needs no frames`() {
        drop.moveTo(0f)
        assertTrue(drop.isSettled)
    }

    @Test
    fun `survives long frames`() {
        drop.moveTo(3f)
        repeat(100) { drop.step(5f, false) }
        assertEquals(3f, drop.head, 0f)
    }
}
