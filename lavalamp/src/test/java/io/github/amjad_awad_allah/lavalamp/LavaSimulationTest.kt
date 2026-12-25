package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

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
    fun `recoloring keeps the blobs where they are`() {
        val simulation = simulation()
        simulation.stepFor(0.5f)
        val before = simulation.blobs.map { it.id to it.y }
        simulation.recolorBlobs(listOf(Color.Green))
        assertEquals(before, simulation.blobs.map { it.id to it.y })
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
