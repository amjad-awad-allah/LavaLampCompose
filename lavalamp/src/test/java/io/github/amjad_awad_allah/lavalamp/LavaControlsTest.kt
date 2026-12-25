package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 34])
class LavaControlsTest {
    @get:Rule
    val rule = createComposeRule()

    private val control get() = rule.onNodeWithTag("control")

    // Switch

    @Test
    fun `the switch reacts to touch, keyboard, and accessibility services`() {
        var isOn by mutableStateOf(false)
        rule.setContent { LavaSwitch(isOn, { isOn = it }, Modifier.testTag("control")) }
        control.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        control.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        control.assertIsOff().performClick().assertIsOn()
        control.requestFocus()
        control.performKeyInput { pressKey(Key.Enter) }
        control.assertIsOff().performSemanticsAction(SemanticsActions.OnClick)
        control.assertIsOn()
    }

    @Test
    fun `the switch stays where it is if the change is refused`() {
        rule.setContent { LavaSwitch(false, {}, Modifier.testTag("control")) }
        control.performClick().assertIsOff()
    }

    @Test
    fun `the switch leaves clicks to a row around it`() {
        rule.setContent { LavaSwitch(true, null, Modifier.testTag("control")) }
        control.assertHasNoClickAction().assertHeightIsEqualTo(32.dp)
    }

    @Test
    fun `a disabled switch does nothing`() {
        var changes = 0
        rule.setContent { LavaSwitch(true, { changes++ }, Modifier.testTag("control"), enabled = false) }
        control.assertIsNotEnabled().performClick()
        rule.runOnIdle { assertEquals(0, changes) }
    }

    // Slider

    private var value by mutableFloatStateOf(0f)
    private var finished = 0

