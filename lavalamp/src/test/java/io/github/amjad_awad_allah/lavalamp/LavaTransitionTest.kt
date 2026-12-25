package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 34])
class LavaTransitionTest {
    @get:Rule
    val rule = createComposeRule()

    private var screen by mutableStateOf("A")
    private val visits = mutableListOf<String>()
    private val clicks = mutableListOf<String>()

    private fun start(isCalm: Boolean = false) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            LavaTransition(screen, Modifier.testTag("transition").size(200.dp, 400.dp), reducedMotion = isCalm) { current ->
                DisposableEffect(Unit) {
                    visits += "+$current"
                    onDispose { visits += "-$current" }
                }
                Box(Modifier.fillMaxSize().clickable { clicks += current }) { BasicText(current) }
            }
        }
        rule.mainClock.advanceTimeByFrame()
    }

    /** Compose only hears of a change once the main thread is idle, which a stopped clock does not wait for. */
    private fun set(write: () -> Unit) {
        write()
        Snapshot.sendApplyNotifications()
    }

    private fun change(to: String, waitMillis: Long) {
        set { screen = to }
        rule.mainClock.advanceTimeBy(waitMillis)
    }

    @Test
    fun `the first content appears at once and fills the given size`() {
        start()
        rule.onNodeWithText("A").assertExists()
        rule.onNodeWithTag("transition").assertWidthIsEqualTo(200.dp).assertHeightIsEqualTo(400.dp)
        assertEquals(listOf("+A"), visits)
    }

    @Test
    fun `exchanges the content in the middle, never showing both`() {
        start()
        change("B", 350)
        rule.onNodeWithText("A").assertExists()
        rule.onNodeWithText("B").assertDoesNotExist()
        rule.mainClock.advanceTimeBy(250)
        rule.onNodeWithText("A").assertDoesNotExist()
        rule.onNodeWithText("B").assertExists()
        rule.mainClock.advanceTimeBy(1000)
        assertEquals(listOf("+A", "-A", "+B"), visits)
    }

    @Test
    fun `rests afterwards`() {
        start()
        change("B", 100)
        rule.mainClock.autoAdvance = true
        // Would time out if frames were still requested
        rule.waitForIdle()
        rule.onNodeWithText("B").assertExists()
    }

    @Test
    fun `a target that changes back early keeps the old content`() {
        start()
        change("B", 200)
        change("A", 2000)
        assertEquals(listOf("+A"), visits)
    }

    @Test
    fun `skips a target that was replaced before it was shown`() {
        start()
        change("B", 200)
        change("C", 2000)
        assertEquals(listOf("+A", "-A", "+C"), visits)
    }

    @Test
    fun `a new target while uncovering is shown as well`() {
        start()
        change("B", 650)
        change("C", 2000)
        assertEquals(listOf("+A", "-A", "+B", "-B", "+C"), visits)
    }

    @Test
    fun `ignores touches until the new content is visible`() {
        start()
        val transition = rule.onNodeWithTag("transition")
        change("B", 200)
        transition.performTouchInput { click() }
        rule.mainClock.advanceTimeBy(300)
        transition.performTouchInput { click() }
        rule.mainClock.advanceTimeBy(2000)
        assertEquals(emptyList<String>(), clicks)
        transition.performTouchInput { click() }
        rule.mainClock.advanceTimeBy(500)
        assertEquals(listOf("B"), clicks)
    }

    @Test
    fun `fades quickly with reduced motion`() {
        start(isCalm = true)
        change("B", 100)
        rule.onNodeWithText("A").assertExists()
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithText("B").assertExists()
        assertEquals(listOf("+A", "-A", "+B"), visits)
    }

    @Test
    fun `an equal key updates the content in place`() {
        rule.mainClock.autoAdvance = false
        var state by mutableStateOf("list" to 1)
        rule.setContent {
            LavaTransition(state, contentKey = { it.first }) { (name, count) ->
                DisposableEffect(Unit) {
                    visits += "+$name"
                    onDispose { visits += "-$name" }
                }
                BasicText("$name $count")
            }
        }
        set { state = "list" to 2 }
        rule.mainClock.advanceTimeBy(50)
        rule.onNodeWithText("list 2").assertExists()
        // During a transition, the old content keeps its last state and the new one gets the latest
        set { state = "details" to 3 }
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithText("list 2").assertExists()
        set { state = "details" to 4 }
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithText("details 4").assertExists()
        assertEquals(listOf("+list", "-list", "+details"), visits)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `changes at once without animations`() = runComposeUiTest(effectContext = NoAnimations) {
        mainClock.autoAdvance = false
        setContent { LavaTransition(screen) { BasicText(it) } }
        set { screen = "B" }
        mainClock.advanceTimeBy(50)
        onNodeWithText("B").assertExists()
    }

    private object NoAnimations : MotionDurationScale {
        override val scaleFactor = 0f
    }
}
