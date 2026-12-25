package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

/**
 * Controls a [LavaLamp] from code. Create it with [rememberLavaLampState] and pass it to one lamp.
 *
 * [addBlob], [shake], and [reset] take effect with the next movement of the lamp. While it is paused, or not on
 * screen, they wait until it moves again. All functions must be called on the main thread.
 *
 * @param initiallyPaused Shows the lamp as a still picture until [resume] is called.
 */
@Stable
class LavaLampState(initiallyPaused: Boolean = false) {

    /** Whether the lamp stands still. A paused lamp requests no frames and does not listen to the device sensors. */
    var isPaused by mutableStateOf(initiallyPaused)
        private set

    private val commands = ArrayDeque<LavaSimulation.() -> Unit>()

    /** Freezes the liquid where it is. */
    fun pause() {
        isPaused = true
    }

    /** Lets the liquid flow on from where it stopped. */
    fun resume() {
        isPaused = false
    }

    /**
     * Drops a new blob into the liquid. Ignored if the lamp already holds [MAX_BLOBS] blobs or shows a fluid image.
     *
     * @param at Position in pixels, relative to the top left corner of the lamp.
     * @param color Color of the blob, or the next one of the lamp's colors if null. Like all blobs, it takes on the
     * new colors when those of the lamp change.
     */
    fun addBlob(at: Offset, color: Color? = null) = send { addBlob(at, color) }

    /** Does what shaking the device does: large blobs split for a moment, small ones are thrown around. No effect with reduced motion. */
    fun shake() = send { sensors.shakeTriggered = true }

    /** Starts over with the blobs the lamp had at first, in new places. */
    fun reset() {
        commands.clear()
        send { restart() }
    }

    private fun send(command: LavaSimulation.() -> Unit) {
        if (commands.size < MAX_WAITING_COMMANDS) commands.addLast(command)
    }

    /** Runs before a step instead of right away, so that the blobs never change in the middle of one. */
    internal fun deliverTo(simulation: LavaSimulation) {
        while (commands.isNotEmpty()) commands.removeFirst().invoke(simulation)
    }

    companion object {
        /** Every blob is compared with every other one, so their number has to stay limited. */
        const val MAX_BLOBS = 40

        private const val MAX_WAITING_COMMANDS = 64
    }
}

/** Creates a [LavaLampState] that is kept across recompositions. */
@Composable
fun rememberLavaLampState(initiallyPaused: Boolean = false): LavaLampState =
    remember { LavaLampState(initiallyPaused) }
