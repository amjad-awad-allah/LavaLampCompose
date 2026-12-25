package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The border between the two liquids of a [LavaSplitChoice]. All lengths are in widths of the component, with the
 * start side on the left. Pulls to the right belong to the start side and are positive.
 */
internal class LavaSplitMotion(initialChoice: LavaSplitSide? = null) {
    /** Seconds of motion so far, for everything that flows by itself. */
    var time = 0f
        private set

    /** Changes with every movement. Drawing reads it to be repeated. */
    var tick by mutableIntStateOf(0)
        private set

    /** Where the border is on average: 0.5 while undecided, outside of 0 to 1 once a side has covered the other. */
    var level = 0.5f
        private set

    /** How far the drop at the border is pulled into the other side. */
    var pull = 0f
        private set
    var pullY = 0f
        private set

    /** Where a drop comes out that no finger pulls. */
    var middleY = 0.5f

    /** 0 while there is a gap between the liquids, growing from the place where they met. */
    var joined = 0f
        private set

    /** What the liquid flows to, `null` for a border in the middle. */
    var choice: LavaSplitSide? = null
        private set

    private var levelVelocity = 0f
    private var pullVelocity = 0f
    private var held: LavaSplitSide? = null
    private var hasMet = false
    private var isStill = false

    init {
        if (initialChoice != null) {
            choice = initialChoice
            snapToTarget()
        }
    }

    /** True once one side has covered the other, so that nothing is left to move. */
    val isCovered: Boolean get() = choice != null && abs(level - restingLevel()) < 0.01f && abs(pull) < 0.01f

    /** Lets the liquid of [side] gather under a finger, before it is clear where that goes. */
    fun press(side: LavaSplitSide, y: Float) {
        if (choice != null) return
        held = side
        pullY = y
    }

    /**
     * Pulls a drop out of the pressed side.
     *
     * @param distance how far the finger moved towards the other side since it was pressed.
     * @return the side if its drop has now reached the other one.
     */
    fun drag(distance: Float, y: Float): LavaSplitSide? {
        val side = held ?: return null
        pullY = y
        pull = side.direction * (distance + PRESS_PULL).coerceIn(0f, REACH)
        pullVelocity = 0f
        tick++
        return side.takeIf { abs(pull) >= REACH }
    }

    fun release() {
        held = null
        if (isStill) snapToTarget() // Nothing else would take the drop back
    }

    fun moveTo(choice: LavaSplitSide?) {
        if (choice == this.choice) return
        // A choice that was not made by pulling still shows a drop on its way to the other side
        if (choice != null && abs(pull) < PRESS_PULL * 2f) pullY = middleY
        this.choice = choice
        held = null
        hasMet = choice != null && pull * choice.direction >= REACH * 0.98f
    }

    /** Ends all motion at once, for a system without animations. */
    fun snapToTarget() {
        level = restingLevel()
        levelVelocity = 0f
        if (held == null) pull = 0f
        pullVelocity = 0f
        joined = 0f
        hasMet = choice != null
        isStill = true
        tick++
    }

    fun step(seconds: Float, isCalm: Boolean) {
        isStill = false
        var left = seconds.coerceIn(0f, MAX_STEP_SECONDS)
        time += left * if (isCalm) 0.35f else 1f
        while (left > 0f) {
            val dt = left.coerceAtMost(SUBSTEP_SECONDS)
            left -= dt
            val finger = held
            val reaching = choice.takeIf { !hasMet }
            val pullTarget = when {
                reaching != null -> reaching.direction * REACH * 1.1f
                finger == null -> 0f
                abs(pull) <= PRESS_PULL -> finger.direction * PRESS_PULL
                else -> pull
            }
            val damping = if (isCalm || reaching != null) 1f else 0.55f
            pullVelocity += spring(pullTarget - pull, pullVelocity, if (hasMet) 60f else 180f, damping) * dt
            pull += pullVelocity * dt
            if (reaching != null && pull * reaching.direction >= REACH) hasMet = true

            joined = (joined + (if (hasMet) dt / JOIN_SECONDS else -dt / PART_SECONDS)).coerceIn(0f, 1f)
            // The colors first meet, then one spreads
            val levelTarget = if (choice == null || joined > 0.35f) restingLevel() else 0.5f
            levelVelocity += spring(levelTarget - level, levelVelocity, 55f, if (isCalm || choice != null) 1f else 0.7f) * dt
            level += levelVelocity * dt
        }
        tick++
    }

