package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The border between the two liquids of a [LavaSplitChoice], which touch each other everywhere. All
 * lengths are in widths of the component, with the start side on the left. Pulls to the right belong to the start side
 * and are positive.
 *
 * @param slant how much further to the right the border is at the top than at the bottom.
 */
internal class LavaSplitMotion(initialChoice: LavaSplitSide? = null, private val slant: Float = 0f) {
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

    /** A tall border has room for more drops. */
    private val travellers get() = (middleY * 9f).toInt().coerceIn(4, 10)
    private val islands get() = (middleY * 28f).toInt().coerceIn(14, 30)

    /** From 0 to 1 once a drop was pulled far enough for the liquids to mix. */
    var joined = 0f
        private set

    /** Seconds since the liquids began to mix, for the islands of one in the other. */
    private var mixTime = 0f
    private var isCalm = false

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
    val isCovered: Boolean get() = choice != null && abs(level - restingLevel()) < 0.01f && abs(pull) < 0.01f &&
        mixTime >= MIX_SECONDS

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
     * @return the side if its drop is now far enough in the other one.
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
        mixTime = 0f
        hasMet = choice != null && pull * choice.direction >= REACH * 0.98f
    }

    /** Ends all motion at once, for a system without animations. */
    fun snapToTarget() {
        level = restingLevel()
        levelVelocity = 0f
        if (held == null) pull = 0f
        pullVelocity = 0f
        joined = 0f
        mixTime = MIX_SECONDS
        hasMet = choice != null
        isStill = true
        tick++
    }

    fun step(seconds: Float, isCalm: Boolean) {
        isStill = false
        this.isCalm = isCalm
        var left = seconds.coerceIn(0f, MAX_STEP_SECONDS)
        time += left * if (isCalm) 0.35f else 1f
        while (left > 0f) {
            val dt = left.coerceAtMost(SUBSTEP_SECONDS)
            left -= dt
            val finger = held
            // The drop stays where it is until its liquid follows
            val reaching = choice.takeIf { !hasMet || joined < 0.4f }
            val pullTarget = when {
                reaching != null -> reaching.direction * REACH * if (hasMet) 1f else 1.1f
                finger == null -> 0f
                abs(pull) <= PRESS_PULL -> finger.direction * PRESS_PULL
                else -> pull
            }
            val damping = if (isCalm || choice != null) 1f else 0.55f
            pullVelocity += spring(pullTarget - pull, pullVelocity, if (hasMet) 60f else 180f, damping) * dt
            pull += pullVelocity * dt
            if (reaching != null && pull * reaching.direction >= REACH) hasMet = true

            joined = (joined + (if (hasMet) dt / JOIN_SECONDS else -dt / PART_SECONDS)).coerceIn(0f, 1f)
            if (hasMet && mixTime < MIX_SECONDS) mixTime += dt
            // The drop first settles in, then its liquid spreads
            val levelTarget = if (choice == null || joined > 0.35f) restingLevel() else 0.5f
            levelVelocity += spring(levelTarget - level, levelVelocity, if (choice != null) 30f else 55f, if (isCalm || choice != null) 1f else 0.7f) * dt
            level += levelVelocity * dt
        }
        tick++
    }

    /**
     * Where the start side ends and the end side begins at a height of [y].
     *
     * @param hasDrop whether a separate drop is drawn at the tip of a pull, which the border only has to follow.
     */
    fun edge(y: Float, hasDrop: Boolean): Float {
        val reach = if (hasDrop) pull * 0.62f else pull + direction() * dropRadius * SOLID_SCALE
        // What the drop pushes away flows back next to it
        val aside = pull * SIDE_FLOW * (bell(y - pullY + SIDE_DISTANCE, SIDE_WIDTH) + bell(y - pullY - SIDE_DISTANCE, SIDE_WIDTH))
        return border(y) + reach * bell(y - pullY, DROP_RADIUS * 1.15f) - aside
    }

    /**
     * Height of the surface of both liquids at [x], measured from the top. It slopes from both ends to the place where the
     * liquids meet.
     *
     * @param dip how much lower it is there.
     */
    fun surface(x: Float, dip: Float): Float {
        val meeting = 0.5f + slant * 0.4f
        val away = (x - meeting) / if (x < meeting) meeting else 1f - meeting
        val slope = 1f - (sqrt(away * away + ROUNDING * ROUNDING) - ROUNDING) / (sqrt(1f + ROUNDING * ROUNDING) - ROUNDING)
        val waves = 0.010f * sin(x * 7f + time * 1.3f) + 0.006f * sin(x * 15f - time * 1.9f + 1f)
        return SURFACE_MARGIN + dip * slope + waves * (1f + abs(levelVelocity))
    }

    /** Radius of the drop at the end of the pull. */
    val dropRadius: Float get() = DROP_RADIUS * smooth(abs(pull) / DROP_RADIUS)

    val dropX: Float get() = border(pullY) + pull

    /**
     * Calls [draw] for all drops besides the liquids themselves, with the place, the radius, and the side whose liquid
     * they are made of. Later ones cover earlier ones.
     */
    fun forEachDrop(draw: (x: Float, y: Float, radius: Float, side: LavaSplitSide) -> Unit) {
        val own = if (pull >= 0f) LavaSplitSide.START else LavaSplitSide.END
        val reach = abs(pull) / REACH
        if (!isCalm) {
            // Some drops always change sides
            for (i in 0 until travellers) {
                val radius = TRAVELLER_RADIUS * smooth((1f - abs(travellerWay(i))) / 0.25f) * calmness()
                if (radius > 0f) draw(travellerX(i), travellerY(i), radius, travellerSide(i))
            }
        }
        if (dropRadius > 0f && !isApart()) {
            // The other side sends one past each side of the drop that is pulled
            val answer = smooth((reach - 0.25f) / 0.7f)
            val answerRadius = ANSWER_RADIUS * answer * calmness()
            if (answerRadius > 0f) {
                for (i in -1..1 step 2) {
                    val y = pullY + i * (SIDE_DISTANCE - 0.02f * answer) + 0.02f * sin(time * 3f + i)
                    draw(border(y) - pull * (0.2f + 0.4f * answer), y, answerRadius, own.other)
                }
            }
            // Smaller ones trail behind the one that is pulled
            for (i in 0 until TRAIL) {
                val sway = 0.03f * sin(time * (3f + i) + i * 2.4f)
                val at = border(pullY) + pull * (0.38f + 0.24f * i)
                val radius = 0.036f * smooth(reach * 1.6f - i * 0.3f) * calmness()
                if (radius > 0f) draw(at, pullY + sway, radius, own)
            }
            draw(dropX, pullY, dropRadius, own)
        }
        val chosen = choice
        if (chosen != null && !isCalm && mixTime > 0f && mixTime < MIX_SECONDS) {
            // The chosen liquid breaks out all over the other one, and what is left of that swims in it for a while
            for (i in 0 until islands) {
                val start = i * 0.63f / islands
                val rise = smooth((mixTime - start) / 0.35f)
                val fall = 1f - smooth((mixTime - start - 0.75f) / 0.85f)
                val away = 0.08f + 0.40f * ((i * 0.618f) % 1f) // From the middle into the side that loses
                val y = ((i * 0.381f + 0.12f) % 1f) * middleY * 2f + 0.03f * sin(time * 2.4f + i * 1.9f)
                val x = 0.5f + lean(y) + chosen.direction * (away + 0.1f * mixTime) + 0.03f * sin(time * 2f + i)
                val radius = (0.08f + 0.05f * ((i * 0.27f) % 1f)) * rise * fall
                if (radius > 0f) draw(x, y, radius, if (i % 2 == 0) chosen else chosen.other)
            }
        }
    }

    /** From -1 for deep in the side it comes from to 1 for deep in the other. Slowest while it is between them. */
    private fun travellerWay(index: Int): Float {
        val turn = (time / TRAVEL_SECONDS + index / travellers.toFloat()) % 1f
        val s = 2f * turn - 1f
        return 0.4f * s + 0.6f * s * s * s
    }

    private fun travellerSide(index: Int) = if (index % 2 == 0) LavaSplitSide.START else LavaSplitSide.END

    private fun travellerY(index: Int): Float {
        // Another place on every way
        val round = floor(time / TRAVEL_SECONDS + index / travellers.toFloat())
        val place = (index * 0.41f + round * 0.618f + 0.1f) % 1f
        return (0.08f + 0.84f * place) * middleY * 2f + 0.02f * sin(time * 1.3f + index)
    }

    private fun travellerX(index: Int) = border(travellerY(index)) + travellerWay(index) * travellerSide(index).direction * 0.17f

    /** The drops that wander by themselves make room for a finger and for the flood. */
    private fun calmness() = if (choice != null) 1f - smooth(joined * 2f) else 1f

    private fun isApart() = choice != null && joined > 0.95f

    private fun border(y: Float): Float {
        val height = 1f + abs(levelVelocity) * 0.5f
        val waves = 0.024f * sin(y * 4.6f + time * 1.1f) +
            0.015f * sin(y * 9.1f - time * 1.7f + 1f) +
            0.007f * sin(y * 16f + time * 2.3f + 2f)
        // The flood does not come as one wave, but in fingers
        val surge = if (isCalm || choice == null) 0f else (abs(levelVelocity) * 0.09f).coerceAtMost(0.11f)
        val fingers = sin(y * 10f + time * 1.5f) + 0.6f * sin(y * 19f - time * 2f + 0.7f)
        return level + lean(y) + waves * height + surge * fingers
    }

    private fun lean(y: Float) = slant * (0.5f - y / (2f * middleY))

    private fun direction() = if (pull < 0f) -1f else 1f

    private fun restingLevel() = 0.5f + (choice?.direction ?: 0f) * (0.62f + abs(slant) / 2f)

    private fun spring(distance: Float, velocity: Float, stiffness: Float, damping: Float) =
        distance * stiffness - velocity * 2f * damping * sqrt(stiffness)

    companion object {
        /** How far a drop has to be pulled for the liquids to mix. */
        const val REACH = 0.24f
        const val DROP_RADIUS = 0.1f

        /** Size of the drops that the melting is made for. */
        const val MELT_RADIUS = 0.085f
        private const val ANSWER_RADIUS = 0.075f
        private const val TRAIL = 2
        private const val TRAVELLER_RADIUS = 0.062f
        private const val TRAVEL_SECONDS = 5.5f
        private const val MIX_SECONDS = 2.4f

        /** Of the corner where the surface is lowest. */
        private const val ROUNDING = 0.25f

        /** Room for the waves at the top. */
        private const val SURFACE_MARGIN = 0.03f

        /** How the liquids flow back above and below a drop that is pulled. */
        private const val SIDE_FLOW = 0.3f
        private const val SIDE_DISTANCE = 0.23f
        private const val SIDE_WIDTH = 0.09f
        private const val PRESS_PULL = 0.035f
        private const val JOIN_SECONDS = 0.45f
        private const val PART_SECONDS = 0.25f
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
private val LavaSplitSide.other: LavaSplitSide get() = if (this == LavaSplitSide.START) LavaSplitSide.END else LavaSplitSide.START
