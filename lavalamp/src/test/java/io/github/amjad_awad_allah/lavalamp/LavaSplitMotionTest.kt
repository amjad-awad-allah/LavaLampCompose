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
    fun `the border is never a straight line`() {
        for (hasDrop in listOf(true, false)) run(600) {
            val edge = heights.map { motion.edge(it, hasDrop) }
            assertTrue(edge.max() - edge.min() > 0.02f)
        }
    }

    @Test
    fun `a drop is chosen only when it is far enough in the other side`() {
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
    fun `the drop settles in first, then the chosen one floods the other, and rests`() {
        for (side in LavaSplitSide.entries) {
            motion.moveTo(side)
            run(6)
            assertEquals(0.5f, motion.level, 0.01f)
            run(170)
            assertTrue(motion.isCovered)
            for (y in heights) {
                if (side == LavaSplitSide.START) assertTrue(motion.edge(y, true) > 1f) else assertTrue(motion.edge(y, true) < 0f)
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

    @Test
    fun `a slanted border leans, and still covers everything once a side is chosen`() {
        for (side in LavaSplitSide.entries) for (slant in listOf(0.36f, -0.36f)) {
            val slanted = LavaSplitMotion(slant = slant)
            slanted.step(0f, isCalm = true)
            assertEquals(slant, slanted.edge(0f, true) - slanted.edge(1f, true), 0.1f)
            slanted.moveTo(side)
            slanted.snapToTarget()
            assertTrue(slanted.isCovered)
            for (y in heights) assertTrue(if (side == LavaSplitSide.START) slanted.edge(y, true) > 1f else slanted.edge(y, true) < 0f)
        }
    }

    @Test
    fun `the surface is lowest where the liquids meet, and never leaves the component`() {
        val slanted = LavaSplitMotion(slant = 0.36f)
        repeat(300) {
            slanted.step(1 / 60f, isCalm = false)
            val surface = heights.map { x -> slanted.surface(x, 0.2f) }
            assertTrue(surface.min() >= 0f)
            assertEquals(slanted.edge(0.2f, true), heights[surface.indexOf(surface.max())], 0.15f)
        }
    }

    private class Drop(val x: Float, val y: Float, val radius: Float, val side: LavaSplitSide)

    private fun drops() = buildList { motion.forEachDrop { x, y, radius, side -> add(Drop(x, y, radius, side)) } }

    @Test
    fun `drops of both liquids change sides all the time`() {
        val seen = mutableListOf<Drop>()
        run(1200) { seen += drops() }
        assertTrue(seen.any { it.side == LavaSplitSide.START && it.x > 0.56f && it.radius > 0.03f })
        assertTrue(seen.any { it.side == LavaSplitSide.END && it.x < 0.44f && it.radius > 0.03f })
    }

    @Test
    fun `the other liquid flows back past both sides of a pull`() {
        motion.snapToTarget()
        val before = heights.map { motion.edge(it, true) }
        motion.press(LavaSplitSide.START, 0.5f)
        motion.drag(0.18f, 0.5f)
        val change = heights.mapIndexed { i, y -> motion.edge(y, true) - before[i] }
        assertTrue(change[20] > 0.1f)
        assertTrue(change[10] < -0.04f && change[30] < -0.04f)
        run(1, isCalm = true)
        val answers = drops().filter { it.side == LavaSplitSide.END }
        assertTrue(answers.any { it.y < 0.4f && it.x < 0.5f } && answers.any { it.y > 0.6f && it.x < 0.5f })
    }

    @Test
    fun `both liquids mix during the flood, and nothing of it is left`() {
        motion.moveTo(LavaSplitSide.START)
        var hasMixed = false
        run(240) { hasMixed = hasMixed || motion.level > 0.9f && drops().any { it.side == LavaSplitSide.END && it.radius > 0.04f && it.x < 1f } }
        assertTrue(hasMixed)
        assertTrue(motion.isCovered)
        assertTrue(drops().isEmpty())
    }

    @Test
    fun `calm liquids exchange nothing`() {
        run(300, isCalm = true) { assertTrue(drops().isEmpty()) }
        motion.moveTo(LavaSplitSide.END)
        run(300, isCalm = true) { assertTrue(drops().size <= 5) }
        assertTrue(motion.isCovered)
    }
}
