package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 34])
class LavaFloatingMenuTest {
    @get:Rule
    val rule = createComposeRule()

    private var isOpen by mutableStateOf(false)
    private val chosen = mutableListOf<Int>()
    private var clicksBehind = 0

    private fun show() = rule.setContent {
        Box(Modifier.fillMaxSize().clickable { clicksBehind++ }) {
            LavaFloatingMenu(
                isExpanded = isOpen,
                onExpandedChange = { isOpen = it },
                itemCount = 3,
                onItemClick = { chosen += it },
                modifier = Modifier.align(Alignment.BottomEnd).testTag("menu"),
                item = { index, _ -> BasicText("Item $index") }
            ) { BasicText("Menu") }
        }
    }

    @Test
    fun `opens, chooses, and closes`() {
        show()
        rule.onNodeWithText("Item 0").assertDoesNotExist()
        rule.onNodeWithText("Menu").performClick()
        for (index in 0..2) rule.onNodeWithText("Item $index").assertIsDisplayed()
        rule.onNodeWithText("Item 2").performClick()
        rule.runOnIdle {
            assertEquals(listOf(2), chosen)
            assertFalse(isOpen)
        }
        rule.onNodeWithText("Item 2").assertDoesNotExist()
        assertEquals(0, clicksBehind)
    }

    @Test
    fun `the items stand above each other, starting at the button`() {
        isOpen = true
        show()
        val tops = List(3) { rule.onNodeWithText("Item $it").fetchSemanticsNode().boundsInRoot.top }
        val menu = rule.onNodeWithText("Menu").fetchSemanticsNode().boundsInRoot.top
        assertTrue("$tops above $menu", menu > tops[0] && tops[0] > tops[1] && tops[1] > tops[2])
    }

    @Test
    fun `the space of a closed menu lets touches through`() {
        show()
        rule.onNodeWithTag("menu", useUnmergedTree = true).performTouchInput { click(Offset(centerX, 20f)) }
        rule.runOnIdle { assertEquals(1, clicksBehind) }
    }

    @Test
    fun `tells accessibility services what it does, and closes with Escape`() {
        show()
        val menu = rule.onNodeWithText("Menu")
        menu.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        menu.performSemanticsAction(SemanticsActions.Expand)
        rule.runOnIdle { assertTrue(isOpen) }
        menu.requestFocus()
        menu.performKeyInput { pressKey(Key.Escape) }
        rule.runOnIdle { assertFalse(isOpen) }
        isOpen = true
        rule.waitForIdle()
        menu.performSemanticsAction(SemanticsActions.Collapse)
        rule.runOnIdle { assertFalse(isOpen) }
    }
}
