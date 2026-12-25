package io.github.amjad_awad_allah.lavalamp.sample

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [30], qualifiers = "w393dp-h851dp-xhdpi") // Robolectric cannot compile the shader of API 33+
class SampleAppTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        rule.mainClock.autoAdvance = false // The lamps never come to rest
        frames(5)
    }

    @Test
    fun `every demo opens and returns to the same place`() {
        for (title in DEMOS) {
            scrollTo(title)
            rule.onNodeWithText(title).performClick()
            frames(40)
            rule.onNodeWithText("Living liquid for Jetpack Compose").assertDoesNotExist()

            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
            // A screen that stands still draws no frames, which would notice the change while the clock is stopped
            Snapshot.sendApplyNotifications()
            rule.waitForIdle()
            frames(40)
            assertTrue("$title is not where it was", rule.onNodeWithText(title).isDisplayed())
        }
    }

    @Test
    fun `signing in checks the form first`() {
        scrollTo("Sign In")
        rule.onNodeWithText("Sign In").performClick()
        frames(40)
        rule.onNodeWithText("Sign in").performClick()
        frames(20)
        rule.onNodeWithText("Any password works in this demo").assertIsDisplayed()

        rule.onNodeWithText("Email").performTextInput("amira@example.com")
        rule.onNodeWithText("Password").performTextInput("secret")
        frames(5)
        rule.onNodeWithText("Sign in").performClick()
        frames(200)
        rule.onNodeWithText("Hello, amira").assertIsDisplayed()
    }

    @Test
    fun `next song plays`() {
        scrollTo("Music Player")
        rule.onNodeWithText("Music Player").performClick()
        frames(40)
        rule.onNodeWithContentDescription("Next song").performClick()
        frames(40)
        rule.onNodeWithText(DemoSong.EMBER_ROAD.title).assertIsDisplayed()
        rule.onNodeWithContentDescription("Pause").assertIsDisplayed()
    }

    @Test
    fun `liquid leads to a drink and back to the menu`() {
        scrollTo("Screen Transition")
        rule.onNodeWithText("Screen Transition").performClick()
        frames(40)
        rule.onNodeWithText("Blue Lagoon").performClick()
        frames(80)
        rule.onNodeWithText("Back to the menu").performClick()
        frames(80)
        rule.onNodeWithText("Cloud Soda").assertIsDisplayed()
    }

    @Test
    fun `refreshing brings new messages`() {
        scrollTo("Pull to Refresh")
        rule.onNodeWithText("Pull to Refresh").performClick()
        frames(40)
        assertEquals("Nour", firstSender())
        rule.onNodeWithText("Refresh").performClick()
        frames(220)
        rule.onNodeWithText("Refresh").assertIsEnabled()
        assertEquals("Hala", firstSender())
    }

    @Test
    fun `picking an icon forms it, and a tap melts it`() {
        scrollTo("Liquid Logo")
        rule.onNodeWithText("Liquid Logo").performClick()
        frames(40)
        rule.onNodeWithText("Star").performClick()
        frames(5)
        rule.onNodeWithText("Star").assertIsSelected()
        rule.onNodeWithContentDescription("Star").assertIsOn().performClick()
        frames(5)
        rule.onNodeWithContentDescription("Star").assertIsOff()
    }

    @Test
    fun `a preset changes the lamp`() {
        rule.onNodeWithText("Honey").performClick()
        frames(5)
        rule.onNodeWithText("Honey").assertIsSelected()
        rule.onNodeWithText(LampPreset.HONEY.description).assertIsDisplayed()
    }

    @Test
    fun `an image floats or bends`() {
        scrollTo("Liquid Images")
        rule.onNodeWithText("Liquid Images").performClick()
        frames(40)
        rule.onNodeWithText("Shake").performClick()
        rule.onNodeWithText("Bending picture").performClick()
        frames(5)
        rule.onNodeWithText("Reset picture").assertIsDisplayed()
        rule.onNodeWithText("Shake").assertDoesNotExist()
    }

    @Test
    fun `the designer pauses its lamp`() {
        scrollTo("Lamp Designer")
        rule.onNodeWithText("Lamp Designer").performClick()
        frames(40)
        rule.onNodeWithText("Actions").performClick()
        frames(20)
        rule.onNodeWithText("Pause").performClick()
        frames(5)
        rule.onNodeWithText("Resume").assertIsSelected()
    }

    private fun firstSender() = listOf("Lina", "Omar", "Maya", "Sami", "Nour", "Karim", "Hala", "Ziad").minBy { name ->
        rule.onAllNodesWithText(name).fetchSemanticsNodes().minOfOrNull { it.boundsInRoot.top } ?: Float.MAX_VALUE
    }

    private fun frames(count: Int) = repeat(count) { rule.mainClock.advanceTimeByFrame() }

    /** performScrollToNode would wait for the clock, which stands still. */
    private fun scrollTo(title: String) {
        repeat(15) {
            if (rule.onNodeWithText(title).isDisplayed()) return
            rule.onAllNodes(hasScrollAction()).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 400f) }
            frames(80) // A click while the list still moves would only stop it
        }
        throw AssertionError("$title is not on the home screen")
    }

    private companion object {
        val DEMOS = listOf(
            "Music Player", "Sign In", "Incoming Call", "PIN Lock",
            "Button, Card, and Loading", "Switches and Sliders", "Floating Menu", "Pull to Refresh", "Screen Transition", "Liquid Logo",
            "Lamp Designer", "Liquid Images", "Performance Test"
        )
    }
}
