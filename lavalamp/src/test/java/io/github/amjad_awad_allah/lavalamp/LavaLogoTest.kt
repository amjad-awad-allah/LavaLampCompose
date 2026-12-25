package io.github.amjad_awad_allah.lavalamp

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30], qualifiers = "w200dp-h200dp-mdpi")
class LavaLogoTest {
    @get:Rule
    val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    /** Covers the left or the right half. */
    private class Half(val isLeft: Boolean) : Painter() {
        override val intrinsicSize = Size(10f, 10f)
        override fun DrawScope.onDraw() =
            drawRect(Color.Black, topLeft = if (isLeft) androidx.compose.ui.geometry.Offset.Zero else center.copy(y = 0f), size = Size(size.width / 2f, size.height))
    }

    private fun pixel(x: Int, y: Int): Int {
        val view = rule.activity.findViewById<android.view.View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(android.graphics.Canvas(bitmap)) }
        return bitmap.getPixel(x, y)
    }

    @Test
    fun `the finished shape has the outline of the picture, and follows a new one`() {
        rule.mainClock.autoAdvance = false
        var painter by mutableStateOf(Half(isLeft = true))
        rule.setContent {
            Box(Modifier.background(Color.White)) { LavaLogo(painter, "Half", isFormed = true, modifier = Modifier.size(100.dp)) }
        }
        rule.mainClock.advanceTimeBy(100)
        assertNotEquals(android.graphics.Color.WHITE, pixel(25, 50))
        assertEquals(android.graphics.Color.WHITE, pixel(75, 50))

        painter = Half(isLeft = false)
        // The plan of the new shape is made in the background
        rule.waitUntil(5000) {
            rule.mainClock.advanceTimeBy(100)
            pixel(25, 2) == android.graphics.Color.WHITE && pixel(75, 2) != android.graphics.Color.WHITE &&
                pixel(48, 98) == android.graphics.Color.WHITE && pixel(97, 98) != android.graphics.Color.WHITE
        }
    }

    @Test
    fun `a new painter with the same picture melts nothing`() {
        rule.mainClock.autoAdvance = false
        var painter by mutableStateOf(Half(isLeft = true))
        rule.setContent {
            Box(Modifier.background(Color.White)) { LavaLogo(painter, "Half", isFormed = true, modifier = Modifier.size(100.dp)) }
        }
        repeat(20) {
            rule.mainClock.advanceTimeBy(50)
            Thread.sleep(10) // For the plan
        }
        painter = Half(isLeft = true)
        repeat(20) {
            rule.mainClock.advanceTimeBy(50)
            Thread.sleep(10)
            assertEquals(android.graphics.Color.WHITE, pixel(75, 50))
            assertNotEquals(android.graphics.Color.WHITE, pixel(2, 98))
        }
    }

    @Test
    fun `screen readers find an image`() {
        rule.mainClock.autoAdvance = false
        rule.setContent { LavaLogo(Half(isLeft = true), "Half", isFormed = false) }
        rule.onNodeWithContentDescription("Half").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Image))
    }

    @Test
    fun `rejects too many blobs`() {
        rule.mainClock.autoAdvance = false
        assertThrows(IllegalArgumentException::class.java) {
            rule.setContent { LavaLogo(Half(isLeft = true), null, isFormed = false, blobCount = 41) }
        }
    }
}
