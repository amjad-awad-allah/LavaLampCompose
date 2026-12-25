package io.github.amjad_awad_allah.lavalamp

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class LavaFrameLimiterTest {

    /** Returns (steps per second, simulated seconds per real second) over 20 s. */
    private fun run(displayHz: Double, targetFps: Int, jitterNanos: Long = 0L): Pair<Double, Double> {
        val limiter = LavaFrameLimiter()
        val random = Random(1)
        val seconds = 20
        var steps = 0
        var simulated = 0.0
        for (frame in 1..(displayHz * seconds).toInt()) {
            val jitter = if (jitterNanos > 0) random.nextLong(-jitterNanos, jitterNanos) else 0L
            val delta = limiter.onFrame((frame * 1e9 / displayHz).toLong() + jitter, targetFps)
            if (delta != LavaFrameLimiter.SKIP) {
                steps++
                simulated += delta
            }
        }
        return steps.toDouble() / seconds to simulated / seconds
    }

    @Test
    fun reachesTheTargetOnCommonDisplays() {
        for (hz in listOf(59.94, 60.0, 60.000004, 60.05, 90.0, 120.0, 120.00001, 144.0)) {
            for (target in listOf(30, 60)) {
                for (jitter in listOf(0L, 20_000L, 200_000L)) {
                    val (fps, _) = run(hz, target, jitter)
                    assertEquals("display=$hz target=$target jitter=$jitter", target.toDouble(), fps, 0.6)
                }
            }
        }
    }

    @Test
    fun neverExceedsTheDisplayRate() {
        assertEquals(60.0, run(60.0, 120).first, 0.2)
    }

    @Test
    fun simulatedTimeMatchesRealTime() {
        for (hz in listOf(60.0, 90.0, 144.0)) {
            assertEquals("display=$hz", 1.0, run(hz, 60).second, 0.01)
        }
    }

    @Test
    fun sharedLoopsStepOnTheSameFrames() {
        for (hz in listOf(60.0, 90.0, 120.0, 144.0)) {
            val limiters = List(3) { LavaFrameLimiter() }
            val steps = List(3) { mutableListOf<Int>() }
            for (frame in 1..(hz * 10).toInt()) {
                limiters.forEachIndexed { i, limiter ->
                    // They start at different times
                    if (frame > i * 3 && limiter.onSharedFrame((frame * 1e9 / hz).toLong(), 30) != LavaFrameLimiter.SKIP) steps[i] += frame
                }
            }
            assertEquals("display=$hz", 30.0, steps[0].size / 10.0, 0.2)
            assertEquals(steps[0].takeLast(250), steps[1].takeLast(250))
            assertEquals(steps[0].takeLast(250), steps[2].takeLast(250))
        }
    }

    @Test
    fun aStallIsNotFollowedByABurst() {
        val limiter = LavaFrameLimiter()
        val frame = 8_333_333L
        var now = 1_000_000_000L
        limiter.onFrame(now, 30)
        now += 2_000_000_000L
        limiter.onFrame(now, 30)
        var steps = 0
        repeat(12) { // 100 ms at 120 Hz
            now += frame
            if (limiter.onFrame(now, 30) != LavaFrameLimiter.SKIP) steps++
        }
        assertEquals(4, steps) // 3 regular steps plus at most the single carried one
    }
}
