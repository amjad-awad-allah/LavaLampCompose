package io.github.amjad_awad_allah.lavalamp

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.PowerManager
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30, 34])
class LavaLampTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** Robolectric cannot compile the shader. */
    private val noShader = LavaAppearance(shader = LavaShaderConfig(enabled = false))

    private fun pixels(): List<Int> {
        val view = rule.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return pixels.toList()
    }

    private fun frames(count: Int) = repeat(count) { rule.mainClock.advanceTimeByFrame() }

    @Test
    fun `a paused lamp shows a picture and requests no frames`() {
        val state = LavaLampState(initiallyPaused = true)
        rule.setContent { LavaLamp(Modifier.size(300.dp), appearance = noShader, state = state) }
        // Would time out if the lamp kept waiting for frames
        rule.waitForIdle()
        assertTrue("blank", pixels().toSet().size > 20)
    }

    @Test
    fun `it stops when paused and goes on from there`() {
        val state = LavaLampState()
        rule.mainClock.autoAdvance = false
        rule.setContent { LavaLamp(Modifier.size(300.dp), appearance = noShader, state = state) }
        frames(30)
        val moving = pixels()
        frames(10)
        assertFalse(moving == pixels())

        rule.runOnUiThread { state.pause() }
        frames(3)
        val still = pixels()
        frames(60)
        assertEquals(still, pixels())

        rule.runOnUiThread { state.resume() }
        frames(2)
        val changed = still.zip(pixels()).count { (a, b) -> a != b } / still.size.toFloat()
        frames(60)
        val later = still.zip(pixels()).count { (a, b) -> a != b } / still.size.toFloat()
        assertTrue("jumped: $changed, later $later", changed < later)
        assertFalse(still == pixels())
    }

    @Test
    fun `a paused lamp follows a change of colors`() {
        var colors by mutableStateOf(LavaLampColors(listOf(Color.Red), Color.Black))
        rule.setContent { LavaLamp(Modifier.size(300.dp), appearance = noShader, colors = colors, state = rememberLavaLampState(initiallyPaused = true)) }
        rule.waitForIdle()
        colors = LavaLampColors(listOf(Color.Green), Color.White)
        rule.waitForIdle()
        val visible = pixels()
        assertTrue(visible.none { android.graphics.Color.red(it) > 200 && android.graphics.Color.green(it) < 60 })
        assertTrue(visible.any { android.graphics.Color.green(it) > 200 && android.graphics.Color.red(it) < 60 })
    }

    @Test
    @Suppress("DEPRECATION")
    fun `the parameters of 2x still work, and shared ones choose the new function`() {
        val paused = LavaLampState(initiallyPaused = true)
        rule.setContent {
            Column {
                LavaLamp(
                    Modifier.size(100.dp), 6, 1.2f, 0.8f, 0.7f,
                    pulseSpeed = 1f, shaderConfig = LavaShaderConfig(enabled = false), audioInfluence = 0.5f,
                    audioFrequencyBands = listOf(0.4f), enableParticles = true, particleCount = 10,
                    enableColorMixing = true, state = paused
                )
                // Would not compile if the two functions were ambiguous
                LavaLamp(Modifier.size(100.dp), blobCount = 4, quality = LavaQuality.LOW, state = paused)
            }
        }
        rule.waitForIdle()
        assertTrue("blank", pixels().toSet().size > 20)
    }

    @Test
    fun `blobs grow with the screen density`() {
        fun litPixels(density: Float): Double {
            // Sizes and places are random, so it takes many lamps for a steady average
            val counts = List(40) {
                val state = LavaLampState(initiallyPaused = true)
                content = {
                    CompositionLocalProvider(LocalDensity provides Density(density)) {
                        key(it, density) {
                            LavaLamp(Modifier.size((300 / density).dp), 1, quality = LavaQuality.LOW, state = state, colors = LavaLampColors(listOf(Color.Red), Color.Black))
                        }
                    }
                }
                rule.waitForIdle()
                pixels().count { android.graphics.Color.red(it) > 100 && android.graphics.Color.green(it) < 60 }.toDouble()
            }
            return counts.average()
        }
        rule.setContent { content() }
        // Twice the density means twice the size in pixels, and four times the area
        val ratio = litPixels(1f) / litPixels(0.5f)
        assertTrue("$ratio", ratio in 2.2..7.0)
    }

    private var content by mutableStateOf<@Composable () -> Unit>({})

    @Test
    fun `battery saver mode is noticed while the lamp runs`() {
        lateinit var governor: LavaQualityGovernor
        val power = rule.activity.getSystemService(PowerManager::class.java)
        rule.setContent { governor = rememberLavaQualityGovernor(isActive = true) }
        rule.runOnIdle { assertEquals(LavaQuality.HIGH, governor.level) }
        shadowOf(power).setIsPowerSaveMode(true)
        rule.activity.sendBroadcast(android.content.Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        shadowOf(Looper.getMainLooper()).idle()
        rule.runOnIdle { assertEquals(LavaQuality.LOW, governor.level) }
    }

    @Test
    fun `lamps that come later know the battery saver mode too, and the last one cleans up`() {
        val receivers = { shadowOf(rule.activity.application).registeredReceivers.count { it.intentFilter.hasAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) } }
        val before = receivers()
        shadowOf(rule.activity.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(true)
        var count by mutableStateOf(1)
        val governors = mutableSetOf<LavaQualityGovernor>()
        rule.setContent { repeat(count) { governors += rememberLavaQualityGovernor(isActive = true) } }
        rule.waitForIdle()
        count = 5
        rule.runOnIdle {
            assertEquals(5, governors.size)
            assertTrue(governors.all { it.level == LavaQuality.LOW })
            assertEquals(before + 1, receivers())
        }
        count = 0
        rule.runOnIdle { assertEquals(before, receivers()) }
    }

    @Test
    fun `rendering at half size fills the same space`() {
        rule.setContent {
            Box(Modifier.size(101.dp)) {
                Box(Modifier.size(101.dp).renderAt(0.5f)) { androidx.compose.foundation.Canvas(Modifier.size(101.dp)) { drawRect(Color.Red) } }
            }
        }
        rule.waitForIdle()
        val red = pixels().count { it == android.graphics.Color.RED }
        val side = with(rule.density) { 101.dp.roundToPx() }
        assertEquals((side * side).toFloat(), red.toFloat(), side * 4f)
    }
}
