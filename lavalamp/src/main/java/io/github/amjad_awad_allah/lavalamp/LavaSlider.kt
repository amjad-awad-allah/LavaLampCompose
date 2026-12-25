package io.github.amjad_awad_allah.lavalamp

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Default values of [LavaSlider]. */
object LavaSliderDefaults {
    /** Colors used when none are given. */
    val Colors: List<Color> = LavaLampStyle.CYBERPUNK.colors

    /** Color of the empty part, a faint tint of the first liquid color. */
    fun trackColor(colors: List<Color>): Color = colors.first().copy(alpha = 0.22f)
}

/**
 * Lets the user choose a value from a range: liquid fills a tube up to a drop that follows the finger and pulls the
 * liquid after it.
 *
 * ```
 * LavaSlider(value = volume, onValueChange = { volume = it })
 * ```
 *
 * It is as wide as the space it gets, unless the modifier sets a width. It only draws new frames while the liquid
 * moves. On API 30 and lower the drop has a plain edge.
 *
 * @param value Current value. Values outside of [valueRange] are clamped.
 * @param onValueChange Called with every new value while the user moves the drop.
 * @param enabled When false, the value cannot be changed and the slider is shown faded.
 * @param valueRange Values at the start and the end. The start must be smaller than the end.
 * @param steps Number of values between both ends that can be chosen. With 0, all values can be.
 * @param onValueChangeFinished Called when the user lets go, for work that is too slow to repeat for every value.
 * @param colors The first one colors the drop, the second the start of the tube. Must not be empty.
 * @param trackColor Color of the empty part of the tube.
 * @param reducedMotion Lets the drop move without stretching or swinging, for users who are sensitive to motion.
 * @param interactionSource Reports focus of this slider, if you need to observe it.
 */
