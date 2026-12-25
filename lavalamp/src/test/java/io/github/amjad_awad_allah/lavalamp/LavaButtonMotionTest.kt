package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class LavaButtonMotionTest {
    private val frame = 1f / 60f

    private fun motion(calm: Boolean = false) = LavaButtonMotion(calm).apply { resize(3f) }
    private fun LavaButtonMotion.positions() = List(count) { x(it) to y(it) }
    private fun LavaButtonMotion.distanceTo(px: Float, py: Float) = (0 until count).sumOf { hypot(x(it) - px, y(it) - py).toDouble() }

    /** @return seconds until nothing moves, failing if that never happens. */
    private fun LavaButtonMotion.settle(): Float {
        var seconds = 0f
        while (!isSettled) {
            step(frame)
            seconds += frame
            assertTrue("still moving after $seconds s", seconds < 5f)
        }
        return seconds
    }

    @Test
    fun `starts at rest`() {
        assertTrue(motion().isSettled)
    }

    @Test
    fun `liquid gathers at the finger, stops there, and returns`() {
        val motion = motion()
        val home = motion.positions()
        val before = motion.distanceTo(1.5f, 0.5f)

        motion.press(1.5f, 0.5f)
        assertTrue(motion.settle() < 2f)
        assertTrue(motion.distanceTo(1.5f, 0.5f) < before * 0.8)

        motion.release()
        assertTrue(motion.settle() < 2f)
        assertEquals(home, motion.positions())
    }

    @Test
    fun `a tap within one frame still moves the liquid`() {
        val motion = motion()
        val home = motion.positions()
        motion.press(1.5f, 0.5f)
        motion.release()
        repeat(4) { motion.step(frame) }
        assertTrue(motion.positions().zip(home).any { (now, then) -> abs(now.first - then.first) + abs(now.second - then.second) > 0.05f })
    }

    @Test
    fun `frame rate does not change the motion`() {
        val slow = motion().apply { press(1f, 0.5f); repeat(6) { step(1f / 30f) } }
        val fast = motion().apply { press(1f, 0.5f); repeat(24) { step(1f / 120f) } }
        slow.positions().zip(fast.positions()).forEach { (a, b) ->
            assertEquals(a.first, b.first, 0.01f)
            assertEquals(a.second, b.second, 0.01f)
        }
    }

    @Test
    fun `reduced motion does not swing past the target`() {
        val motion = motion(calm = true)
        motion.press(1.5f, 0.5f)
        motion.settle()
        val target = motion.positions()
        val restarted = motion(calm = true).apply { press(1.5f, 0.5f) }
        val home = motion(calm = true).positions()
        while (!restarted.isSettled) {
            restarted.step(frame)
            restarted.positions().forEachIndexed { i, (x, _) ->
                val range = minOf(home[i].first, target[i].first) - 0.01f..maxOf(home[i].first, target[i].first) + 0.01f
                assertTrue(x in range)
            }
        }
    }

    @Test
    fun `handles odd sizes`() {
        for (aspect in listOf(0.01f, 1f, 50f)) {
            val motion = LavaButtonMotion().apply { resize(aspect) }
            assertTrue(motion.count in LavaButtonMotion.MIN_BLOBS..LavaButtonMotion.MAX_BLOBS)
        }
        val unmeasured = LavaButtonMotion().apply { resize(Float.NaN); resize(Float.POSITIVE_INFINITY); press(0f, 0f) }
        unmeasured.step(frame)
        assertFalse(unmeasured.positions().any { it.first.isNaN() })
    }
}