    private fun slider(
        range: ClosedFloatingPointRange<Float> = 0f..1f,
        steps: Int = 0,
        enabled: Boolean = true,
        direction: LayoutDirection = LayoutDirection.Ltr
    ) = rule.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            LavaSlider(
                value = value,
                onValueChange = { value = it },
                modifier = Modifier.testTag("control").width(236.dp), // 200 dp between both ends
                enabled = enabled,
                valueRange = range,
                steps = steps,
                onValueChangeFinished = { finished++ }
            )
        }
    }

    @Test
    fun `the slider jumps to a tap and reports the end once`() {
        slider()
        control.performTouchInput { click(Offset(18.dp.toPx() + 50.dp.toPx(), centerY)) }
        rule.runOnIdle {
            assertEquals(0.25f, value, 0.01f)
            assertEquals(1, finished)
        }
    }

    @Test
    fun `the slider follows a drag up to its ends`() {
        slider(10f..30f)
        control.performTouchInput { down(center); repeat(10) { moveBy(Offset(5.dp.toPx(), 0f)) } }
        rule.runOnIdle {
            assertEquals(25f, value, 0.3f)
            assertEquals(0, finished)
        }
        control.performTouchInput { moveBy(Offset(500.dp.toPx(), 0f)); up() }
        rule.runOnIdle {
            assertEquals(30f, value, 0f)
            assertEquals(1, finished)
        }
    }

    @Test
    fun `the slider only takes the values of its steps`() {
        slider(0f..10f, steps = 4)
        control.performTouchInput { click(Offset(18.dp.toPx() + 95.dp.toPx(), centerY)) }
        rule.runOnIdle { assertEquals(4f, value, 0.001f) }
        control.assertRangeInfoEquals(ProgressBarRangeInfo(4f, 0f..10f, 4))
    }

    @Test
    fun `the slider is mirrored from right to left`() {
        slider(direction = LayoutDirection.Rtl)
        control.performTouchInput { click(Offset(18.dp.toPx() + 50.dp.toPx(), centerY)) }
        rule.runOnIdle { assertEquals(0.75f, value, 0.01f) }
        control.requestFocus()
        control.performKeyInput { pressKey(Key.DirectionRight) }
        rule.runOnIdle { assertEquals(0.7f, value, 0.01f) }
    }

    @Test
    fun `the slider works with a keyboard and accessibility services`() {
        slider(0f..100f)
        control.requestFocus()
        control.performKeyInput { pressKey(Key.DirectionRight); pressKey(Key.DirectionUp); pressKey(Key.DirectionLeft) }
        rule.runOnIdle { assertEquals(5f, value, 0.01f) }
        control.performKeyInput { pressKey(Key.MoveEnd) }
        rule.runOnIdle { assertEquals(100f, value, 0f) }
        control.performSemanticsAction(SemanticsActions.SetProgress) { it(40f) }
        rule.runOnIdle { assertEquals(40f, value, 0.01f) }
    }

    @Test
    fun `scrolling a page over a slider does not change it`() {
        var offset = 0
        rule.setContent {
            val scroll = rememberScrollState()
            offset = scroll.value
            Column(Modifier.size(300.dp, 200.dp).verticalScroll(scroll)) {
                Box(Modifier.size(100.dp))
                LavaSlider(value, { value = it }, Modifier.testTag("control"))
                Box(Modifier.size(600.dp))
            }
        }
        control.performTouchInput { swipeUp(startY = centerY, endY = centerY - 80.dp.toPx()) }
        rule.runOnIdle {
            assertEquals(0f, value, 0f)
            assertTrue(offset > 0)
        }
    }

    @Test
    fun `a disabled slider does nothing, and clamps what it is given`() {
        value = 7f
        slider(enabled = false)
        control.assertIsNotEnabled().assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))
        control.performTouchInput { click() }
        rule.runOnIdle { assertEquals(7f, value, 0f) }
        value = Float.NaN
        control.assertRangeInfoEquals(ProgressBarRangeInfo(0f, 0f..1f))
    }

    // Navigation bar

    @Test
    fun `the navigation bar selects the clicked tab and hands out legible colors`() {
        var tab by mutableIntStateOf(0)
        val colors = LavaNavigationBarDefaults.colors()
        val handedOut = mutableMapOf<Int, Color>()
        rule.setContent {
            LavaNavigationBar(tab, 3, { tab = it }, colors = colors) { index, color ->
                handedOut[index] = color
                BasicText("Tab $index")
            }
        }
        rule.onNodeWithText("Tab 0").assertIsSelected()
        rule.onNodeWithText("Tab 2").performClick().assertIsSelected()
        rule.onNodeWithText("Tab 2").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        rule.runOnIdle { assertEquals(listOf(colors.content, colors.content, colors.selectedContent), List(3) { handedOut[it] }) }
    }

    @Test
    fun `an item takes its selected color when the liquid arrives, not before`() {
        var tab by mutableIntStateOf(0)
        val colors = LavaNavigationBarDefaults.colors()
        var last = Color.Unspecified
        rule.mainClock.autoAdvance = false
        rule.setContent {
            LavaNavigationBar(tab, 4, { tab = it }, colors = colors) { index, color ->
                if (index == 3) last = color
                BasicText("Tab $index")
            }
        }
        tab = 3
        Snapshot.sendApplyNotifications()
        repeat(3) { rule.mainClock.advanceTimeByFrame() }
        assertEquals(colors.content, last)
        rule.mainClock.advanceTimeBy(2000)
        assertEquals(colors.selectedContent, last)
        // State changes that are still waiting at the end would keep Compose busy in the tests after this one
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    @Test
    fun `colors of the navigation bar are legible on any palette`() {
        for (style in LavaLampStyle.entries) for (container in listOf(Color.White, Color(0xFF1B1B2B), Color(0xFFD0BCFF))) {
            val colors = LavaNavigationBarDefaults.colors(style.colors, container)
            assertTrue(contrast(colors.content, container) >= 4.5f)
            colors.blobs.forEach { assertTrue("$style", contrast(colors.selectedContent, it) >= 4.5f) }
        }
    }

    @Test
    fun `controls at rest request no frames`() {
        var isOn by mutableStateOf(false)
        rule.setContent {
            Column {
                LavaSwitch(isOn, { isOn = it }, Modifier.testTag("control"))
                LavaSlider(value, { value = it })
                LavaNavigationBar(0, 3, {}) { index, _ -> BasicText("Tab $index") }
            }
        }
        control.performClick()
        // Only returns once nothing waits for another frame, and would time out otherwise
        rule.waitForIdle()
        value = 0.8f
        rule.waitForIdle()
        control.assertIsOn()
    }
}
