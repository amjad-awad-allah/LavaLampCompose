package io.github.amjad_awad_allah.lavalamp

import android.view.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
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
            chamber = LavaChamber(1080f, 2160f)
            populateBlobs(blobs, listOf(Color.Red, Color.Blue))
        }

    private fun LavaSimulation.stepFor(seconds: Float) = repeat((seconds / frame).toInt()) { step(frame) }

    @Test
    fun `blobs wait for a measured container before they are placed`() {
        val simulation = LavaSimulation()
        simulation.populateBlobs(3, listOf(Color.Red))
        simulation.step(frame)
        assertTrue(simulation.blobs.all { it.x == -1f && it.y == -1f })

        simulation.chamber = LavaChamber(1080f, 2160f)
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
        val card = simulation().apply { chamber = LavaChamber(900f, 500f) }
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
    fun `every shake splits the blob again after its parts have melted together`() {
        repeat(20) {
            val simulation = simulation(blobs = 1)
            simulation.step(frame)
            val radius = simulation.blobs.single().baseRadius
            repeat(4) { round ->
                simulation.sensors.shakeTriggered = true
                simulation.stepFor(0.5f)
                assertEquals("round $round", 2, simulation.blobs.size)
                simulation.stepFor(12f) // Rarely takes almost ten
                assertEquals("round $round", radius, simulation.blobs.single().baseRadius, 0.01f)
            }
        }
    }

    @Test
    fun `shaking on and on keeps the number of blobs bounded and brings all of them back`() {
        repeat(10) {
            val simulation = simulation(blobs = 6)
            simulation.step(frame)
            val radii = simulation.blobs.map { it.baseRadius }.sorted()
            repeat(20) {
                simulation.sensors.shakeTriggered = true
                simulation.stepFor(0.2f)
            }
            assertTrue("${simulation.blobs.size}", simulation.blobs.size in 12..24)
            simulation.stepFor(20f)
            assertEquals(radii.size, simulation.blobs.size)
            simulation.blobs.map { it.baseRadius }.sorted().zip(radii).forEach { (now, before) -> assertEquals(before, now, 0.01f) }
        }
    }

    @Test
    fun `radius never jumps when parts melt together`() {
        val simulation = simulation(blobs = 1)
        simulation.step(frame)
        simulation.sensors.shakeTriggered = true
        simulation.step(frame)
        var before = simulation.blobs.maxOf { it.baseRadius }
        repeat(600) {
            simulation.step(frame)
            val now = simulation.blobs.maxOf { it.baseRadius }
            assertTrue(abs(now - before) < 5f)
            before = now
        }
    }

    @Test
    fun `liquid pinched off while the parts are apart is not created anew`() {
        val simulation = simulation(blobs = 1)
        simulation.step(frame)
        val radius = simulation.blobs.single().baseRadius
        simulation.sensors.shakeTriggered = true
        simulation.step(frame)
        simulation.blobs[0].baseRadius *= 0.5f
        simulation.stepFor(10f)
        assertTrue(simulation.blobs.single().baseRadius < radius * 0.9f)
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
        simulation.populateParticles(20, LavaChamber(1080f, 2160f))
        assertEquals(20, simulation.particles.size)
        assertTrue(simulation.particles.all { it.x in 0f..1080f && it.y in 0f..2160f })
        simulation.populateParticles(20, LavaChamber(0f, 0f))
        assertEquals(0, simulation.particles.size)
    }

    @Test
    fun `positions from outside are pixels on every screen density`() {
        for (density in listOf(1f, 2.625f, 3f, 4f)) {
            val simulation = simulation()
            // The same 400 x 800 dp on every screen
            simulation.chamber = LavaChamber.ofPixels((400 * density).toInt(), (800 * density).toInt(), density)
            assertEquals("density $density", 1200f, simulation.chamber.width, 1f)
            simulation.populateBlobs(0, listOf(Color.Red))
            simulation.addBlob(Offset(100f, 200f) * density, null)
            assertEquals(300f, simulation.blobs.single().x, 0.1f)
            assertEquals(600f, simulation.blobs.single().y, 0.1f)

            // An obstacle on top of the blob pushes it out
            val obstacle = Rect(Offset(90f, 100f) * density, Size(300f, 300f) * density)
            simulation.config = simulation.config.copy(obstacles = listOf(obstacle))
            repeat(120) { simulation.step(1f / 60f) }
            assertTrue("density $density", simulation.blobs.single().x < 270f)
        }
    }

    @Test
    fun `a finger is where the user sees it`() {
        val simulation = simulation()
        simulation.chamber = LavaChamber.ofPixels(600, 1200, 1.5f)
        simulation.populateBlobs(0, listOf(Color.Red))
        simulation.addBlob(Offset(300f, 600f), null)
        simulation.touch.touchX = 300f
        simulation.touch.touchY = 600f
        simulation.touch.isPressed = true
        repeat(60) { simulation.step(1f / 60f) }
        val nearest = simulation.blobs.minOf { hypot(it.x - 600f, it.y - 1200f) }
        assertTrue("$nearest", nearest < 60f)
    }
}