@Composable
fun LavaSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: List<Color> = LavaSliderDefaults.Colors,
    trackColor: Color = LavaSliderDefaults.trackColor(colors),
    reducedMotion: Boolean = false,
    interactionSource: MutableInteractionSource? = null
) {
    require(colors.isNotEmpty()) { "LavaSlider: colors must not be empty" }
    require(steps >= 0) { "LavaSlider: steps cannot be negative (provided: $steps)" }
    require(valueRange.start < valueRange.endInclusive) { "LavaSlider: valueRange must not be empty (provided: $valueRange)" }

    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scale = LavaSliderScale(valueRange.start, valueRange.endInclusive, steps)
    val current by rememberUpdatedState(scale.clamp(value))
    val onChange by rememberUpdatedState { fraction: Float ->
        val new = scale.valueAt(fraction)
        if (new != current) onValueChange(new)
    }
    val onFinished by rememberUpdatedState { onValueChangeFinished?.invoke() }

    var isPressed by remember { mutableStateOf(false) }
    // A drop that jumps from step to step flows there. Otherwise it has to stay under the finger.
    val drop = rememberLavaDrop(scale.fractionOf(value), reducedMotion, isHeld = isPressed && steps == 0)
    val swell by animateFloatAsState(if (isPressed && !reducedMotion) 1f else 0f, label = "lava slider")

    val input = if (enabled) {
        Modifier
            .onKeyEvent { event ->
                val fraction = keyTarget(event.key, scale.fractionOf(current), scale.keyStep, isRtl) ?: return@onKeyEvent false
                if (event.type == KeyEventType.KeyDown) onChange(fraction) else if (event.type == KeyEventType.KeyUp) onFinished()
                true
            }
            .focusable(interactionSource = interactions)
            .pointerInput(isRtl) {
                fun moveTo(x: Float) {
                    val inset = InsetDp.dp.toPx()
                    val along = ((x - inset) / (size.width - 2f * inset).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onChange(if (isRtl) 1f - along else along)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    try {
                        // A vertical movement belongs to the page that the slider scrolls with
                        val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        if (drag != null) {
                            isPressed = true
                            moveTo(drag.position.x)
                            horizontalDrag(drag.id) {
                                moveTo(it.position.x)
                                it.consume()
                            }
                            onFinished()
                        } else {
                            val up = currentEvent.changes.firstOrNull { it.id == down.id }
                            if (up != null && !up.pressed && !up.isConsumed) {
                                up.consume()
                                moveTo(up.position.x)
                                onFinished()
                            }
                        }
                    } finally {
                        isPressed = false
                    }
                }
            }
    } else {
        Modifier
    }

    val effects = remember { LavaEffectCache(ControlLight) }
    val headPaint = remember(colors) { LavaDropPaint(colors.first()) }
    val startPaint = remember(colors) { LavaDropPaint(colors[1 % colors.size]) }
    Box(
        modifier
            .semantics {
                if (!enabled) disabled()
                setProgress { target ->
                    val new = scale.valueAt(scale.fractionOf(target))
                    if (enabled && new != current) {
                        onValueChange(new)
                        onFinished()
                        true
                    } else {
                        false
                    }
                }
            }
            .progressSemantics(current, valueRange, steps)
            .then(input)
            .fillMaxWidth()
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .then(if (isFocused) Modifier.border(2.dp, colors.first(), CircleShape) else Modifier)
            .drawBehind {
                val inset = InsetDp.dp.toPx()
                val thickness = TubeDp.dp.toPx()
                val top = (size.height - thickness) / 2f
                val cap = thickness / 2f
                drawRoundRect(trackColor, Offset(inset - cap, top), Size(size.width - 2f * (inset - cap), thickness), CornerRadius(cap))
                // The inner ends of the range need no mark
                for (step in 1..steps) {
                    val x = inset + (size.width - 2f * inset) * step / (steps + 1)
                    drawCircle(colors.first(), 1.5.dp.toPx(), Offset(x, size.height / 2f), alpha = 0.6f)
                }
            }
            .graphicsLayer { renderEffect = effects.forBlobRadius(RadiusDp.dp.toPx()) }
            .drawWithCache {
                val inset = InsetDp.dp.toPx()
                val radius = RadiusDp.dp.toPx()
                val thickness = TubeDp.dp.toPx() * 0.9f
                val isMelted = effects.forBlobRadius(radius) != null
                // One unit long, and stretched to the length of the liquid
                val liquid = Brush.horizontalGradient(listOf(startPaint.color, headPaint.color), startX = 0f, endX = 1f)
                onDrawBehind {
                    @Suppress("UNUSED_VARIABLE") val redrawTick = drop.tick
                    val middle = size.height / 2f
                    fun place(position: Float) = Offset(inset + position * (size.width - 2f * inset), middle)
                    scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                        val head = place(drop.head)
                        val length = head.x - inset
                        if (length > 0f) {
                            drawCircle(startPaint.color, thickness / 2f, Offset(inset, middle))
                            scale(length, 1f, pivot = Offset(inset, middle)) {
                                translate(inset, 0f) {
                                    drawRect(liquid, Offset(0f, middle - thickness / 2f), Size(1f, thickness))
                                }
                            }
                        }
                        drawStretchedDrop(head, place(drop.tail), radius * (1f + 0.18f * swell), headPaint, headPaint, isMelted)
                    }
                }
            }
    )
}

/** Turns places on the slider, from 0 to 1, into the values that can be chosen, and back. */
internal class LavaSliderScale(private val start: Float, private val end: Float, private val steps: Int) {
    /** How far an arrow key moves. */
    val keyStep = if (steps > 0) 1f / (steps + 1) else 0.05f

    fun clamp(value: Float) = if (value.isNaN()) start else value.coerceIn(start, end)

    fun fractionOf(value: Float) = (clamp(value) - start) / (end - start)

    fun valueAt(fraction: Float): Float {
        val inRange = fraction.coerceIn(0f, 1f)
        val snapped = if (steps > 0) (inRange * (steps + 1)).roundToInt() / (steps + 1f) else inRange
        return if (snapped == 1f) end else start + snapped * (end - start)
    }
}

/** Where a key moves the drop, or null if it is not for the slider. */
private fun keyTarget(key: Key, fraction: Float, step: Float, isRtl: Boolean): Float? = when (key) {
    Key.DirectionRight -> if (isRtl) fraction - step else fraction + step
    Key.DirectionLeft -> if (isRtl) fraction + step else fraction - step
    Key.DirectionUp -> fraction + step
    Key.DirectionDown -> fraction - step
    Key.MoveHome -> 0f
    Key.MoveEnd -> 1f
    else -> null
}

private const val InsetDp = 18
private const val TubeDp = 8
private const val RadiusDp = 14
