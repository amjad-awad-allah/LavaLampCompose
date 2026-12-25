package io.github.amjad_awad_allah.lavalamp

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlob
import kotlinx.coroutines.currentCoroutineContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The sides of a [LavaSplitChoice]. */
enum class LavaSplitSide {
    /** The left side, or the right one in a right-to-left layout. */
    START,

    /** The right side, or the left one in a right-to-left layout. */
    END
}

/**
 * Colors of a [LavaSplitChoice]. [LavaSplitChoiceDefaults.colors] derives legible ones from any two palettes; colors
 * passed here are used as they are.
 *
 * @param start Colors of the liquid on the start side. Must not be empty; more than three are ignored.
 * @param end Colors of the liquid on the end side. Must not be empty; more than three are ignored.
 * @param startContent Color handed to the content of the start side.
 * @param endContent Color handed to the content of the end side.
 */
@Immutable
class LavaSplitChoiceColors(start: List<Color>, end: List<Color>, val startContent: Color, val endContent: Color) {
    val start: List<Color> = start.toList()
    val end: List<Color> = end.toList()

    init {
        require(start.isNotEmpty() && end.isNotEmpty()) { "LavaSplitChoiceColors: start and end must not be empty" }
    }

    override fun equals(other: Any?): Boolean =
        this === other || other is LavaSplitChoiceColors && start == other.start && end == other.end &&
            startContent == other.startContent && endContent == other.endContent

    override fun hashCode(): Int =
        ((start.hashCode() * 31 + end.hashCode()) * 31 + startContent.hashCode()) * 31 + endContent.hashCode()
}

/** Default values of [LavaSplitChoice]. */
object LavaSplitChoiceDefaults {
    /** Soft mint, for yes. */
    val StartColors: List<Color> = listOf(Color(0xFF4FD1A5), Color(0xFF8CEBCB), Color(0xFF35BFA3))

    /** Warm coral, for no. */
    val EndColors: List<Color> = listOf(Color(0xFFFF8A80), Color(0xFFFFB199), Color(0xFFF76C7C))

    /** Leans the border, by about 20 degrees if the component is as high as it is wide. */
    const val Slant: Float = 0.36f

    /**
     * Builds colors from a palette for each side. They are darkened or lightened as far as needed for the content to
     * stay readable wherever the liquid flows.
     *
     * @param startContent Color for text and icons on the start side. Black or white, whichever needs less adjustment, if
     * not given.
     * @param endContent The same for the end side.
     */
    fun colors(
        start: List<Color> = StartColors,
        end: List<Color> = EndColors,
        startContent: Color = legibleContentColor(start),
        endContent: Color = legibleContentColor(end)
    ): LavaSplitChoiceColors = LavaSplitChoiceColors(
        start = start.map { it.legibleBehind(startContent) },
        end = end.map { it.legibleBehind(endContent) },
        startContent = startContent,
        endContent = endContent
    )
}

/**
 * A choice between two things that must not happen by accident, such as answering or declining a call: two liquids side
 * by side that touch along a flowing border and exchange drops across it.
 *
 * Dragging from one side towards the other pulls a drop into the other liquid, which flows back past it. Once it is
 * far enough in, both liquids mix, and the chosen one floods the rest. Letting go earlier pulls the drop back. A tap only
 * moves the liquid.
 *
 * ```
 * var choice by remember { mutableStateOf<LavaSplitSide?>(null) }
 * LavaSplitChoice(
 *     choice = choice,
 *     onChoose = { choice = it },
 *     modifier = Modifier.fillMaxWidth().height(280.dp),
 *     start = { color -> Text("Answer", color = color) },
 *     end = { color -> Text("Decline", color = color) }
 * )
 * ```
 *
 * It takes all the space that the [modifier] allows, and needs a limited height. The liquid moves for as long as the
 * choice is open, and rests afterwards. On API 30 and lower it has a plain edge.
 *
 * @param choice The chosen side, or `null` while the choice is open. Set it back to `null` to ask again.
 * @param onChoose Called once a side is chosen, by dragging, with the keyboard, or by an accessibility service. The
 * liquid flows back if [choice] stays the same.
 * @param modifier Size and place. Use `Modifier.clip` for rounded corners.
 * @param colors See [LavaSplitChoiceDefaults.colors] for legible colors from two palettes.
 * @param slant How much further towards the end side the border is at the top than at the bottom, in widths of the
 * component. 0 for an upright one, negative to lean the other way.
 * @param surfaceDip Gives the liquids a surface of their own instead of filling the space to the top. It slopes down from
 * both ends to where the liquids meet, by this many widths of the component. 0 for no surface.
 * @param reducedMotion Calms the liquid, for users who are sensitive to motion. It stands still, and still follows the
 * finger, if animations are turned off in the system settings.
 * @param start Icon and label of the start side, one below the other. Receives the color to draw them in. Screen
 * readers read it as the name of a button.
 * @param end The same for the end side.
 */
