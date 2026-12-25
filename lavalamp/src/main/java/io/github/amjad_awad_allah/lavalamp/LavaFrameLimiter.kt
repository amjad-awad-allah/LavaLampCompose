package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay

/**
 * Decides which display frames advance the simulation so that it averages the requested frame rate.
 *
 * Display frames rarely line up exactly with the requested interval (a "60 Hz" panel may deliver a frame
 * every 16.65 ms). A small tolerance keeps such frames from being skipped, and leftover time is carried
 * over so that rates which do not divide evenly (e.g. 60 FPS on a 90 Hz panel) still average out.
 */
internal class LavaFrameLimiter {
    private var lastFrameNanos = 0L
    private var budgetNanos = 0L
    private var sinceLastStepNanos = 0L
    private var lastSlot = 0L

    /** Time left until the next step is due. Only meaningful after [onFrame] returned [SKIP]. */
    var remainingNanos = 0L
        private set

    /**
     * Registers a display frame.
     * @return seconds elapsed since the previous simulation step, or [SKIP] if this frame must not advance it.
     */
    fun onFrame(frameTimeNanos: Long, targetFps: Int): Float {
        remainingNanos = 0L
        if (lastFrameNanos == 0L) {
            lastFrameNanos = frameTimeNanos
            return SKIP
        }
        val elapsedNanos = frameTimeNanos - lastFrameNanos
        lastFrameNanos = frameTimeNanos
        budgetNanos += elapsedNanos
        sinceLastStepNanos += elapsedNanos

        val intervalNanos = 1_000_000_000L / targetFps.coerceAtLeast(1)
        if (budgetNanos + TOLERANCE_NANOS < intervalNanos) {
            remainingNanos = intervalNanos - budgetNanos
            return SKIP
        }

        // Never carry more than one interval, so a stall is not followed by a burst of steps.
        budgetNanos = (budgetNanos - intervalNanos).coerceIn(0L, intervalNanos)
        val deltaSeconds = sinceLastStepNanos / 1_000_000_000f
        sinceLastStepNanos = 0L
        return deltaSeconds
    }

    /**
     * Like [onFrame], but steps at points in time that are the same for everyone with this frame rate. Several small
     * pictures then change on the same display frames, and the screen can rest in between.
     */
    fun onSharedFrame(frameTimeNanos: Long, targetFps: Int): Float {
        val intervalNanos = 1_000_000_000L / targetFps.coerceAtLeast(1)
        val slot = (frameTimeNanos + TOLERANCE_NANOS) / intervalNanos
        val previousFrameNanos = lastFrameNanos
        val isDue = previousFrameNanos != 0L && slot != lastSlot
        remainingNanos = if (isDue) 0L else (slot + 1) * intervalNanos - frameTimeNanos
        if (previousFrameNanos == 0L || isDue) {
            lastFrameNanos = frameTimeNanos // Of the last step, unlike in onFrame
            lastSlot = slot
        }
        return if (isDue) (frameTimeNanos - previousFrameNanos) / 1_000_000_000f else SKIP
    }

    companion object {
        const val SKIP = -1f
        private const val TOLERANCE_NANOS = 1_000_000L
    }
}

/**
 * Calls [onStep] with the seconds since the last call, on display frames and at most [targetFps] times per second,
 * until it is cancelled. After a stall the time is cut short, so that nothing jumps. Tells [governor] when the frames
 * came.
 *
 * @param isShared Steps on the same frames as all other shared loops, for components that appear in numbers.
 */
internal suspend fun runFrameLoop(
    targetFps: () -> Int,
    governor: LavaQualityGovernor,
    isShared: Boolean = false,
    onStep: (Float) -> Unit
): Nothing {
    val frameLimiter = LavaFrameLimiter()
    governor.onGap()
    while (true) {
        val frameTimeNanos = withFrameNanos { it }
        governor.onFrame(frameTimeNanos)
        val elapsedSeconds = if (isShared) {
            frameLimiter.onSharedFrame(frameTimeNanos, targetFps())
        } else {
            frameLimiter.onFrame(frameTimeNanos, targetFps())
        }
        if (elapsedSeconds != LavaFrameLimiter.SKIP) {
            onStep(elapsedSeconds.coerceAtMost(0.066f))
            continue
        }
        // Sleep through long gaps, waking early enough not to miss the frame that is due.
        val sleepMillis = frameLimiter.remainingNanos / 1_000_000L - 8L
        if (sleepMillis > 0L) {
            delay(sleepMillis)
            governor.onGap()
        }
    }
}