    /** Right end of the start side at a height of [y]. */
    fun startEdge(y: Float, hasDrop: Boolean): Float = if (pull >= 0f) pullingEdge(y, hasDrop) else givingEdge(y, hasDrop)

    /** Left end of the end side at a height of [y]. */
    fun endEdge(y: Float, hasDrop: Boolean): Float = if (pull >= 0f) givingEdge(y, hasDrop) else pullingEdge(y, hasDrop)

    /** Radius of the drop at the end of the pull. */
    val dropRadius: Float get() = DROP_RADIUS * smooth(abs(pull) / DROP_RADIUS)

    val dropX: Float get() = border(pullY) + pull

    private fun border(y: Float): Float {
        val height = 1f + abs(levelVelocity) * 0.5f
        val waves = 0.024f * sin(y * 4.6f + time * 1.1f) +
            0.015f * sin(y * 9.1f - time * 1.7f + 1f) +
            0.007f * sin(y * 16f + time * 2.3f + 2f)
        return level + waves * height
    }

    /** @param hasDrop whether a separate drop is drawn at the tip, which the edge only has to follow. */
    private fun pullingEdge(y: Float, hasDrop: Boolean): Float {
        val reach = if (hasDrop) pull * 0.62f else pull + direction() * dropRadius * SOLID_SCALE
        return border(y) - direction() * gap(y, hasDrop) / 2f + reach * bell(y - pullY, DROP_RADIUS * 1.15f)
    }

    /** The other liquid gives way, and in the end comes to meet the drop. */
    private fun givingEdge(y: Float, hasDrop: Boolean): Float {
        val room = if (hasDrop) DROP_ROOM * smooth(abs(pull) / DROP_RADIUS) else 0f
        val dent = pull + direction() * (dropRadius + room)
        val distance = gapWidth(hasDrop) / 2f + room + DROP_RADIUS * 0.2f
        val greeting = distance * smooth((abs(pull) / REACH - 0.55f) / 0.45f) * (1f - smooth(joined * 3f))
        return border(y) + direction() * (gap(y, hasDrop) / 2f - greeting * bell(y - pullY, DROP_RADIUS * 0.5f)) +
            dent * bell(y - pullY, DROP_RADIUS * 1.7f)
    }

    private fun gap(y: Float, hasDrop: Boolean): Float {
        if (joined == 0f) return gapWidth(hasDrop)
        val distance = (abs(y - pullY) / MAX_HEIGHT).coerceAtMost(1f)
        return gapWidth(hasDrop) * smooth((distance - joined * 1.4f + 0.4f) / 0.4f)
    }

    /** Melting makes both liquids a little wider, so they need more space between them. */
    private fun gapWidth(hasDrop: Boolean) = if (hasDrop) 0.085f else 0.045f

    private fun direction() = if (pull < 0f) -1f else 1f

    private fun restingLevel() = 0.5f + (choice?.direction ?: 0f) * 0.62f

    private fun spring(distance: Float, velocity: Float, stiffness: Float, damping: Float) =
        distance * stiffness - velocity * 2f * damping * sqrt(stiffness)

    companion object {
        /** How far a drop has to be pulled to touch the other side. */
        const val REACH = 0.26f
        const val DROP_RADIUS = 0.085f

        /** Free space around the drop on its way. */
        private const val DROP_ROOM = 0.03f
        private const val PRESS_PULL = 0.035f
        private const val JOIN_SECONDS = 0.45f
        private const val PART_SECONDS = 0.25f
        private const val MAX_HEIGHT = 2f
        private const val SUBSTEP_SECONDS = 1f / 240f
        private const val MAX_STEP_SECONDS = 0.066f

        private fun bell(distance: Float, width: Float): Float {
            val x = distance / width
            return exp(-x * x / 2f)
        }

        private fun smooth(x: Float): Float {
            val t = x.coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}

private val LavaSplitSide.direction: Float get() = if (this == LavaSplitSide.START) 1f else -1f