@Composable
fun LavaSplitChoice(
    choice: LavaSplitSide?,
    onChoose: (LavaSplitSide) -> Unit,
    modifier: Modifier = Modifier,
    colors: LavaSplitChoiceColors = LavaSplitChoiceDefaults.colors(),
    slant: Float = LavaSplitChoiceDefaults.Slant,
    surfaceDip: Float = 0f,
    reducedMotion: Boolean = false,
    start: @Composable ColumnScope.(contentColor: Color) -> Unit,
    end: @Composable ColumnScope.(contentColor: Color) -> Unit
) {
    val motion = remember(slant) { LavaSplitMotion(choice, slant) }
    val isMirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    val currentChoice by rememberUpdatedState(choice)
    val currentOnChoose by rememberUpdatedState(onChoose)
    val haptics = LocalHapticFeedback.current
    val choose = remember {
        { side: LavaSplitSide -> if (currentChoice == null) currentOnChoose(side) }
    }
    Motion(motion, choice, reducedMotion)

    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { motion.middleY = it.height / 2f / it.width.coerceAtLeast(1) }
            .pointerInput(motion, isMirrored) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    if (currentChoice != null) return@awaitEachGesture
                    val unit = size.width.coerceAtLeast(1).toFloat()
                    val border = motion.edge(down.position.y / unit, true)
                    val isLeft = down.position.x / unit < if (isMirrored) 1f - border else border
                    val towardsOther = if (isLeft) 1f else -1f
                    motion.press(if (isLeft != isMirrored) LavaSplitSide.START else LavaSplitSide.END, down.position.y / unit)
                    try {
                        var origin = 0f
                        var isDone = false
                        // A vertical movement belongs to the page around it
                        val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                            change.consume()
                            origin = change.position.x - overSlop
                        }
                        if (drag != null) {
                            horizontalDrag(drag.id) { change ->
                                change.consume()
                                if (isDone) return@horizontalDrag
                                val distance = (change.position.x - origin) * towardsOther / unit
                                val y = change.position.y.coerceIn(0f, size.height.toFloat()) / unit
                                val chosen = motion.drag(distance, y) ?: return@horizontalDrag
                                isDone = true
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                choose(chosen)
                            }
                        } else {
                            // Shows where to pull: the liquid gathers until the finger lifts
                            while (currentEvent.changes.any { it.pressed && !it.isConsumed }) awaitPointerEvent()
                        }
                    } finally {
                        motion.release()
                    }
                }
            }
    ) {
        Liquids(motion, colors, Modifier.matchParentSize().then(if (surfaceDip > 0f) Modifier.liquidSurface(motion, surfaceDip) else Modifier))
        Row(Modifier.matchParentSize()) {
            Side(motion, LavaSplitSide.START, choice, isMirrored, choose, colors.startContent, start)
            Side(motion, LavaSplitSide.END, choice, isMirrored, choose, colors.endContent, end)
        }
    }
}

