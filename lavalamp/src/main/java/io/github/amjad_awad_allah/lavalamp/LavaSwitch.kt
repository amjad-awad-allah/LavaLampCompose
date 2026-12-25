package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Default values of [LavaSwitch]. */
object LavaSwitchDefaults {
    /** Colors used when none are given. */
    val Colors: List<Color> = LavaLampStyle.CYBERPUNK.colors

    /** A gray that stands out on light and on dark backgrounds. */
    val UncheckedColor: Color = Color(0xFF85858F)
}

/**
 * A switch whose thumb is a drop: it stretches to the other side, ties off, and pulls the rest after it.
 *
 * ```
 * LavaSwitch(checked = isOn, onCheckedChange = { isOn = it })
 * ```
 *
 * It only draws new frames while the drop moves. On API 30 and lower the drop has a plain edge.
 *
 * @param checked Whether the switch is on.
 * @param onCheckedChange Called with the wanted state when the switch is clicked. Pass null if a row around it handles
 * the click, for example with `Modifier.toggleable`. The switch then takes no more room than it shows.
 * @param enabled When false, the switch cannot be changed and is shown faded.
 * @param colors The first one colors the drop, the second the track when the switch is on. Must not be empty.
 * @param uncheckedColor Color of the drop when the switch is off. The track is a faint tint of it.
 * @param reducedMotion Moves the drop without stretching or swinging, for users who are sensitive to motion. It
 * changes sides at once if animations are turned off in the system settings.
 * @param interactionSource Reports presses and focus of this switch, if you need to observe them.
 */
@Composable
fun LavaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: List<Color> = LavaSwitchDefaults.Colors,
    uncheckedColor: Color = LavaSwitchDefaults.UncheckedColor,
    reducedMotion: Boolean = false,
    interactionSource: MutableInteractionSource? = null
) {
    require(colors.isNotEmpty()) { "LavaSwitch: colors must not be empty" }
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val drop = rememberLavaDrop(if (checked) 1f else 0f, reducedMotion)
    val effects = remember { LavaEffectCache(ControlLight) }
    val paints = remember(colors, uncheckedColor) {
        List(COLOR_STEPS + 1) { LavaDropPaint(lerp(uncheckedColor, colors.first(), it / COLOR_STEPS.toFloat())) }
    }
    val trackOn = colors[1 % colors.size].copy(alpha = 0.45f)
    val trackOff = uncheckedColor.copy(alpha = 0.24f)

    val input = if (onCheckedChange != null) {
        Modifier.toggleable(checked, interactions, indication = null, enabled, Role.Switch, onCheckedChange).size(TrackWidth, 48.dp)
    } else {
        Modifier
    }
    Box(modifier.then(input).alpha(if (enabled) 1f else 0.5f), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(TrackWidth, TrackHeight)
                .then(if (isFocused) Modifier.border(2.dp, colors.first(), CircleShape) else Modifier)
                .drawBehind {
                    @Suppress("UNUSED_VARIABLE") val redrawTick = drop.tick
                    drawRoundRect(lerp(trackOff, trackOn, drop.tail.coerceIn(0f, 1f)), cornerRadius = CornerRadius(size.height / 2f))
                }
                .graphicsLayer { renderEffect = effects.forBlobRadius(size.height * MAX_RADIUS) }
                .drawBehind {
                    @Suppress("UNUSED_VARIABLE") val redrawTick = drop.tick
                    val isOn = drop.head.coerceIn(0f, 1f)
                    val paint = paints[(isOn * COLOR_STEPS).roundToInt()]
                    fun place(position: Float) =
                        Offset(size.height / 2f + position * (size.width - size.height), size.height / 2f)
                    scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                        drawStretchedDrop(
                            head = place(drop.head),
                            tail = place(drop.tail),
                            // Smaller when off, so that color is not the only difference
                            radius = size.height * (MIN_RADIUS + (MAX_RADIUS - MIN_RADIUS) * isOn),
                            headPaint = paint,
                            tailPaint = paint,
                            isMelted = effects.forBlobRadius(size.height * MAX_RADIUS) != null
                        )
                    }
                }
        )
    }
}

/** Light for controls, soft enough for small shapes to keep their color. */
internal val ControlLight = LavaShaderConfig(specularIntensity = 0.35f)

private val TrackWidth = 52.dp
private val TrackHeight = 32.dp
private const val MIN_RADIUS = 0.31f
private const val MAX_RADIUS = 0.43f
private const val COLOR_STEPS = 12
