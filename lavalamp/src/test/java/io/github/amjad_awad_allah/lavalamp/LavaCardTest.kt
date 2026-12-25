package io.github.amjad_awad_allah.lavalamp

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30, 34])
class LavaCardTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `is as large as its content and padding`() {
        rule.setContent {
            Column { LavaCard(Modifier.testTag("card"), quality = noShader, reducedMotion = true) { Box(Modifier.size(100.dp, 60.dp)) } }
        }
        rule.onNodeWithTag("card").assertWidthIsEqualTo(140.dp).assertHeightIsEqualTo(100.dp)
    }

    @Test
    fun `with reduced motion it requests no frames`() {
        rule.setContent { LavaCard(quality = noShader, reducedMotion = true) { Spacer(Modifier.size(80.dp)) } }
        rule.waitForIdle() // Would time out otherwise
    }

    @Test
    fun `it moves on the screen and rests while scrolled off`() {
        val scroll = ScrollState(0)
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Column(Modifier.verticalScroll(scroll)) {
                LavaCard(Modifier.fillMaxWidth().height(200.dp), quality = noShader) {}
                Spacer(Modifier.height(4000.dp))
            }
        }
        assertTrue("still on screen", isMoving())

        rule.runOnUiThread { scroll.dispatchRawDelta(3000f) }
        frames(5)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle() // Would time out if the card kept waiting for frames
        rule.mainClock.autoAdvance = false

        rule.runOnUiThread { scroll.dispatchRawDelta(-3000f) }
        assertTrue("still after returning", isMoving())
    }

    /** Robolectric cannot compile the shader, which this level does without. */
    private val noShader = LavaQuality.LOW

    private fun frames(count: Int) = repeat(count) { rule.mainClock.advanceTimeByFrame() }

    private fun isMoving(): Boolean {
        frames(5)
        val before = pixels()
        frames(30)
        return !before.contentEquals(pixels())
    }

    private fun pixels(): IntArray {
        val view = rule.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        return IntArray(bitmap.width * bitmap.height).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }
    }

    @Test
    fun `derived colors are legible on any palette`() {
        val palettes = LavaLampStyle.entries.map { it.colors } + listOf(listOf(Color.White), listOf(Color.Black), listOf(Color.Yellow, Color.Blue))
        for (palette in palettes) {
            val colors = LavaCardDefaults.colors(palette)
            for (color in colors.blobs + colors.container) assertTrue("$palette", contrast(color, colors.content) >= 4.5f)
        }
    }
}