@Composable
private fun Motion(motion: LavaSplitMotion, choice: LavaSplitSide?, isCalm: Boolean) {
    val calm by rememberUpdatedState(isCalm)
    LaunchedEffect(motion, choice) {
        motion.moveTo(choice)
        val timeScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        if (timeScale == 0f) {
            motion.snapToTarget()
            return@LaunchedEffect
        }
        var last = withInfiniteAnimationFrameNanos { it }
        while (!motion.isCovered) {
            withInfiniteAnimationFrameNanos { now ->
                motion.step((now - last) / 1_000_000_000f / timeScale, calm)
                last = now
            }
        }
    }
}

/** Content of one side. It stays in the middle of its liquid, and leaves with it. */
@Composable
private fun RowScope.Side(
    motion: LavaSplitMotion,
    side: LavaSplitSide,
    choice: LavaSplitSide?,
    isMirrored: Boolean,
    onChoose: (LavaSplitSide) -> Unit,
    contentColor: Color,
    content: @Composable ColumnScope.(contentColor: Color) -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val isOpen = choice == null
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer {
                @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
                // The middle of a side moves half as far as the border. This layer is half as wide as the component.
                translationX = (motion.level.coerceIn(0f, 1f) - 0.5f) * size.width * if (isMirrored) -1f else 1f
                val share = if (side == LavaSplitSide.START) motion.level else 1f - motion.level
                // Makes room for the drop of the other side
                val isGiving = motion.choice != side && motion.pull != 0f && (motion.pull < 0f) == (side == LavaSplitSide.START)
                val pressure = if (isGiving) abs(motion.pull) / LavaSplitMotion.REACH else 0f
                alpha = (share * 3f).coerceIn(0f, 1f) * (1f - pressure).coerceAtLeast(0f)
            }
            .then(
                if (isOpen || choice == side) {
                    Modifier.semantics(mergeDescendants = true) {
                        role = Role.Button
                        if (isOpen) onClick { onChoose(side); true } else disabled()
                    }
                } else {
                    Modifier.clearAndSetSemantics {} // Flooded by the other side
                }
            )
            .onKeyEvent { event ->
                val isClick = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter || event.key == Key.Spacebar
                if (isClick && event.type == KeyEventType.KeyUp) onChoose(side)
                isClick
            }
            .focusable(enabled = isOpen, interactionSource = interactions)
            .then(if (isFocused) Modifier.border(3.dp, contentColor, RoundedCornerShape(24.dp)) else Modifier)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content(contentColor)
    }
}

@Composable
private fun Liquids(motion: LavaSplitMotion, colors: LavaSplitChoiceColors, modifier: Modifier) {
    val effects = remember { LavaEffectCache(LegibleLight) }
    Box(
        modifier
            // The end side fills everything behind the start side, so that the two always touch
            .drawWithCache {
                val liquid = LavaSplitLiquid(colors.end, 0.75f, size)
                val shine = LavaRenderer.blobBrush(colors.end[0].lit())
                onDrawBehind {
                    @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
                    scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                        drawRect(liquid.body)
                        drawCurrents(liquid, motion.time)
                        // Its drops show through holes in the start side. A light in them makes them look round.
                        motion.forEachDrop { x, y, radius, side ->
                            val depth = (motion.edge(y, true) - x) / radius
                            if (side == LavaSplitSide.END && depth > 0f) {
                                val unit = size.width
                                val lightRadius = radius * 0.65f * depth.coerceAtMost(1f)
                                drawBlob(shine, (x + radius * 0.2f) * unit, (y - radius * 0.25f) * unit, lightRadius * unit)
                            }
                        }
                    }
                }
            }
            .graphicsLayer {
                renderEffect = effects.forBlobRadius(size.width * LavaSplitMotion.MELT_RADIUS)
                compositingStrategy = CompositingStrategy.Offscreen // The holes must not reach through to what is behind
            }
            .drawWithCache {
                val liquid = LavaSplitLiquid(colors.start, 0.25f, size)
                val startPaint = LavaDropPaint(colors.start[0])
                val endPaint = LavaDropPaint(colors.end[0])
                val path = Path()
                onDrawBehind {
                    @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
                    val isMelted = effects.forBlobRadius(size.width * LavaSplitMotion.MELT_RADIUS) != null
                    scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                        drawStartSide(liquid, path, motion.time) { motion.edge(it, isMelted) }
                        motion.forEachDrop { x, y, radius, side ->
                            val at = Offset(x, y) * size.width
                            if (side == LavaSplitSide.START || !isMelted) {
                                val paint = if (side == LavaSplitSide.START) startPaint else endPaint
                                drawDrop(paint, at, radius * size.width, isMelted)
                            } else {
                                // A hole that shows the end side, and melts with the edges around it. A soft one would
                                // leave a wide shadow.
                                drawCircle(Color.Black, radius * size.width * SOLID_SCALE, at, blendMode = BlendMode.DstOut)
                            }
                        }
                    }
                }
            }
    )
}

