package io.github.amjad_awad_allah.lavalamp

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Mixing converts colors with Android's own functions, which the plain unit tests do not have. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LavaColorMixingTest {
    private val frame = 1f / 60f

    @Test
    fun `recoloring to the current colors does not hold up mixing`() {
        val colors = listOf(Color.Red, Color.Blue)
        val simulation = LavaSimulation(LavaSimulationConfig(colorMixing = true)).apply {
            chamber = LavaChamber(1080f, 2160f)
            populateBlobs(2, colors)
            recolorBlobs(colors)
            step(frame)
        }
        simulation.blobs.forEachIndexed { i, blob -> blob.x = 500f + 20f * i; blob.y = 1000f }
        simulation.step(frame)
        assertNotEquals(Color.Red, simulation.blobs[0].color)
    }
}
