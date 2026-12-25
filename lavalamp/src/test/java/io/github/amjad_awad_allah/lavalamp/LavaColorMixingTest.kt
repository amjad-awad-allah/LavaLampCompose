package io.github.amjad_awad_allah.lavalamp

import android.os.Looper
import androidx.compose.ui.graphics.Color
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Mixing converts colors with Android's own functions, which the plain unit tests do not have. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LavaColorMixingTest {
    private val frame = 1f / 60f

    /**
     * The simulation writes to Compose state, which posts a message to the main thread. Robolectric would throw it away
     * after the test, and Compose would wait for it in the tests of all later classes, until they time out.
     */
    @After
    fun finishMainThread() = shadowOf(Looper.getMainLooper()).idle()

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
