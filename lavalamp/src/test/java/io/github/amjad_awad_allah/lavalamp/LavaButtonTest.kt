package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 34])
class LavaButtonTest {
    @get:Rule
    val rule = createComposeRule()

    private val button get() = rule.onNodeWithTag("button")

    @Test
    fun `is a button that is large enough to touch`() {
        rule.setContent { LavaButton(onClick = {}, Modifier.testTag("button")) { Box(Modifier.size(4.dp)) } }
        button.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        button.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `reacts to touch, keyboard, and accessibility services`() {
        var clicks by mutableIntStateOf(0)
        rule.setContent { LavaButton(onClick = { clicks++ }, Modifier.testTag("button")) {} }
        button.performClick()
        rule.runOnIdle { assertEquals(1, clicks) }
        button.requestFocus()
        button.performKeyInput { pressKey(Key.Enter) }
        rule.runOnIdle { assertEquals(2, clicks) }
        button.performSemanticsAction(SemanticsActions.OnClick)
        rule.runOnIdle { assertEquals(3, clicks) }
    }

    @Test
    fun `does nothing when disabled`() {
        var isClicked by mutableStateOf(false)
        rule.setContent { LavaButton(onClick = { isClicked = true }, Modifier.testTag("button"), enabled = false) {} }
        button.assertIsNotEnabled().performClick()
        rule.runOnIdle { assertEquals(false, isClicked) }
    }

    @Test
    fun `resting buttons request no frames`() {
        rule.setContent { Column { repeat(20) { LavaButton(onClick = {}, Modifier.testTag("button$it")) {} } } }
        rule.onNodeWithTag("button3").performClick()
        // Only returns once no button waits for another frame, and would time out otherwise
        rule.waitForIdle()
        val idleSince = rule.mainClock.currentTime
        rule.waitForIdle()
        assertEquals(idleSince, rule.mainClock.currentTime)
    }

    @Test
    fun `derived colors are legible on any palette`() {
        val palettes = LavaLampStyle.entries.map { it.colors } + listOf(
            listOf(Color.White), listOf(Color.Black), listOf(Color.Yellow, Color.Blue), listOf(Color.Gray)
        )
        for (palette in palettes) {
            val colors = LavaButtonDefaults.colors(palette)
            for (color in colors.blobs + colors.container) assertTrue("$palette", contrast(color, colors.content) >= 4.5f)
        }
    }
}
