package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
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
class LavaPullToRefreshTest {
    @get:Rule
    val rule = createComposeRule()

    private var isRefreshing by mutableStateOf(false)
    private var isEnabled by mutableStateOf(true)
    private var refreshes = 0
    private var restTop = 0.dp

    private val list get() = rule.onNodeWithTag("list")
    private val firstTop: Dp get() = rule.onNodeWithText("Item 0").getBoundsInRoot().top - restTop
    private val spinner get() = rule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))

    private fun start(startsRefreshing: Boolean = false, answer: () -> Unit = { isRefreshing = true }) {
        isRefreshing = startsRefreshing
        rule.setContent {
            LavaPullToRefresh(
                isRefreshing = isRefreshing,
                onRefresh = { refreshes++; answer() },
                modifier = Modifier.size(300.dp, 500.dp),
                enabled = isEnabled
            ) {
                LazyColumn(Modifier.testTag("list").fillMaxSize()) {
                    items(50) { BasicText("Item $it", Modifier.height(60.dp)) }
                }
            }
        }
        rule.mainClock.autoAdvance = false
    }

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        list.performTouchInput(block)
        rule.mainClock.advanceTimeBy(32)
    }

    private fun TouchInjectionScope.drag(distance: Dp) =
        repeat(20) { moveBy(Offset(0f, distance.toPx() / 20f)) }

    private fun pull(distance: Dp) {
        touch { down(topCenter + Offset(0f, 20f)); drag(distance) }
        touch { up() }
    }

    private fun pause(millis: Long = 2000) = rule.mainClock.advanceTimeBy(millis)

    @Test
    fun `a long pull refreshes once and shows the progress until it is done`() {
        start()
        restTop = firstTop
        spinner.assertDoesNotExist()
        pull(220.dp)
        assertEquals(1, refreshes)
        pause()
        spinner.assertExists()
        assertEquals(LavaPullMotion.REST, firstTop.value, 1f)

        rule.runOnUiThread { isRefreshing = false }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        spinner.assertDoesNotExist()
        assertEquals(0f, firstTop.value, 0f)
        assertEquals(1, refreshes)
    }

    @Test
    fun `only refreshes when the finger lets go`() {
        start()
        touch { down(topCenter); drag(250.dp) }
        assertEquals(0, refreshes)
        touch { drag((-200).dp) }
        touch { up() }
        assertEquals(0, refreshes)
    }

    @Test
    fun `a short pull goes back`() {
        start()
        restTop = firstTop
        pull(60.dp)
        pause()
        assertEquals(0, refreshes)
        assertEquals(0f, firstTop.value, 0f)
    }

    @Test
    fun `goes back if nothing is refreshed`() {
        start(answer = {})
        restTop = firstTop
        pull(220.dp)
        pause()
        assertEquals(1, refreshes)
        assertEquals(0f, firstTop.value, 0f)
        pull(220.dp)
        assertEquals(2, refreshes)
    }

    @Test
    fun `does not refresh again while refreshing`() {
        start(startsRefreshing = true)
        pause()
        spinner.assertExists()
        pull(300.dp)
        pause()
        assertEquals(0, refreshes)
    }

    @Test
    fun `scrolling up while refreshing closes the gap first and leaves it closed`() {
        start()
        restTop = firstTop
        isRefreshing = true
        // Compose only hears of the change once the main thread is idle, which a stopped clock does not wait for
        Snapshot.sendApplyNotifications()
        pause()
        assertEquals(LavaPullMotion.REST, firstTop.value, 1f)
        touch { down(center) }
        // One frame for each movement, as on a device: the content must keep up with the finger
        repeat(30) { touch { moveBy(Offset(0f, (-4).dp.toPx())) } }
        val scrolled = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        // 120 dp, of which 64 close the gap and up to 20 pass before the finger counts as scrolling
        assertTrue("$scrolled", scrolled in 34f..56f)
        touch { up() }
        pause()
        assertEquals(restTop.value, list.getBoundsInRoot().top.value, 0f)
    }

    @Test
    fun `cannot be pulled when disabled`() {
        isEnabled = false
        start()
        restTop = firstTop
        touch { down(topCenter); drag(250.dp) }
        assertEquals(0f, firstTop.value, 0f)
        touch { up() }
        assertEquals(0, refreshes)
    }

    @Test
    fun `scrolling the list does not pull`() {
        start()
        touch { down(center); drag((-200).dp) }
        touch { up() }
        pause()
        pull(100.dp)
        assertEquals(0, refreshes)
        spinner.assertDoesNotExist()
    }
}
