package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaSplitMotionTest {
    private val motion = LavaSplitMotion()
    private val heights = List(41) { it / 40f }

    private fun run(frames: Int, isCalm: Boolean = false, onFrame: () -> Unit = {}) = repeat(frames) {
        motion.step(1 / 60f, isCalm)
        onFrame()
    }

    @Test
    fun `the border is never a straight line, and there is always space between the liquids`() {
        for (hasDrop in listOf(true, false)) run(600) {
            val edge = heights.map { motion.startEdge(it, hasDrop) }
            assertTrue(edge.max() - edge.min() > 0.02f)
            heights.forEach { assertTrue(motion.endEdge(it, hasDrop) - motion.startEdge(it, hasDrop) > 0.02f) }
        }
    }

    @Test
    fun `a drop is chosen only when it touches the other side`() {
        motion.press(LavaSplitSide.START, 0.4f)
        assertNull(motion.drag(0.1f, 0.4f))
        assertNull(motion.drag(0.2f, 0.4f))
        assertEquals(LavaSplitSide.START, motion.drag(0.3f, 0.4f))
    }

    @Test
    fun `the end side pulls to the left`() {
        motion.press(LavaSplitSide.END, 0.4f)
        assertNull(motion.drag(0.1f, 0.4f))
        assertTrue(motion.dropX < 0.45f)
        assertEquals(LavaSplitSide.END, motion.drag(0.3f, 0.4f))
    }

    @Test
    fun `pulling away from the other side does nothing`() {
        motion.press(LavaSplitSide.START, 0.4f)
        assertNull(motion.drag(-0.5f, 0.4f))
        assertEquals(0f, motion.pull, 0f)
    }

    @Test
    fun `a drop that is let go returns`() {
        motion.press(LavaSplitSide.START, 0.4f)
        motion.drag(0.2f, 0.4f)
        motion.release()
        run(180)
        assertEquals(0f, motion.pull, 0.001f)
        assertEquals(0.5f, motion.level, 0.001f)
    }

    @Test
    fun `the liquids meet first, then the chosen one floods the other, and rests`() {
        for (side in LavaSplitSide.entries) {
            motion.moveTo(side)
            run(6)
            assertEquals(0.5f, motion.level, 0.01f)
            run(170)
            assertTrue(motion.isCovered)
            for (y in heights) {
                if (side == LavaSplitSide.START) assertTrue(motion.startEdge(y, true) > 1f) else assertTrue(motion.endEdge(y, true) < 0f)
            }
            motion.moveTo(null)
            assertFalse(motion.isCovered)
            run(240)
            assertEquals(0.5f, motion.level, 0.005f)
        }
    }

    @Test
    fun `without animations the drop follows the finger and is gone afterwards`() {
        motion.snapToTarget()
        motion.press(LavaSplitSide.START, 0.4f)
        motion.drag(0.15f, 0.4f)
        assertTrue(motion.pull > 0.15f)
        motion.release()
        assertEquals(0f, motion.pull, 0f)
        motion.moveTo(LavaSplitSide.END)
        motion.snapToTarget()
        assertTrue(motion.isCovered)
    }

    @Test
    fun `starts covered if the choice was made before`() {
        assertTrue(LavaSplitMotion(LavaSplitSide.START).isCovered)
    }

    private class Drop(val x: Float, val radius: Float, val mixture: Float)

    private fun drops() = buildList { motion.forEachDrop { x, _, radius, mixture -> add(Drop(x, radius, mixture)) } }

    @Test
    fun `drops change sides all the time, and take on the color of the other side`() {
        val seen = mutableListOf<Drop>()
        run(1200) { seen += drops() }
        assertTrue(seen.any { it.x < 0.47f } && seen.any { it.x > 0.53f })
        for (drop in seen) {
            if (drop.x < 0.36f) assertEquals(0f, drop.mixture, 0.05f)
            if (drop.x > 0.64f) assertEquals(1f, drop.mixture, 0.05f)
        }
    }

    @Test
    fun `the other side answers a pull with a drop of its own`() {
        motion.press(LavaSplitSide.START, 0.4f)
        motion.drag(0.18f, 0.4f)
        run(1, isCalm = true)
        assertTrue(drops().any { it.x > motion.dropX && it.mixture > 0.7f })
    }

    @Test
    fun `both liquids mix during the flood, and nothing of it is left`() {
        motion.moveTo(LavaSplitSide.START)
        var hasMixed = false
        run(240) { hasMixed = hasMixed || motion.level > 0.9f && drops().any { it.mixture == 1f && it.radius > 0.04f && it.x < 1f } }
        assertTrue(hasMixed)
        assertTrue(motion.isCovered)
        assertTrue(drops().isEmpty())
    }

    @Test
    fun `calm liquids exchange nothing`() {
        run(300, isCalm = true) { assertTrue(drops().isEmpty()) }
        motion.moveTo(LavaSplitSide.END)
        run(300, isCalm = true) { assertTrue(drops().size <= 4) }
        assertTrue(motion.isCovered)
    }
}
