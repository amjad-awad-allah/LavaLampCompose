package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaPullMotionTest {
    private val motion = LavaPullMotion()

    /** Steps at 60 frames per second until everything rests, and returns the number of frames. */
    private fun settle(target: Float, isRefreshing: Boolean = false, isCalm: Boolean = false, onFrame: () -> Unit = {}): Int {
        for (frame in 1..600) {
            if (motion.step(1 / 60f, target, isRefreshing, isCalm)) return frame
            onFrame()
        }
        return Int.MAX_VALUE
    }

    @Test
    fun `pulling gets harder and never passes the limit`() {
        motion.drag(50f, false)
        val first = motion.offset
        motion.drag(50f, false)
        assertTrue(motion.offset - first < first)
        motion.drag(10_000f, false)
        assertTrue(motion.offset <= LavaPullMotion.LIMIT)
        assertTrue(motion.drag(-100f, false) < 0f)
    }

    @Test
    fun `arms after a comfortable distance`() {
        motion.drag(140f, false)
        assertFalse(motion.isArmed)
        motion.drag(30f, false)
        assertTrue(motion.isArmed)
    }

    @Test
    fun `a pull and its way back cancel out, and only the needed part is used`() {
        motion.drag(100f, false)
        assertEquals(-100f, motion.drag(-130f, false), 0.01f)
        assertEquals(0f, motion.offset, 0.001f)
        assertFalse(motion.isVisible)
    }

    @Test
    fun `while refreshing the gap can be pushed away and brought back`() {
        motion.snapTo(LavaPullMotion.REST, true)
        assertEquals(0f, motion.drag(20f, true), 0f)
        assertEquals(-LavaPullMotion.REST, motion.drag(-100f, true), 0.001f)
        assertEquals(LavaPullMotion.REST, motion.drag(100f, true), 0.001f)
    }

    @Test
    fun `goes back and rests`() {
        motion.drag(200f, false)
        assertTrue(settle(0f) < 90)
        assertEquals(0f, motion.offset, 0f)
        assertEquals(0f, motion.split, 0f)
    }

    @Test
    fun `keeps circling while refreshing unless pushed away`() {
        motion.drag(200f, false)
        assertEquals(Int.MAX_VALUE, settle(LavaPullMotion.REST, isRefreshing = true))
        assertEquals(LavaPullMotion.REST, motion.offset, 0.5f)
        assertEquals(1f, motion.split, 0.01f)
        assertTrue(settle(0f, isRefreshing = true) < 90)
    }

    @Test
    fun `held content stays under the finger while the droplets move`() {
        motion.drag(60f, false)
        val offset = motion.offset
        val phase = motion.phase
        assertFalse(motion.step(1 / 60f, null, isRefreshing = true, isCalm = false))
        assertEquals(offset, motion.offset, 0f)
        assertTrue(motion.phase != phase)
    }

    @Test
    fun `does not bounce when calm`() {
        motion.drag(200f, false)
        settle(LavaPullMotion.REST, isRefreshing = true, isCalm = true) { assertTrue(motion.offset > LavaPullMotion.REST - 0.1f) }
    }

    @Test
    fun `the neck breaks before the pull is armed`() {
        while (motion.offset < LavaPullMotion.THRESHOLD * 0.6f) motion.drag(1f, false)
        assertTrue(motion.neckRadius > 0f)
        while (!motion.isArmed) motion.drag(1f, false)
        assertEquals(0f, motion.neckRadius, 0f)
        assertTrue(motion.dropY - motion.dropRadius > LavaPullMotion.POOL_Y + motion.poolRadius)
    }

    @Test
    fun `the liquid stays within its area`() {
        fun check() {
            assertTrue(motion.dropY + motion.dropRadius < LavaPullMotion.HEIGHT)
            assertTrue(LavaPullMotion.POOL_SPREAD + motion.poolRadius < LavaPullMotion.WIDTH / 2f)
            for (i in 0 until LavaLoadingMotion.BLOB_COUNT - 1) {
                val x = motion.dropletX(i, false)
                assertTrue(x + motion.dropletRadius < LavaPullMotion.WIDTH / 2f && x - motion.dropletRadius > -LavaPullMotion.WIDTH / 2f)
            }
        }
        repeat(200) { motion.drag(5f, false); check() }
        settle(LavaPullMotion.REST, isRefreshing = true) { check() }
    }
}
