package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class LavaCardMotionTest {
    private val blobs = 0 until LavaCardMotion.BLOB_COUNT

    @Test
    fun `blobs stay near the card and move slowly`() {
        for (step in 0..6000) {
            val t = step / 10f
            for (i in blobs) {
                assertTrue(LavaCardMotion.x(i, t) in -0.15f..1.15f)
                assertTrue(LavaCardMotion.y(i, t) in -0.05f..1.05f)
                assertTrue(hypot(LavaCardMotion.x(i, t + 0.1f) - LavaCardMotion.x(i, t), LavaCardMotion.y(i, t + 0.1f) - LavaCardMotion.y(i, t)) < 0.03f)
            }
        }
    }

    @Test
    fun `blobs meet and part`() {
        // In a card twice as wide as high, with a radius of 0.27 of its height
        var changes = 0
        var before = 0
        for (t in 0..300) {
            val touching = blobs.sumOf { i ->
                blobs.count { j ->
                    j > i && hypot(
                        (LavaCardMotion.x(i, t.toFloat()) - LavaCardMotion.x(j, t.toFloat())) * 2f,
                        LavaCardMotion.y(i, t.toFloat()) - LavaCardMotion.y(j, t.toFloat())
                    ) < 0.27f * (LavaCardMotion.radius(i) + LavaCardMotion.radius(j))
                }
            }
            if (touching != before) changes++
            before = touching
        }
        assertTrue("$changes", changes > 60)
    }
}
