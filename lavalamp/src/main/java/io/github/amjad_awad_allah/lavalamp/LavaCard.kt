package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlob
import kotlinx.coroutines.currentCoroutineContext
import kotlin.random.Random

/**
 * Colors of a [LavaCard]. [LavaCardDefaults.colors] derives legible ones from any palette; colors passed here are used
 * as they are.
 *
 * @param container Color behind the liquid.
 * @param blobs Colors handed out to the blobs in turn. Must not be empty.
 * @param content Color handed to the content of the card.
 */
@Immutable
class LavaCardColors(
    val container: Color,
    blobs: List<Color>,
    val content: Color
) {
    val blobs: List<Color> = blobs.toList()

    init {
        require(blobs.isNotEmpty()) { "LavaCardColors: blobs must not be empty" }
    }

    override fun equals(other: Any?): Boolean =
        this === other || other is LavaCardColors &&
            container == other.container && blobs == other.blobs && content == other.content

    override fun hashCode(): Int = (container.hashCode() * 31 + blobs.hashCode()) * 31 + content.hashCode()
}

/** Default values of [LavaCard]. */
object LavaCardDefaults {
    val Shape: Shape = RoundedCornerShape(20.dp)
    val ContentPadding: PaddingValues = PaddingValues(20.dp)

    /**
     * Builds card colors from [palette], for example the colors of the app theme. The liquid is darkened or lightened
     * as far as needed for text to stay readable wherever it flows, and is calmer than that of a [LavaButton].
     *
     * @param content Color for text and icons. Black or white, whichever needs less adjustment, if not given.
     */
    fun colors(
        palette: List<Color> = LavaLampStyle.CYBERPUNK.colors,
        content: Color = legibleContentColor(palette)
    ): LavaCardColors = cache.getOrCompute(palette, content) { colors ->
        val legible = colors.map { it.legibleBehind(content) }
        val container = containerBehind(legible, content)
        LavaCardColors(container = container, blobs = legible.map { lerp(it, container, 0.3f) }, content = content)
    }

    private val cache = LavaPaletteCache<LavaCardColors>()
}

/**
 * A card with slow liquid behind its content. It takes its size from the content unless [modifier] sets one.
 *
 * The liquid does not react to touch or tilt. It stops while the card is scrolled off the screen or the app is in the
 * background. On API 30 and lower the blobs overlap softly instead of melting together.
 *
 * ```
 * LavaCard(Modifier.fillMaxWidth()) { contentColor -> Text("Balance", color = contentColor) }
 * ```
 *
 * @param shape Outline that the card is clipped to.
 * @param colors See [LavaCardDefaults.colors] for legible colors from a palette.
 * @param quality Balance between looks and battery, at no more than 30 frames per second. [LavaQuality.AUTO] starts with
 * [LavaQuality.MEDIUM] here.
 * @param reducedMotion Shows the liquid as a still picture, for users who are sensitive to motion. The same happens if
 * animations are turned off in the system settings.
 * @param content Shown in a column on top of the liquid. Receives the color to draw text and icons in.
 */
@Composable
fun LavaCard(
    modifier: Modifier = Modifier,
    shape: Shape = LavaCardDefaults.Shape,
    colors: LavaCardColors = LavaCardDefaults.colors(),
    contentPadding: PaddingValues = LavaCardDefaults.ContentPadding,
    quality: LavaQuality = LavaQuality.AUTO,
    reducedMotion: Boolean = false,
    content: @Composable ColumnScope.(contentColor: Color) -> Unit
) {
    Box(modifier.clip(shape).background(colors.container), propagateMinConstraints = true) {
        CardLiquid(colors.blobs, quality, isMoving = !reducedMotion, Modifier.matchParentSize())
        Column(Modifier.padding(contentPadding)) { content(colors.content) }
    }
}

@Composable
private fun CardLiquid(colors: List<Color>, quality: LavaQuality, isMoving: Boolean, modifier: Modifier) {
    val governor = rememberLavaQualityGovernor(isActive = quality == LavaQuality.AUTO)
    val level = when {
        quality != LavaQuality.AUTO -> quality
        // Full resolution is hardly visible on liquid this calm, but adds up in a list of cards
        governor.level == LavaQuality.HIGH -> LavaQuality.MEDIUM
        else -> governor.level
    }
    var isOnScreen by remember { mutableStateOf(false) }
    val seconds = rememberCardClock(isRunning = isMoving && isOnScreen, level, governor)

    val brushes = remember(colors) { List(LavaCardMotion.BLOB_COUNT) { LavaRenderer.blobBrush(colors[it % colors.size]) } }
    val hasLight = level != LavaQuality.LOW
    val effects = remember(hasLight) { LavaEffectCache(LegibleLight.copy(enabled = hasLight)) }
    val scale = level.renderScale

    Box(
        modifier
            .onGloballyPositioned { isOnScreen = !it.boundsInWindow().isEmpty }
            .renderAt(scale)
            .graphicsLayer { renderEffect = effects.forBlobRadius(largestRadius(size, scale)) }
            .drawBehind {
                val radius = largestRadius(size, scale)
                for (i in 0 until LavaCardMotion.BLOB_COUNT) {
                    drawBlob(
                        brush = brushes[i],
                        x = LavaCardMotion.x(i, seconds.floatValue) * size.width,
                        y = LavaCardMotion.y(i, seconds.floatValue) * size.height,
                        radius = LavaCardMotion.radius(i) * radius
                    )
                }
            }
    )
}

/** In proportion to the card, within limits. [size] is that of the picture, which is drawn at [scale]. */
private fun Density.largestRadius(size: Size, scale: Float): Float =
    (size.minDimension * 0.27f).coerceIn(18.dp.toPx() * scale, 46.dp.toPx() * scale)

/** Seconds that the liquid has been moving. Requests no frames unless [isRunning] and the app is visible. */
@Composable
private fun rememberCardClock(isRunning: Boolean, level: LavaQuality, governor: LavaQualityGovernor): FloatState {
    // Cards in a list should not all look the same
    val seconds = remember { mutableFloatStateOf(Random.nextFloat() * 600f) }
    val fps by rememberUpdatedState(level.maxFps.coerceAtMost(CARD_FPS))
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(isRunning, lifecycleOwner) {
        if (!isRunning || currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            runFrameLoop({ fps }, governor, isShared = true) { elapsedSeconds -> seconds.floatValue += elapsedSeconds }
        }
    }
    return seconds
}

private const val CARD_FPS = 30
