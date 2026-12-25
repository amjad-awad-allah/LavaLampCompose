package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30, 34])
class LavaLoadingIndicatorTest {
    @get:Rule
    val rule = createComposeRule()

    private val indicator get() = rule.onNodeWithTag("indicator")

    @Test
    fun `is announced as loading and has a default size`() {
        rule.mainClock.autoAdvance = false
        rule.setContent { LavaLoadingIndicator(Modifier.testTag("indicator")) }
        indicator.assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        indicator.assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
    }

    @Test
    fun `the modifier decides the size`() {
        rule.mainClock.autoAdvance = false
        rule.setContent { LavaLoadingIndicator(Modifier.testTag("indicator").size(24.dp)) }
        indicator.assertWidthIsEqualTo(24.dp).assertHeightIsEqualTo(24.dp)
    }

    @Test
    fun `announces the current progress and clamps it`() {
        rule.mainClock.autoAdvance = false
        var progress by mutableFloatStateOf(0.25f)
        rule.setContent { LavaLoadingIndicator(progress = { progress }, Modifier.testTag("indicator")) }
        indicator.assertRangeInfoEquals(ProgressBarRangeInfo(0.25f, 0f..1f))

        progress = 7f
        rule.mainClock.advanceTimeByFrame()
        indicator.assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))

        progress = Float.NaN
        rule.mainClock.advanceTimeByFrame()
        indicator.assertRangeInfoEquals(ProgressBarRangeInfo(0f, 0f..1f))
    }
}
