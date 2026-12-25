package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LavaLampStateTest {
    private val state = LavaLampState()
    private val simulation = LavaSimulation().apply {
        chamber = LavaChamber(1080f, 2160f)
        populateBlobs(4, listOf(Color.Red, Color.Blue))
        step(1f / 60f)
    }

    private fun step() {
        state.deliverTo(simulation)
        simulation.step(1f / 60f)
    }

    @Test
    fun `an added blob appears where asked with the next step`() {
        state.addBlob(Offset(300f, 700f), Color.Green)
        assertEquals(4, simulation.blobs.size)
        step()
        val blob = simulation.blobs.last()
        assertEquals(Color.Green, blob.color)
        assertEquals(300f, blob.x, 10f)
        assertEquals(700f, blob.y, 10f)
    }

    @Test
    fun `without a color the next one of the lamp is used`() {
        state.addBlob(Offset(300f, 700f))
        step()
        assertEquals(Color.Red, simulation.blobs.last().color)
    }

    @Test
    fun `the number of blobs is limited`() {
        repeat(3) {
            repeat(50) { state.addBlob(Offset(500f, 500f)) }
            step()
        }
        assertEquals(LavaLampState.MAX_BLOBS, simulation.blobs.size)
    }

    @Test
    fun `shaking splits blobs`() {
        state.shake()
        step()
        assertTrue(simulation.blobs.size > 4)
    }

    @Test
    fun `reset returns to the first number of blobs and the current colors`() {
        repeat(5) { state.addBlob(Offset(500f, 500f)) }
        step()
        simulation.recolorBlobs(listOf(Color.Green))
        state.shake()
        state.reset()
        step()
        assertEquals(4, simulation.blobs.size)
        assertTrue(simulation.blobs.all { it.color == Color.Green })
    }

    @Test
    fun `a paused picture shows new blobs and colors without moving`() {
        simulation.recolorBlobs(listOf(Color.Green))
        val before = simulation.blobs.map { it.x to it.y }
        simulation.settleStill()
        assertTrue(simulation.blobs.all { it.color == Color.Green })
        assertEquals(before, simulation.blobs.map { it.x to it.y })

        simulation.populateBlobs(3, listOf(Color.Red))
        simulation.settleStill()
        assertTrue(simulation.blobs.none { it.x == -1f })
    }
}
