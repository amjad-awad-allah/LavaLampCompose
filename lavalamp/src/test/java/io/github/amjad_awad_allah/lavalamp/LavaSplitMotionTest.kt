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
}
