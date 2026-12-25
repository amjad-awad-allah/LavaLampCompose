package io.github.amjad_awad_allah.lavalamp

import androidx.annotation.IntRange
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlob
import kotlinx.coroutines.currentCoroutineContext
import kotlin.math.abs

/** Where the liquid of a [LavaTransition] flows. */
enum class LavaTransitionDirection {
    /** Rises from the bottom and leaves at the top. Fits opening a screen. */
    UP,

    /** Falls from the top and leaves at the bottom. Fits going back. */
    DOWN
}

/** Default values of [LavaTransition]. */
object LavaTransitionDefaults {
    /** Colors used when none are given. */
    val Colors: List<Color> = LavaLampStyle.CYBERPUNK.colors

    /** Long enough to see the liquid, short enough not to wait for it. */
    const val DurationMillis: Int = 900
}

/**
 * Changes from one screen to the next behind a wave of liquid: it covers the old content, and uncovers the new one.
 *
 * Only one of the two is in the composition at any time, because they are exchanged while the liquid hides them. A new
 * [targetState] during the transition is picked up without a jump: the liquid turns around if it has to. Touches on the
 * content are ignored until most of the new one is visible.
 *
 * ```
 * LavaTransition(targetState = screen) { current ->
 *     when (current) {
 *         Screen.HOME -> HomeScreen()
 *         Screen.DETAILS -> DetailsScreen()
 *     }
 * }
 * ```
 *
 * @param targetState What to show. The first one appears without a transition, every change of it starts one.
 * @param modifier Size and place of the content and the liquid.
 * @param colors Colors of the liquid from the left to the right. Must not be empty. Always drawn opaque.
 * @param direction Where the liquid flows. A change during a transition applies to the next one.
 * @param durationMillis Length of the whole transition. Follows the system's animation scale.
 * @param reducedMotion Fades the old content out and the new one in instead, for users who are sensitive to motion. The
 * content changes at once if animations are turned off in the system settings.
 * @param contentKey Tells which states show the same screen. A change between states with an equal key updates the
 * content in place, without a transition.
 * @param content Shows the state that is passed to it, which is the old one until the liquid covers it.
 */
@Composable
fun <T> LavaTransition(
    targetState: T,
    modifier: Modifier = Modifier,
    colors: List<Color> = LavaTransitionDefaults.Colors,
    direction: LavaTransitionDirection = LavaTransitionDirection.UP,
    @IntRange(from = 1) durationMillis: Int = LavaTransitionDefaults.DurationMillis,
    reducedMotion: Boolean = false,
    contentKey: (targetState: T) -> Any? = { it },
    content: @Composable (targetState: T) -> Unit
) {
    require(colors.isNotEmpty()) { "LavaTransition: colors must not be empty" }
    require(durationMillis > 0) { "LavaTransition: durationMillis must be positive, but is $durationMillis" }

    val holder = remember { LavaTransitionHolder(targetState) }
    val targetKey = contentKey(targetState)
    val isShown = contentKey(holder.shown) == targetKey
    val target by rememberUpdatedState(targetState)
    val nextDirection by rememberUpdatedState(direction)
    val duration by rememberUpdatedState(if (reducedMotion) durationMillis.coerceAtMost(FADE_MILLIS) else durationMillis)

    // The old content is shown with its latest state while it is being covered
    if (isShown) SideEffect { holder.shown = targetState }
    LaunchedEffect(targetKey) {
        holder.run(
            isShown = { contentKey(holder.shown) == targetKey },
            target = { target },
            direction = { nextDirection },
            duration = { duration / 1000f }
        )
    }

    Box(modifier, propagateMinConstraints = true) {
        Box(
            // Also without a transition, so that the content keeps its place in the composition
            modifier = Modifier.graphicsLayer {
                alpha = if (reducedMotion && holder.isRunning) abs(2f * holder.progress - 1f) else 1f
            },
            propagateMinConstraints = true
        ) {
            val current = if (isShown) targetState else holder.shown
            key(contentKey(current)) { content(current) }
        }
        if (holder.isRunning && !reducedMotion) Liquid(holder, colors, Modifier.matchParentSize())
        if (holder.isBlocking) Box(Modifier.matchParentSize().pointerInput(Unit) {})
    }
}

/** What a [LavaTransition] shows right now. */
private class LavaTransitionHolder<T>(initial: T) {
    var shown by mutableStateOf(initial)
    var isRunning by mutableStateOf(false)
        private set

    /** Whether touches would mostly hit content that is hidden or about to go. */
    var isBlocking by mutableStateOf(false)
        private set
    var direction by mutableStateOf(LavaTransitionDirection.UP)
        private set

    /** Only read while drawing, so that frames do not recompose. */
    var progress by mutableFloatStateOf(0f)
        private set

