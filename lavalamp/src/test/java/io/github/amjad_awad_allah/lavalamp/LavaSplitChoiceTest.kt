package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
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
class LavaSplitChoiceTest {
    @get:Rule
    val rule = createComposeRule()

    private var choice by mutableStateOf<LavaSplitSide?>(null)
    private val calls = mutableListOf<LavaSplitSide>()

    private fun show(isAccepted: Boolean = true, direction: LayoutDirection = LayoutDirection.Ltr) = rule.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            LavaSplitChoice(
                choice = choice,
                onChoose = {
                    calls += it
                    if (isAccepted) choice = it
                },
                modifier = Modifier.size(300.dp, 200.dp).testTag("choice"),
                start = { BasicText("Answer") },
                end = { BasicText("Decline") }
            )
        }
    }

    /** Drags over a part of the width in small steps, and lets go. */
    private fun drag(from: Float, by: Float) {
        rule.onNodeWithTag("choice").performTouchInput {
            down(Offset(width * from, centerY))
            repeat(20) { moveBy(Offset(width * by / 20, 0f)) }
            up()
        }
        rule.waitForIdle()
    }

    @Test
    fun `dragging a side into the other one chooses it once`() {
        show()
        drag(0.2f, 0.6f)
        assertEquals(listOf(LavaSplitSide.START), calls)
        rule.onNodeWithText("Answer").assertIsNotEnabled()
        rule.onNodeWithText("Decline").assertDoesNotExist()
        drag(0.8f, -0.6f) // Nothing left to choose
        assertEquals(1, calls.size)

        choice = null
        rule.waitForIdle()
        drag(0.8f, -0.6f)
        assertEquals(LavaSplitSide.END, choice)
    }

    @Test
    fun `short drags, wrong ones, and taps choose nothing`() {
        show()
        drag(0.2f, 0.15f)
        drag(0.45f, -0.4f)
        drag(0.55f, 0.4f)
        rule.onNodeWithTag("choice").performTouchInput { click(Offset(width * 0.2f, centerY)) }
        rule.waitForIdle()
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `a refused choice is asked again`() {
        show(isAccepted = false)
        drag(0.2f, 0.6f)
        drag(0.2f, 0.6f)
        assertEquals(listOf(LavaSplitSide.START, LavaSplitSide.START), calls)
    }

    @Test
    fun `the start side is on the right in right-to-left layouts`() {
        show(direction = LayoutDirection.Rtl)
        drag(0.8f, -0.6f)
        assertEquals(LavaSplitSide.START, choice)
    }

    @Test
    fun `both sides are buttons for keyboards and accessibility services`() {
        show()
        rule.onNodeWithText("Answer").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        rule.onNodeWithText("Answer").performSemanticsAction(SemanticsActions.OnClick)
        rule.runOnIdle { assertEquals(LavaSplitSide.START, choice) }
        choice = null
        rule.waitForIdle()
        rule.onNodeWithText("Decline").requestFocus()
        rule.onNodeWithText("Decline").performKeyInput { pressKey(Key.Enter) }
        rule.runOnIdle { assertEquals(LavaSplitSide.END, choice) }
    }

    @Test
    fun `default colors are legible`() {
        val colors = LavaSplitChoiceDefaults.colors()
        colors.start.forEach { assertTrue(contrast(it, colors.startContent) >= 4.5f) }
        colors.end.forEach { assertTrue(contrast(it, colors.endContent) >= 4.5f) }
    }
}
