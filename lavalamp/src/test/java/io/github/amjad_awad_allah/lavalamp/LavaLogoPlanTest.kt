package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class LavaLogoPlanTest {
    private fun ring(x: Int, y: Int) = hypot(x - 47.5f, y - 47.5f) in 22f..44f

    @Test
    fun `a disk begins with one circle that fills it`() {
        val first = LavaLogoPlan.of(96, 96, 10) { x, y -> hypot(x - 47.5f, y - 47.5f) < 40f }.circles.first()
        assertEquals(0.5f, first.x, 0.02f)
        assertEquals(0.5f, first.y, 0.02f)
        assertEquals(40 / 96f, first.radius, 0.02f)
    }

    @Test
    fun `circles stay inside the shape, and cover all of it once they have grown`() {
        val plan = LavaLogoPlan.of(96, 96, 28, ::ring)
        assertTrue(plan.circles.size in 10..28)
        for (y in 0 until 96) for (x in 0 until 96) {
            fun isIn(circle: LavaLogoPlan.Circle, radius: Float) =
                hypot(circle.x * 96 - x - 0.5f, circle.y * 96 - y - 0.5f) <= radius * 96
            if (ring(x, y)) {
                assertTrue("$x $y", plan.circles.any { isIn(it, it.reach) })
            } else {
                assertTrue("$x $y", plan.circles.none { isIn(it, it.radius - 1.5f / 96) })
            }
        }
    }

    @Test
    fun `a wide picture keeps its proportions`() {
        val plan = LavaLogoPlan.of(96, 24, 8) { _, _ -> true }
        assertEquals(4f, plan.aspect, 0f)
        assertTrue(plan.circles.all { it.y in 0f..0.25f })
        assertTrue(plan.circles.any { it.x < 0.3f } && plan.circles.any { it.x > 0.7f })
    }

    @Test
    fun `nothing comes out of an empty picture`() {
        val plan = LavaLogoPlan.of(96, 96, 28) { _, _ -> false }
        assertTrue(plan.circles.isEmpty())
        assertEquals(0f, plan.evenRadius, 0f)
    }
}
