package io.github.amjad_awad_allah.lavalamp.sample

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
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
            rule.waitForIdle()
            frames(40)
            rule.onNodeWithText(title).assertIsDisplayed()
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
    fun `a preset changes the lamp`() {
        rule.onNodeWithText("Honey").performClick()
        frames(5)
        rule.onNodeWithText("Honey").assertIsSelected()
        rule.onNodeWithText(LampPreset.HONEY.description).assertIsDisplayed()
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
            "Music Player", "Sign In", "Ready-Made Components", "Performance Test", "Physics Sandbox", "Splash Screen",
            "Custom PNG Objects", "Liquid Image Warp", "Color Blending", "Cinematic Showcase"
        )
    }
}