    private val motion = LavaTransitionProgress()

    /** Runs until [target] is shown and the liquid is gone. If cancelled, the next call takes over from there. */
    suspend fun run(
        isShown: () -> Boolean,
        target: () -> T,
        direction: () -> LavaTransitionDirection,
        duration: () -> Float
    ) {
        if (isShown() && !isRunning) return
        val timeScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        if (timeScale == 0f) {
            motion.reset()
            shown = target()
        } else {
            motion.begin()
            if (!isRunning) this.direction = direction()
            publish(isRunning = true)
            var last = withFrameNanos { it }
            do {
                withFrameNanos { now ->
                    // The new content may take long to compose. The liquid waits for it instead of skipping ahead.
                    val seconds = ((now - last) / 1_000_000_000f).coerceAtMost(MAX_STEP_SECONDS)
                    last = now
                    if (motion.step(seconds / (duration() * timeScale), isShown())) shown = target()
                    publish(isRunning = true)
                }
            } while (!isShown() || !motion.isAtRest)
        }
        publish(isRunning = false)
    }

    private fun publish(isRunning: Boolean) {
        progress = motion.value
        this.isRunning = isRunning
        isBlocking = isRunning && motion.value < UNBLOCKED_FROM
    }
}

@Composable
private fun Liquid(holder: LavaTransitionHolder<*>, colors: List<Color>, modifier: Modifier) {
    val opaque = remember(colors) { colors.map { it.copy(alpha = 1f) } }
    val effects = remember { LavaEffectCache(TransitionLight) }
    Box(modifier.clipToBounds()) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    renderEffect = effects.forBlobRadius(size.minDimension * LavaTransitionShape.DROP_RADIUS)
                }
                .drawWithCache {
                    val unit = size.minDimension.coerceAtLeast(1f)
                    val shape = LavaTransitionShape(size.width / unit, size.height / unit)
                    val body = if (opaque.size == 1) Brush.horizontalGradient(opaque + opaque) else Brush.horizontalGradient(opaque)
                    val drops = List(shape.dropCount) {
                        LavaRenderer.blobBrush(colorAt(opaque, shape.dropX(it) / shape.width))
                    }
                    val currents = List(shape.currentCount) {
                        LavaRenderer.blobBrush(colorAt(opaque, (shape.currentX(it, 0.5f) / shape.width + 0.5f) % 1f))
                    }
                    val path = Path()
                    onDrawBehind {
                        val progress = holder.progress
                        scale(1f, if (holder.direction == LavaTransitionDirection.UP) 1f else -1f) {
                            path.rewind()
                            for (i in 0..EDGE_SEGMENTS) {
                                val x = i / EDGE_SEGMENTS.toFloat() * shape.width
                                val y = shape.frontY(x, progress)
                                if (i == 0) path.moveTo(0f, y * unit) else path.lineTo(x * unit, y * unit)
                            }
                            for (i in EDGE_SEGMENTS downTo 0) {
                                val x = i / EDGE_SEGMENTS.toFloat() * shape.width
                                path.lineTo(x * unit, shape.backY(x, progress) * unit)
                            }
                            path.close()
                            drawPath(path, body)
                            for (i in 0 until shape.currentCount) {
                                drawBlob(
                                    brush = currents[i],
                                    x = shape.currentX(i, progress) * unit,
                                    y = shape.currentY(i, progress) * unit,
                                    radius = LavaTransitionShape.CURRENT_RADIUS * unit,
                                    blendMode = BlendMode.SrcAtop // Only where the liquid is
                                )
                            }
                            for (i in 0 until shape.dropCount) {
                                val x = shape.dropX(i) * unit
                                val radius = shape.dropRadius(i) * unit
                                drawBlob(drops[i], x, shape.frontDropY(i, progress) * unit, radius)
                                drawBlob(drops[i], x, shape.backDropY(i, progress) * unit, radius)
                            }
                        }
                    }
                }
        )
    }
}

/** Color of a horizontal gradient through [colors] at [fraction] of its width. */
internal fun colorAt(colors: List<Color>, fraction: Float): Color {
    val place = fraction.coerceIn(0f, 1f) * (colors.size - 1)
    val index = place.toInt().coerceAtMost((colors.size - 2).coerceAtLeast(0))
    return lerp(colors[index], colors[(index + 1).coerceAtMost(colors.lastIndex)], place - index)
}

private val TransitionLight = LavaShaderConfig(specularIntensity = 0.35f)
private const val EDGE_SEGMENTS = 32
private const val FADE_MILLIS = 300
private const val MAX_STEP_SECONDS = 1f / 30f

/** By then the new content is uncovered up to its middle. */
private const val UNBLOCKED_FROM = 0.75f
