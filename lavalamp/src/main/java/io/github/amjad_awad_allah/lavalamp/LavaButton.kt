package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.amjad_awad_allah.lavalamp.LavaRenderer.drawBlob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.collectLatest

/**
 * Colors of a [LavaButton]. [LavaButtonDefaults.colors] derives legible ones from any palette; colors passed here are
 * used as they are.
 *
 * @param container Color behind the liquid.
 * @param blobs Colors handed out to the blobs in turn. Must not be empty.
 * @param content Color handed to the content of the button.
 */
@Immutable
class LavaButtonColors(
    val container: Color,
    blobs: List<Color>,
    val content: Color
) {
    val blobs: List<Color> = blobs.toList()

    init {
        require(blobs.isNotEmpty()) { "LavaButtonColors: blobs must not be empty" }
    }

    override fun equals(other: Any?): Boolean =
        this === other || other is LavaButtonColors &&
            container == other.container && blobs == other.blobs && content == other.content

    override fun hashCode(): Int = (container.hashCode() * 31 + blobs.hashCode()) * 31 + content.hashCode()
}

/** Default values of [LavaButton]. */
object LavaButtonDefaults {
    val Shape: Shape = CircleShape
    val ContentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 12.dp)

    /**
     * Builds button colors from [palette], for example the colors of the app theme. The liquid is darkened or
     * lightened as far as needed for text to stay readable wherever it flows.
     *
     * @param content Color for text and icons. Black or white, whichever needs less adjustment, if not given.
     */
    fun colors(
        palette: List<Color> = LavaLampStyle.CYBERPUNK.colors,
        content: Color = legibleContentColor(palette)
    ): LavaButtonColors {
        val blobs = palette.map { it.legibleBehind(content) }
        val away = if (content.luminance() > 0.18f) Color.Black else Color.White
        return LavaButtonColors(container = lerp(blobs.first(), away, 0.45f), blobs = blobs, content = content)
    }

    private fun legibleContentColor(palette: List<Color>): Color {
        fun score(content: Color) = palette.sumOf { contrast(it, content).coerceAtMost(COMFORTABLE_CONTRAST).toDouble() }
        return if (score(Color.White) >= score(Color.Black)) Color.White else Color.Black
    }

    private fun Color.legibleBehind(content: Color): Color {
        val away = if (content.luminance() > 0.18f) Color.Black else Color.White
        for (percent in 0..100 step 4) {
            val candidate = lerp(this, away, percent / 100f)
            val isLegible = contrast(candidate.lit(BRIGHTEST, SPECULAR), content) >= MIN_CONTRAST &&
                contrast(candidate.lit(DARKEST, 0f), content) >= MIN_CONTRAST
            if (isLegible) return candidate
        }
        return away
    }

    /** What the light of the shader makes of a color. */
    private fun Color.lit(gain: Float, glint: Float) = Color(
        red = (red * gain + glint).coerceAtMost(1f),
        green = (green * gain + glint).coerceAtMost(1f),
        blue = (blue * gain + glint).coerceAtMost(1f)
    )

    /** What WCAG asks for normal text. */
    private const val MIN_CONTRAST = 4.5f
    private const val COMFORTABLE_CONTRAST = 6.5f

    // The range of light that LavaShader puts on the liquid. The highlight is faint to keep text on top readable.
    private const val BRIGHTEST = 1.3f
    private const val DARKEST = 0.8f
    internal const val SPECULAR = 0.06f
}

/** Contrast ratio as defined by WCAG, from 1 to 21. */
internal fun contrast(a: Color, b: Color): Float {
    val first = a.luminance() + 0.05f
    val second = b.luminance() + 0.05f
    return if (first > second) first / second else second / first
}

/**
 * A button filled with liquid that gathers under the finger and swings back when released.
 *
 * It only draws new frames while the liquid moves, so many of them can be on screen at once. On API 30 and lower the
 * blobs overlap softly instead of melting together.
 *
 * ```
 * LavaButton(onClick = { save() }) { contentColor -> Text("Save", color = contentColor) }
 * ```
 *
 * @param onClick Called when the button is clicked by touch, keyboard, or an accessibility service.
 * @param enabled When false, the button cannot be clicked and is shown faded.
 * @param shape Outline that the liquid is clipped to.
 * @param colors See [LavaButtonDefaults.colors] for legible colors from a palette.
 * @param reducedMotion Lets the liquid move slightly and without swinging, for users who are sensitive to motion. It
 * does not move at all if animations are turned off in the system settings.
 * @param interactionSource Reports presses and focus of this button, if you need to observe them.
 * @param content Label and icons in a row. Receives the color to draw them in, since this library does not know the
 * text components of your design system.
 */
@Composable
fun LavaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = LavaButtonDefaults.Shape,
    colors: LavaButtonColors = LavaButtonDefaults.colors(),
    contentPadding: PaddingValues = LavaButtonDefaults.ContentPadding,
    reducedMotion: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.(contentColor: Color) -> Unit
) {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val motion = remember { LavaButtonMotion() }
    SideEffect { motion.isCalm = reducedMotion }

    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .background(colors.container)
            .clickable(interactions, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (isFocused) Modifier.border(3.dp, colors.content, shape) else Modifier)
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp),
        contentAlignment = Alignment.Center,
        propagateMinConstraints = true
    ) {
        Liquid(motion, interactions, colors.blobs, Modifier.matchParentSize())
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            content(colors.content)
        }
    }
}

@Composable
private fun Liquid(
    motion: LavaButtonMotion,
    interactions: MutableInteractionSource,
    colors: List<Color>,
    modifier: Modifier
) {
    val brushes = remember(colors) { List(LavaButtonMotion.MAX_BLOBS) { LavaRenderer.blobBrush(colors[it % colors.size]) } }
    val effects = remember { LavaEffectCache(ButtonLight) }
    // Not state: only read when a press arrives
    val size = remember { arrayOf(IntSize.Zero) }

    LaunchedEffect(motion, interactions) {
        // Every press or release takes over from the motion before it. The collector is idle in between.
        interactions.interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    val height = size[0].height.coerceAtLeast(1).toFloat()
                    val at = interaction.pressPosition
                    if (at.isSpecified) motion.press(at.x / height, at.y / height) else motion.press(motion.aspect / 2f, 0.5f)
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> motion.release()
            }
            motion.runUntilSettled()
        }
    }

    Box(
        modifier
            .onSizeChanged {
                size[0] = it
                motion.resize(it.width / it.height.toFloat())
            }
            .graphicsLayer { renderEffect = effects.forBlobRadius(this.size.height * LavaButtonMotion.MAX_RADIUS) }
            .drawBehind {
                @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
                val unit = this.size.height
                for (i in 0 until motion.count) {
                    drawBlob(brushes[i], motion.x(i) * unit, motion.y(i) * unit, motion.radius(i) * unit)
                }
            }
    )
}

private val ButtonLight = LavaShaderConfig(specularIntensity = LavaButtonDefaults.SPECULAR)

private suspend fun LavaButtonMotion.runUntilSettled() {
    if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) {
        snapToTargets()
        return
    }
    var last = withFrameNanos { it }
    while (!isSettled) {
        val now = withFrameNanos { it }
        step((now - last) / 1_000_000_000f)
        last = now
    }
}
