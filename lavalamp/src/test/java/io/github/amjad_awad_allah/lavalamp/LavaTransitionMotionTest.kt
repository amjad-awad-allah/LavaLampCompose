package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class LavaTransitionMotionTest {
    private val progress = LavaTransitionProgress()
    private val shapes = listOf(LavaTransitionShape(1f, 2.2f), LavaTransitionShape(2.2f, 1f), LavaTransitionShape(1f, 1f))

    /** Steps until [until] holds and checks on the way that the liquid never jumps. */
    private fun run(isShown: () -> Boolean, onCovered: () -> Unit = {}, until: () -> Boolean) {
        repeat(1000) {
            if (until()) return
            val before = progress.value
            if (progress.step(STEP, isShown())) onCovered()
            assertTrue(abs(progress.value - before) <= STEP * 1.001f)
        }
        throw AssertionError("did not arrive, at ${progress.value}")
    }

    @Test
    fun `exchanges the content once, while it is covered`() {
        var exchanges = 0
        progress.begin()
        run({ exchanges > 0 }, { exchanges++; assertEquals(LavaTransitionProgress.COVERED, progress.value, 0f) }) { progress.value == 1f }
        assertEquals(1, exchanges)
    }

    @Test
    fun `going back to the shown content early does not cover it`() {
        progress.begin()
        run({ false }) { progress.value > 0.2f }
        run({ true }, { throw AssertionError("exchanged") }) { progress.value == 0f }
        assertTrue(progress.isAtRest)
    }

    @Test
    fun `a new target while uncovering covers the content again`() {
        var isShown = false
        progress.begin()
        run({ isShown }, { isShown = true }) { progress.value > 0.8f }
        isShown = false
        run({ isShown }, { isShown = true; assertEquals(LavaTransitionProgress.COVERED, progress.value, 0f) }) { isShown }
        run({ isShown }) { progress.value == 1f }
    }

    @Test
    fun `a new target exactly while covered exchanges at once`() {
        var isShown = false
        progress.begin()
        run({ isShown }, { isShown = true }) { isShown }
        assertTrue(progress.step(STEP, isShown = false))
        assertFalse(progress.isAtRest)
    }

    @Test
    fun `a new target in the last moment is still covered`() {
        var isShown = false
        progress.begin()
        run({ isShown }, { isShown = true }) { progress.value > 0.98f }
        isShown = false
        run({ isShown }, { isShown = true }) { isShown }
        assertEquals(LavaTransitionProgress.COVERED, progress.value, 0f)
    }

    @Test
    fun `nothing is visible at the ends and everything is covered in the middle`() {
        for (shape in shapes) {
            for (step in 0..20) {
                val x = step / 20f * shape.width
                assertTrue(shape.frontY(x, 0f) > shape.height)
                assertTrue(shape.backY(x, 1f) < 0f)
                for (p in listOf(LavaTransitionShape.FRONT_END, 0.5f, LavaTransitionShape.BACK_START)) {
                    // The blur that melts the drops reaches about 0.13 from the edge
                    assertTrue(shape.frontY(x, p) < -0.13f)
                    assertTrue(shape.backY(x, p) > shape.height + 0.13f)
                }
            }
            for (i in 0 until shape.dropCount) {
                assertTrue(shape.frontDropY(i, 0f) - shape.dropRadius(i) > shape.height)
                assertTrue(shape.backDropY(i, 0f) - shape.dropRadius(i) > shape.height)
                assertTrue(shape.frontDropY(i, 1f) + shape.dropRadius(i) < 0f)
                assertTrue(shape.backDropY(i, 1f) + shape.dropRadius(i) < 0f)
                assertTrue(shape.dropX(i) in 0f..shape.width)
            }
        }
    }

    @Test
    fun `the back edge never overtakes the front`() {
        for (shape in shapes) for (p in 0..100) for (x in 0..20) {
            val at = x / 20f * shape.width
            assertTrue(shape.frontY(at, p / 100f) <= shape.backY(at, p / 100f) + 0.17f)
        }
    }

    private companion object {
        const val STEP = 0.018f
    }
}
