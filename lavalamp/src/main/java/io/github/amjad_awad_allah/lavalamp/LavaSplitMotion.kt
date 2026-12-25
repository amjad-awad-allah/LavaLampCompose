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
            // Both drops stay together until the liquids around them have met as well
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
            // The colors first meet, then one spreads
            val levelTarget = if (choice == null || joined > 0.35f) restingLevel() else 0.5f
            levelVelocity += spring(levelTarget - level, levelVelocity, if (choice != null) 30f else 55f, if (isCalm || choice != null) 1f else 0.7f) * dt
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

    /**
     * Calls [draw] for all drops besides the liquids themselves, with the place, the radius, and the color: 0 for that
     * of the start side, 1 for that of the end side, and a mixture in between.
     */
    fun forEachDrop(draw: (x: Float, y: Float, radius: Float, mixture: Float) -> Unit) {
        val own = if (pull >= 0f) 0f else 1f
        val direction = direction()
        val reach = abs(pull) / REACH
        if (!isCalm) {
            // Some drops always change sides
            for (i in 0 until TRAVELLERS) {
                val way = travellerWay(i)
                val radius = TRAVELLER_RADIUS * smooth((1f - abs(way)) / 0.35f) * calmness()
                if (radius > 0f) draw(travellerX(i), travellerY(i), radius, smooth((way * travellerDirection(i) + 0.4f) / 0.8f))
            }
        }
        if (dropRadius > 0f && !isApart()) {
            // Smaller ones trail behind the one that is pulled
            for (i in 0 until TRAIL) {
                val sway = 0.03f * sin(time * (3f + i) + i * 2.4f)
                val at = border(pullY) + pull * (0.38f + 0.24f * i)
                draw(at, pullY + sway, 0.036f * smooth(reach * 1.6f - i * 0.3f) * calmness(), own)
            }
            draw(dropX, pullY, dropRadius, own + direction * 0.25f * smooth(joined * 3f))
            // The other side sends one to meet it
            val answer = answer()
            if (answer > 0f) {
                val distance = dropRadius + ANSWER_RADIUS + ANSWER_ROOM * (1f - answer) - 0.02f
                val radius = ANSWER_RADIUS * answer * (1f - smooth((joined - 0.4f) * 2f))
                draw(dropX + direction * distance, pullY + 0.02f * sin(time * 4f), radius, 1f - own - direction * 0.25f * answer * answer)
            }
        }
        val chosen = choice
        if (chosen != null && !isCalm && mixTime > 0f && mixTime < MIX_SECONDS) {
            // The chosen liquid breaks out all over the other one, and what is left of that swims in it for a while
            for (i in 0 until ISLANDS) {
                val isChosen = i % 2 == 0
                val start = i * 0.045f
                val rise = smooth((mixTime - start) / 0.35f)
                val fall = 1f - smooth((mixTime - start - 0.75f) / 0.85f)
                val away = 0.08f + 0.40f * ((i * 0.618f) % 1f) // From the middle into the side that loses
                val x = 0.5f + chosen.direction * (away + 0.1f * mixTime) + 0.03f * sin(time * 2f + i)
                val y = ((i * 0.381f + 0.12f) % 1f) * middleY * 2f + 0.03f * sin(time * 2.4f + i * 1.9f)
                val radius = (0.07f + 0.05f * ((i * 0.27f) % 1f)) * rise * fall
                val color = if ((chosen == LavaSplitSide.START) == isChosen) 0f else 1f
                if (radius > 0f) draw(x, y, radius, color)
            }
        }
    }

    /** From -1 for deep in the side it comes from to 1 for deep in the other. Slowest while it is between them. */
    private fun travellerWay(index: Int): Float {
        val turn = (time / TRAVEL_SECONDS + index / TRAVELLERS.toFloat()) % 1f
        val s = 2f * turn - 1f
        return 0.4f * s + 0.6f * s * s * s
    }

    private fun travellerDirection(index: Int) = if (index % 2 == 0) 1f else -1f

    private fun travellerY(index: Int): Float {
        // Another place on every way
        val round = floor(time / TRAVEL_SECONDS + index / TRAVELLERS.toFloat())
        val place = (index * 0.41f + round * 0.618f + 0.1f) % 1f
        return (0.08f + 0.84f * place) * middleY * 2f + 0.02f * sin(time * 1.3f + index)
    }

    private fun travellerX(index: Int) = border(travellerY(index)) + travellerWay(index) * travellerDirection(index) * 0.17f

    /** The drops that wander by themselves make room for a finger and for the flood. */
    private fun calmness() = if (choice != null) 1f - smooth(joined * 2f) else 1f

    private fun isApart() = choice != null && joined > 0.95f

    /** How far the other side has come to meet the drop. */
    private fun answer() = smooth((abs(pull) / REACH - 0.35f) / 0.6f)

    /** Both edges stretch towards a drop that passes between them. */
    private fun attraction(y: Float, hasDrop: Boolean): Float {
        if (isCalm) return 0f
        var sum = 0f
        for (i in 0 until TRAVELLERS) {
            sum += smooth(1.3f - 2.2f * abs(travellerWay(i))) * bell(y - travellerY(i), 0.05f)
        }
        return 0.26f * gapWidth(hasDrop) * sum.coerceAtMost(1f) * calmness()
    }

    private fun border(y: Float): Float {
        val height = 1f + abs(levelVelocity) * 0.5f
        val waves = 0.024f * sin(y * 4.6f + time * 1.1f) +
            0.015f * sin(y * 9.1f - time * 1.7f + 1f) +
            0.007f * sin(y * 16f + time * 2.3f + 2f)
        // The flood does not come as one wave, but in fingers
        val surge = if (isCalm || choice == null) 0f else (abs(levelVelocity) * 0.09f).coerceAtMost(0.11f)
        val fingers = sin(y * 10f + time * 1.5f) + 0.6f * sin(y * 19f - time * 2f + 0.7f)
        return level + waves * height + surge * fingers
    }

    /** @param hasDrop whether a separate drop is drawn at the tip, which the edge only has to follow. */
    private fun pullingEdge(y: Float, hasDrop: Boolean): Float {
        val reach = if (hasDrop) pull * 0.62f else pull + direction() * dropRadius * SOLID_SCALE
        return border(y) - direction() * (gap(y, hasDrop) / 2f - attraction(y, hasDrop)) + reach * bell(y - pullY, DROP_RADIUS * 1.15f)
    }

    /** The other liquid gives way, and in the end comes to meet the drop. */
    private fun givingEdge(y: Float, hasDrop: Boolean): Float {
        val room = if (hasDrop) DROP_ROOM * smooth(abs(pull) / DROP_RADIUS) else 0f
        val answer = answer()
        val guest = if (hasDrop) ANSWER_RADIUS * 1.5f * answer else 0f
        val dent = pull + direction() * (dropRadius + room + guest)
        val distance = gapWidth(hasDrop) / 2f + room + guest * 0.4f + DROP_RADIUS * 0.2f
        val greeting = distance * answer * answer * (1f - smooth((joined - 0.3f) * 3f))
        return border(y) + direction() * (gap(y, hasDrop) / 2f - attraction(y, hasDrop) - greeting * bell(y - pullY, DROP_RADIUS * 0.5f)) +
            dent * bell(y - pullY, DROP_RADIUS * 1.7f)
    }

    private fun gap(y: Float, hasDrop: Boolean): Float {
        if (joined == 0f) return gapWidth(hasDrop)
        val distance = (abs(y - pullY) / MAX_HEIGHT).coerceAtMost(1f)
        return gapWidth(hasDrop) * smooth((distance - joined * 1.4f + 0.4f) / 0.4f)
    }

    /** Melting makes both liquids a little wider, so they need more space between them. */
    private fun gapWidth(hasDrop: Boolean) = if (hasDrop) 0.1f else 0.045f

    private fun direction() = if (pull < 0f) -1f else 1f

    private fun restingLevel() = 0.5f + (choice?.direction ?: 0f) * 0.62f

    private fun spring(distance: Float, velocity: Float, stiffness: Float, damping: Float) =
        distance * stiffness - velocity * 2f * damping * sqrt(stiffness)

    companion object {
        /** How far a drop has to be pulled to touch the other side. */
        const val REACH = 0.24f
        const val DROP_RADIUS = 0.1f

        /** Size of the drops that the melting is made for. */
        const val MELT_RADIUS = 0.085f
        private const val ANSWER_RADIUS = 0.065f
        private const val ANSWER_ROOM = 0.06f
        private const val TRAIL = 2
        private const val TRAVELLERS = 4
        private const val TRAVELLER_RADIUS = 0.05f
        private const val TRAVEL_SECONDS = 5.5f
        private const val ISLANDS = 14
        private const val MIX_SECONDS = 2.4f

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
