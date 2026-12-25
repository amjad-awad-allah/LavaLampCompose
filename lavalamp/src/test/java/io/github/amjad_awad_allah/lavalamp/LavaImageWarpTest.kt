package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class LavaImageWarpTest {
    private val frame = 1f / 60f
    private val bounds = Rect(90f, 630f, 990f, 1530f)
    private val center = bounds.center
    private val warp = LavaImageWarp().also { it.resize(bounds) }

    private fun places() = FloatArray(warp.placesSize).also { warp.copyPlacesTo(it) }

    private fun move(
        seconds: Float,
        touch: Offset? = null,
        strength: Float = 0.05f,
        tilt: Offset = Offset.Zero,
        isCalm: Boolean = false,
        each: () -> Unit = {}
    ) = repeat((seconds / frame).toInt()) {
        warp.step(frame, touch, 1f, strength, tilt, isCalm)
        each()
    }

    /** Pulls the image from [from] by [by] within half a second and holds it there. */
    private fun drag(from: Offset, by: Offset, strength: Float = 0.05f, isCalm: Boolean = false, each: () -> Unit = {}) {
        for (i in 0..30) move(frame * 1.01f, from + by * (i / 30f), strength, isCalm = isCalm, each = each)
        move(0.5f, from + by, strength, isCalm = isCalm, each = each)
    }

    private val places0 = places()
    private fun largestShift() = places().toList().chunked(2).zip(places0.toList().chunked(2)).maxOf { (a, b) -> hypot(a[0] - b[0], a[1] - b[1]) }

    /** Fails if any cell of the mesh has turned over or if neighbors have been torn apart. */
    private fun assertInOnePiece() {
        val p = places()
        val perRow = warp.columns + 1
        val cell = bounds.width / warp.columns
        fun x(column: Int, row: Int) = p[2 * (row * perRow + column)]
        fun y(column: Int, row: Int) = p[2 * (row * perRow + column) + 1]
        for (row in 0 until warp.rows) for (column in 0 until warp.columns) {
            val ax = x(column + 1, row) - x(column, row)
            val ay = y(column + 1, row) - y(column, row)
            val bx = x(column, row + 1) - x(column, row)
            val by = y(column, row + 1) - y(column, row)
            assertTrue("folded at $column, $row", ax * by - ay * bx > 0f)
            assertTrue("torn at $column, $row", hypot(ax, ay) < 3f * cell && hypot(bx, by) < 3f * cell)
        }
    }

    @Test
    fun `covers the image exactly at rest`() {
        assertTrue(warp.isAtRest)
        val p = places()
        assertEquals(bounds.left, p[0], 0.01f)
        assertEquals(bounds.top, p[1], 0.01f)
        assertEquals(bounds.right, p[p.size - 2], 0.01f)
        assertEquals(bounds.bottom, p[p.size - 1], 0.01f)
        move(1f)
        assertTrue(warp.isAtRest)
    }

    @Test
    fun `follows the finger and pulls its surroundings along`() {
        drag(center, Offset(150f, 0f))
        val shifts = places().toList().chunked(2).zip(places0.toList().chunked(2)).map { (a, b) -> b[0] to a[0] - b[0] }
        val row = shifts.subList(warp.rows / 2 * (warp.columns + 1), warp.rows / 2 * (warp.columns + 1) + warp.columns + 1)
        val atFinger = row.minBy { abs(it.first - center.x) }.second
        val nearby = row.minBy { abs(it.first - center.x - 150f) }.second
        assertTrue("$atFinger", atFinger in 80f..150f)
        assertTrue("$nearby", nearby in 20f..atFinger)
    }

    @Test
    fun `stays in one piece however it is dragged`() {
        for (from in listOf(center, bounds.topLeft + Offset(20f, 20f), Offset(bounds.right - 5f, center.y))) {
            for (by in listOf(Offset(900f, 0f), Offset(-700f, -700f), Offset(0f, 1200f), Offset(-900f, 0f))) {
                drag(from, by, each = ::assertInOnePiece)
                move(3f, each = ::assertInOnePiece)
            }
        }
    }

    @Test
    fun `returns to the exact picture after a drag or a shake`() {
        drag(center, Offset(300f, 100f))
        move(3f)
        assertTrue(warp.isAtRest)
        assertEquals(0f, largestShift(), 0.01f)
        repeat(5) {
            warp.shake(1f)
            move(0.2f, each = ::assertInOnePiece)
            assertTrue("${largestShift()}", largestShift() > 25f)
            move(4f)
            assertTrue(warp.isAtRest)
        }
    }

    @Test
    fun `swings back softly, or without swinging when calm`() {
        fun lowest(isCalm: Boolean): Float {
            drag(center, Offset(250f, 0f), isCalm = isCalm)
            var lowest = 0f
            val middle = 2 * (warp.rows / 2 * (warp.columns + 1) + warp.columns / 2)
            move(3f, isCalm = isCalm) { lowest = minOf(lowest, places()[middle] - places0[middle]) }
            return lowest
        }
        assertTrue(lowest(false) < -5f)
        assertTrue(lowest(true) > -5f)
    }

    @Test
    fun `without restoration it stays the way it was bent`() {
        drag(center, Offset(200f, 0f), strength = 0f)
        val bent = largestShift()
        move(5f, strength = 0f)
        assertTrue(bent > 80f)
        assertEquals(bent, largestShift(), bent * 0.15f)
    }

    @Test
    fun `can be bent again from where it is without a jump`() {
        drag(center, Offset(200f, 0f), strength = 0f)
        move(1f, strength = 0f)
        val before = largestShift()
        move(0.3f, center + Offset(120f, 0f), strength = 0f)
        assertEquals(before, largestShift(), 25f)
    }

    @Test
    fun `sags when tilted and stays in one piece`() {
        move(3f, tilt = Offset(0f, 40f * 14f), each = ::assertInOnePiece)
        assertTrue(largestShift() > 4f)
        assertTrue(places().filterIndexed { i, _ -> i % 2 == 1 }.sum() > places0.filterIndexed { i, _ -> i % 2 == 1 }.sum())
        move(4f)
        assertTrue(warp.isAtRest)
    }

    @Test
    fun `ignores a finger that comes from outside`() {
        move(0.5f, Offset(20f, 100f))
        move(0.5f, center)
        assertTrue(warp.isAtRest)
    }

    @Test
    fun `survives long frames`() {
        warp.step(0.5f, center, 1f, 0.05f, Offset.Zero, false)
        warp.step(0.5f, center + Offset(300f, 0f), 1f, 0.05f, Offset.Zero, false)
        assertFalse(places().any { it.isNaN() || abs(it) > 5000f })
        repeat(20) { warp.step(0.5f, null, 1f, 1f, Offset.Zero, false) }
        repeat(400) { warp.step(frame, null, 1f, 1f, Offset.Zero, false) }
        assertTrue(warp.isAtRest)
    }
}