/** Cuts the liquids off at their surface, and puts a light on it. */
private fun Modifier.liquidSurface(motion: LavaSplitMotion, dip: Float) = drawWithCache {
    val outline = Path()
    val shine = Stroke(3.dp.toPx())
    onDrawWithContent {
        @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
        outline.rewind()
        outline.moveTo(-size.width, 2f * size.height)
        for (i in -2..SURFACE_SEGMENTS + 2) {
            val x = i / SURFACE_SEGMENTS.toFloat()
            outline.lineTo(x * size.width, motion.surface(if (layoutDirection == LayoutDirection.Rtl) 1f - x else x, dip) * size.width)
        }
        outline.lineTo(2f * size.width, 2f * size.height)
        outline.close()
        clipPath(outline) {
            this@onDrawWithContent.drawContent()
            drawPath(outline, Color.White.copy(alpha = 0.35f), style = shine)
        }
    }
}

private class LavaSplitLiquid(colors: List<Color>, val middle: Float, size: Size) {
    val body: Brush = Brush.verticalGradient(listOf(colors[0], colors[2 % colors.size]), endY = size.height)
    val currents: List<Brush> = List(CURRENTS) {
        val color = colors[(it + 1) % colors.size]
        Brush.radialGradient(
            0f to color, 0.4f to color.copy(alpha = 0.65f), 1f to color.copy(alpha = 0f),
            center = Offset.Zero, radius = 1f
        )
    }
}

private inline fun DrawScope.drawStartSide(liquid: LavaSplitLiquid, path: Path, time: Float, edge: (y: Float) -> Float) {
    val width = size.width
    val overlap = width * LavaSplitMotion.MELT_RADIUS
    val outer = -width // Far enough outside for the edge effects not to be seen
    path.rewind()
    path.moveTo(outer, -overlap)
    val segments = (size.height / width * SEGMENTS_PER_WIDTH).toInt().coerceIn(MIN_SEGMENTS, MAX_SEGMENTS)
    for (i in 0..segments) {
        val y = i / segments.toFloat() * (size.height + 2f * overlap) - overlap
        path.lineTo(edge(y / width) * width, y)
    }
    path.lineTo(outer, size.height + overlap)
    path.close()
    drawPath(path, liquid.body)
    clipPath(path) { drawCurrents(liquid, time) }
}

private fun DrawScope.drawCurrents(liquid: LavaSplitLiquid, time: Float) {
    for (i in 0 until CURRENTS) {
        val phase = time * 0.4f + i * 2.1f
        drawBlob(
            brush = liquid.currents[i],
            x = (liquid.middle + 0.2f * sin(phase * 1.1f + i)) * size.width,
            y = (0.5f + 0.42f * cos(phase * 0.7f + i * 2f)) * size.height,
            radius = size.width * 0.34f
        )
    }
}

private fun Color.lit() = Color(
    red = (red * 1.4f + 0.06f).coerceAtMost(1f),
    green = (green * 1.4f + 0.06f).coerceAtMost(1f),
    blue = (blue * 1.4f + 0.06f).coerceAtMost(1f)
)

private const val SURFACE_SEGMENTS = 48
private const val CURRENTS = 3
private const val SEGMENTS_PER_WIDTH = 60
private const val MIN_SEGMENTS = 40
private const val MAX_SEGMENTS = 160
