package io.github.amjad_awad_allah.lavalamp

import android.view.Surface
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class LavaSimulationTest {
    private val frame = 1f / 60f

    private fun simulation(config: LavaSimulationConfig = LavaSimulationConfig(), blobs: Int = 4) =
        LavaSimulation(config).apply {
            resize(1080, 2160)
            populateBlobs(blobs, listOf(Color.Red, Color.Blue))
        }

    private fun LavaSimulation.stepFor(seconds: Float) = repeat((seconds / frame).toInt()) { step(frame) }

    @Test
    fun `blobs wait for a measured container before they are placed`() {
        val simulation = LavaSimulation()
        simulation.populateBlobs(3, listOf(Color.Red))
        simulation.step(frame)
        assertTrue(simulation.blobs.all { it.x == -1f && it.y == -1f })

        simulation.resize(1080, 2160)
        simulation.step(frame)
        assertTrue(simulation.blobs.none { it.x == -1f })
    }

    @Test
    fun `gravity mode decides where blobs go`() {
        val rising = simulation(LavaSimulationConfig(gravityMode = LavaGravity.UP)).apply { stepFor(1f) }
        val falling = simulation(LavaSimulationConfig(gravityMode = LavaGravity.DOWN)).apply { stepFor(1f) }
        assertTrue(rising.blobs.map { it.vy }.average() < 0)
        assertTrue(falling.blobs.map { it.vy }.average() > 0)
    }

    /** Average distance the blobs move down, starting from the middle, while [each] sets the input. */
    private fun fall(seconds: Float, each: LavaSimulation.(Int) -> Unit): Double {
        val simulation = simulation()
        simulation.step(frame)
        simulation.blobs.forEachIndexed { i, blob -> blob.x = 400f + 90f * i; blob.y = 1080f }
        repeat((seconds / frame).toInt()) {
            simulation.each(it)
            simulation.step(frame)
        }
        return simulation.blobs.map { it.y }.average() - 1080
    }

    @Test
    fun `raising the device makes the liquid flow down until the posture is learned`() {
        val filter = LavaTiltFilter()
        var time = 0L
        fun hold(y: Float, seconds: Float) = repeat((seconds / 0.06f).toInt()) {
            time += 60_000_000L
            filter.update(0f, y, Surface.ROTATION_0, time)
        }
        fun LavaSimulation.slosh(y: Float, tick: Int) {
            if (tick % 4 == 0) hold(y, 0.07f)
            sensors.tiltY = filter.tiltY
        }

        hold(6f, seconds = 1f)
        assertTrue(fall(1f) { slosh(6f, it) } < -30)
        assertTrue(fall(2f) { slosh(9f, it) } > 50)
        hold(9f, seconds = 25f)
        assertTrue(fall(1f) { slosh(9f, it) } < -30)
    }

    @Test
    fun `blobs meet and part instead of gathering in one lump`() {
        val simulation = simulation(blobs = 8).apply { stepFor(20f) }
        var touching = 0
        var changes = 0
        var before = emptySet<Pair<Int, Int>>()
        repeat(120) {
            simulation.stepFor(0.5f)
            val blobs = simulation.blobs
            val now = blobs.indices.flatMap { i -> (i + 1 until blobs.size).map { i to it } }.filter { (i, j) ->
                hypot(blobs[i].x - blobs[j].x, blobs[i].y - blobs[j].y) < blobs[i].baseRadius + blobs[j].baseRadius
            }.toSet()
            touching += now.size
            changes += (now - before).size + (before - now).size
            before = now
        }
        // Of 28 pairs, a lump has about 16 that touch all the time
        assertTrue("$touching", touching / 120f < 6f)
        assertTrue("$changes", changes >= 10)
    }

    @Test
    fun `blobs circulate in the bottle`() {
        val simulation = simulation(LavaSimulationConfig(containerMode = LavaContainerMode.GLASS_BOTTLE), blobs = 6)
        simulation.stepFor(20f)
        val heights = List(6) { mutableListOf<Float>() }
        repeat(180) {
            simulation.stepFor(0.5f)
            simulation.blobs.forEachIndexed { i, blob -> heights[i] += blob.y }
        }
        heights.forEach { assertTrue(it.max() - it.min() > simulation.chamber.lampHeight * 0.4f) }
    }

    @Test
    fun `small containers get smaller blobs`() {
        val card = simulation().apply { resize(900, 500) }
        assertTrue(card.blobScale < simulation().blobScale)
    }

    @Test
    fun `liquid follows a finger held below it`() {
        assertTrue(fall(1f) { touch.isPressed = true; touch.touchX = 540f; touch.touchY = 1500f } > 30)
    }

    @Test
    fun `a config change applies from the next step`() {
        val simulation = simulation()
        simulation.stepFor(0.5f)
        simulation.config = simulation.config.copy(speed = 0f)
        val before = simulation.blobs.map { it.x to it.y }
        simulation.stepFor(0.5f)
        assertEquals(before, simulation.blobs.map { it.x to it.y })
    }

    @Test
    fun `recoloring fades in without restarting the flow`() {
        val simulation = simulation(LavaSimulationConfig(speed = 0f))
        simulation.step(frame)
        val before = simulation.blobs.map { it.id to it.y }
        simulation.recolorBlobs(listOf(Color.Green))
        simulation.step(frame)
        assertTrue(simulation.blobs.none { it.color == Color.Green })

        simulation.stepFor(LavaSimulation.RECOLOR_SECONDS + 0.1f)
        assertTrue(simulation.blobs.all { it.color == Color.Green })
        assertEquals(before, simulation.blobs.map { it.id to it.y })
    }

    @Test
    fun `droplets split off during a fade reach the new colors too`() {
        val simulation = simulation()
        simulation.step(frame)
        simulation.recolorBlobs(listOf(Color.Green))
        simulation.stepFor(0.2f)
        simulation.sensors.shakeTriggered = true
        simulation.stepFor(LavaSimulation.RECOLOR_SECONDS)
        assertEquals(8, simulation.blobs.size)
        assertTrue(simulation.blobs.all { it.color == Color.Green })
    }

    @Test
    fun `blobs are pushed out of an obstacle`() {
        val obstacle = Rect(400f, 900f, 700f, 1200f)
        val simulation = simulation(LavaSimulationConfig(obstacles = listOf(obstacle)), blobs = 1)
        simulation.step(frame)
        simulation.blobs[0].apply { x = 500f; y = 1000f }
        simulation.stepFor(0.5f)
        val blob = simulation.blobs[0]
        assertFalse(blob.x in obstacle.left..obstacle.right && blob.y in obstacle.top..obstacle.bottom)
    }

    @Test
    fun `restarting the loop forgets the previous finger position`() {
        val simulation = simulation(LavaSimulationConfig(gravityMode = LavaGravity.ZERO_GRAVITY), blobs = 1)
        simulation.step(frame)
        simulation.blobs[0].apply { x = 540f; y = 200f; vx = 0f; vy = 0f }
        simulation.touch.apply { touchX = 100f; touchY = 900f; isPressed = true }
        simulation.step(frame)
        // While the app was in the background the finger landed far away; that jump is not a swipe
        simulation.onLoopStarted()
        simulation.touch.touchX = 1000f
        simulation.step(frame)
        assertTrue(abs(simulation.blobs[0].vx) < 30f)
    }

    @Test
    fun `particles fill the lamp and can be removed`() {
        val simulation = simulation()
        simulation.populateParticles(20, 1080, 2160)
        assertEquals(20, simulation.particles.size)
        assertTrue(simulation.particles.all { it.x in 0f..1080f && it.y in 0f..2160f })
        simulation.populateParticles(20, 0, 0)
        assertEquals(0, simulation.particles.size)
    }
}
