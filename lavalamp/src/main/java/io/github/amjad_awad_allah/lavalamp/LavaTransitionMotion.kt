package io.github.amjad_awad_allah.lavalamp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sin

/**
 * Progress of a [LavaTransition]: the liquid covers the old content until [COVERED], then uncovers the new one until 1.
 * It can turn around at any point, so a new target never makes the liquid jump. Main thread only.
 */
internal class LavaTransitionProgress {
    /** 0 before and 1 after a transition: no liquid is visible at either end. */
    var value = 0f
        private set

    /** Share of the full speed, negative while the liquid moves back. */
    private var speed = 0f

    val isAtRest get() = value == 0f || value == 1f

    /** Starts over if the last transition has ended. Otherwise the current one is taken over where it is. */
    fun begin() {
        if (isAtRest) reset()
    }

    fun reset() {
        value = 0f
        speed = 0f
    }

    /**
     * Moves on by [amount], as a share of the whole transition.
     *
     * @param isShown whether the content on screen is the wanted one. If so, the liquid leaves without covering it.
     * @return true if the content is covered now and has to be exchanged.
     */
    fun step(amount: Float, isShown: Boolean): Boolean {
        val goal = if (!isShown) COVERED else if (value < COVERED) 0f else 1f
        val direction = sign(goal - value)
        // The liquid starts at full speed, since its path is eased already, but takes a moment to turn around
        speed = if (speed == 0f) direction else (speed + direction * amount * TURN_RATE).coerceIn(-1f, 1f)

        val next = value + speed * amount
        val isPastGoal = speed * direction > 0f && (goal - next) * direction <= 0f
        value = if (isPastGoal || direction == 0f) goal else next.coerceIn(0f, 1f)
        val isCovered = !isShown && value == goal
        // Arriving from the far side, the liquid would otherwise swing on into the wrong half
        if (isCovered) speed = 0f
        return isCovered
    }

    companion object {
        const val COVERED = 0.5f

        /** Turns around within an eighth of the transition. */
        private const val TURN_RATE = 16f
    }
}

/**
 * Shape of the liquid in a [LavaTransition], moving up. A plain function of the progress. All lengths are multiples of
 * the shorter side; x runs from 0 to [width] and y from 0 to [height].
 */
internal class LavaTransitionShape(val width: Float, val height: Float) {
    /** Drops along each of the two edges. */
    val dropCount = (width * 5f).toInt().coerceIn(MIN_DROPS, MAX_DROPS)

    /** How far the front, which covers the old content, has come: 0 below the content, 1 above it. */
    private fun front(progress: Float) = ease(progress / FRONT_END)

    /** The same for the back edge, which uncovers the new content. */
    private fun back(progress: Float) = ease((progress - BACK_START) / (1f - BACK_START))

    private fun level(travel: Float) = height + MARGIN - (height + 2f * MARGIN) * travel

    fun frontY(x: Float, progress: Float) = level(front(progress)) + wave(x, progress, 0f)
    fun backY(x: Float, progress: Float) = level(back(progress)) + wave(x, progress, 2f)

    private fun wave(x: Float, progress: Float, shift: Float) =
        0.05f * sin(5.2f * x + 7f * progress + shift) + 0.03f * sin(9.7f * x - 5f * progress + shift)

    fun dropX(index: Int) = (index + 0.5f + 0.22f * sin(index * 2.4f)) / dropCount * width

    /** A drop runs ahead of the front, is held by a neck, and is caught up again. */
    fun frontDropY(index: Int, progress: Float): Float =
        frontY(dropX(index), progress) - reach(index) * sin(PI.toFloat() * front(progress))

    /** A drop hangs behind the back edge and is pulled after it. */
    fun backDropY(index: Int, progress: Float): Float =
        backY(dropX(index), progress) + reach(index + 2) * sin(PI.toFloat() * back(progress))

    private fun reach(index: Int) = 0.10f + 0.24f * abs(sin(index * 1.9f + 0.6f))

    fun dropRadius(index: Int) = DROP_RADIUS * (0.55f + 0.45f * abs(sin(index * 1.7f + 1f)))

    /** Currents of other colors within the liquid, which rise faster than the liquid itself. */
    val currentCount = (width * height * 3f).toInt().coerceIn(MIN_CURRENTS, MAX_CURRENTS)

    fun currentX(index: Int, progress: Float) = width * (0.5f + 0.45f * sin(index * 2.4f + 3f * progress))
    fun currentY(index: Int, progress: Float) =
        height * (index + 0.5f) / currentCount + CURRENT_RADIUS * (1f - 2f * progress)

    companion object {
        const val DROP_RADIUS = 0.17f
        const val MIN_DROPS = 5
        const val MAX_DROPS = 12
        const val CURRENT_RADIUS = 0.55f
        private const val MIN_CURRENTS = 3
        private const val MAX_CURRENTS = 8

        /** Room outside of the content that hides the waves, the largest drop, and the soft edge of the liquid. */
        const val MARGIN = 0.32f

        /** The content is completely covered in between, which leaves time to exchange it. */
        const val FRONT_END = 0.46f
        const val BACK_START = 0.54f

        /** Soft at both ends, but never standing still. */
        private fun ease(t: Float): Float {
            val x = t.coerceIn(0f, 1f)
            return 0.5f * x + 0.5f * x * x * (3f - 2f * x)
        }
    }
}
