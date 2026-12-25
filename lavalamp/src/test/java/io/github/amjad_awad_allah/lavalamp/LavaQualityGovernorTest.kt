package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Test

class LavaQualityGovernorTest {
    private val governor = LavaQualityGovernor()
    private var now = 1L

    /** Feeds frames of the given length for some time. */
    private fun run(seconds: Double, frameMillis: Double, onEach: () -> Unit = {}) {
        val end = now + (seconds * 1e9).toLong()
        while (now < end) {
            now += (frameMillis * 1e6).toLong()
            governor.onFrame(now)
            onEach()
        }
    }

    @Test
    fun `smooth frames keep the full quality`() {
        for (millis in listOf(8.3, 11.1, 16.7)) run(seconds = 20.0, frameMillis = millis)
        assertEquals(LavaQuality.HIGH, governor.level)
    }

    @Test
    fun `a single hiccup changes nothing`() {
        run(5.0, 16.7)
        run(0.5, 50.0)
        run(5.0, 16.7)
        assertEquals(LavaQuality.HIGH, governor.level)
    }

    @Test
    fun `late frames lower the quality within seconds`() {
        run(6.0, 33.3)
        assertEquals(LavaQuality.MEDIUM, governor.level)
    }

    @Test
    fun `a device that never keeps up is asked less and less often`() {
        var changes = 0
        var last = governor.level
        run(600.0, 33.3) {
            if (governor.level != last) changes++
            last = governor.level
        }
        // Down at 4 s, then attempts after 30, 60, 120, and 240 s
        assertEquals(9, changes)
    }

    @Test
    fun `the quality returns once frames are on time again`() {
        run(6.0, 33.3)
        run(LavaQualityGovernor.FIRST_RETRY_SECONDS + 10.0, 16.7)
        assertEquals(LavaQuality.HIGH, governor.level)
    }

    @Test
    fun `pauses between frames are not taken for late frames`() {
        repeat(1000) {
            now += 100_000_000L
            governor.onFrame(now)
            governor.onGap()
        }
        assertEquals(LavaQuality.HIGH, governor.level)
    }

    @Test
    fun `battery saver and heat take effect at once, and end at once`() {
        governor.isPowerSaving = true
        assertEquals(LavaQuality.LOW, governor.level)
        governor.isPowerSaving = false
        assertEquals(LavaQuality.HIGH, governor.level)
        governor.thermalStatus = 2
        assertEquals(LavaQuality.MEDIUM, governor.level)
        governor.thermalStatus = 4
        assertEquals(LavaQuality.LOW, governor.level)
        governor.thermalStatus = 0
        assertEquals(LavaQuality.HIGH, governor.level)
    }
}
