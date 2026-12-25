package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrain
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.currentCoroutineContext
import kotlin.math.abs
import kotlin.math.roundToInt

/** Default values of [LavaPinField]. */
object LavaPinFieldDefaults {
    /** The lava colors, across the cells. */
    val Colors: List<Color> = LavaLampStyle.CYBERPUNK.colors
    val ErrorColor: Color = Color(0xFFFF1744)
}

/**
 * A field for a PIN or a one-time code: a drop falls into a cell with each digit. The drops of a complete code melt
 * together, and those of a wrong one part and shake.
 *
 * ```
 * var pin by remember { mutableStateOf("") }
 * LavaPinField(value = pin, onValueChange = { pin = it }, isError = pin.length == 4 && !isRight(pin))
 * ```
 *
 * It opens the number keyboard of the system, and also takes digits that are pasted or filled in. It only draws new
 * frames while the liquid moves. On API 30 and lower the drops have plain edges.
 *
 * @param value The digits so far. Anything after the first [length] characters is ignored.
 * @param onValueChange Called with the new digits, never with anything else and never with more than [length].
 * @param modifier Place of the field, and focus. Its size follows from [length], and its cells shrink if that is wider
 * than the space for it. Name the field for screen readers with `Modifier.semantics { contentDescription = "PIN" }`.
 * @param length Number of digits.
 * @param enabled When false, the field takes no input and is shown faded.
 * @param readOnly Shows no keyboard and takes no input, for a screen with its own number keys. The next cell is always
 * marked then.
 * @param isError Shakes the drops once when it becomes true, and colors them in [errorColor] for as long as it is.
 * @param showDigits Shows the digits on their drops, for codes that are no secret.
 * @param colors Colors of the drops from the first cell to the last. Must not be empty.
 * @param reducedMotion Lets the drops grow in place instead of falling, without splashing or shaking, for users who are
 * sensitive to motion. They are there at once if animations are turned off in the system settings.
 * @param interactionSource Reports focus of this field, if you need to observe it.
 */
@Composable
fun LavaPinField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 4,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    showDigits: Boolean = false,
    colors: List<Color> = LavaPinFieldDefaults.Colors,
    errorColor: Color = LavaPinFieldDefaults.ErrorColor,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    reducedMotion: Boolean = false,
    interactionSource: MutableInteractionSource? = null
) {
    require(length > 0) { "LavaPinField: length must be positive (provided: $length)" }
    require(colors.isNotEmpty()) { "LavaPinField: colors must not be empty" }

    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val digits = value.take(length)
    val motion = rememberPinMotion(length, digits.length, isError, reducedMotion)
    val cellColors = remember(colors, length) {
        List(length) { colorAt(colors, if (length == 1) 0f else it / (length - 1f)) }
    }

    BasicTextField(
        // The cursor stays at the end, where the next drop falls
        value = TextFieldValue(digits, TextRange(digits.length)),
        onValueChange = { new ->
            val accepted = new.text.filter { it.isDigit() }.map { it.digitToInt() }.joinToString("").take(length)
            if (accepted != digits) onValueChange(accepted)
        },
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
        cursorBrush = SolidColor(Color.Transparent),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = true,
        visualTransformation = if (showDigits) VisualTransformation.None else PasswordVisualTransformation(),
        interactionSource = interactions
    ) { textField ->
        // Digits are read from left to right in every language
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                Modifier
                    .cells(length)
                    .alpha(if (enabled) 1f else 0.5f)
            ) {
                Box(Modifier.alpha(0f)) { textField() }
                Drops(motion, cellColors, errorColor, digits.length.takeIf { enabled && (isFocused || readOnly) }, Modifier.matchParentSize())
                if (showDigits) {
                    Digits(digits, motion, if (isError) List(length) { errorColor } else cellColors, Modifier.align(Alignment.BottomStart).fillMaxWidth())
                }
            }
        }
    }
}

/** Gives the content exactly the size of the cells, which are narrower than [CellWidth] where that does not fit. */
private fun Modifier.cells(count: Int) = layout { measurable, constraints ->
    var width = (CellWidth.toPx() * count).roundToInt()
    if (constraints.hasBoundedWidth) width = width.coerceAtMost(constraints.maxWidth)
    val height = (width * HEIGHT_IN_CELLS / count).roundToInt()
    val content = measurable.measure(Constraints.fixed(width, height))
    val outer = constraints.constrain(IntSize(width, height))
    layout(outer.width, outer.height) { content.place(0, outer.height - height) }
}

/** Only to be seen. Screen readers read the text field. */
@Composable
private fun Digits(digits: String, motion: LavaPinMotion, colors: List<Color>, modifier: Modifier) {
    Row(modifier.clearAndSetSemantics {}) {
        colors.forEachIndexed { index, color ->
            Box(
                modifier = Modifier.weight(1f).aspectRatio(1f).graphicsLayer {
                    @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
                    translationX = motion.shake * size.width
                    translationY = motion.drops[index].y * size.width
                    scaleX = size.width / CellWidth.toPx()
                    scaleY = scaleX
                    alpha = motion.drops[index].size
                },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = digits.getOrNull(index)?.toString().orEmpty(),
                    style = TextStyle(
                        color = legibleContentColor(listOf(color)),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun rememberPinMotion(length: Int, count: Int, isError: Boolean, isCalm: Boolean): LavaPinMotion {
    val motion = remember(length) { LavaPinMotion(length, count) }
    val calm = remember { booleanArrayOf(isCalm) }
    SideEffect {
        calm[0] = isCalm
        motion.update(count, isError)
    }
    // One loop for as long as anything moves. New digits are picked up by it.
    LaunchedEffect(motion, motion.isSettled) {
        val timeScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        if (timeScale == 0f) motion.snapToTarget()
        var last = if (motion.isSettled) 0L else withFrameNanos { it }
        while (!motion.isSettled) {
            withFrameNanos { now ->
                motion.step((now - last) / 1_000_000_000f / timeScale, calm[0])
                last = now
            }
        }
    }
    return motion
}

/** @param activeCell the cell that the next drop falls into, `null` without focus. */
@Composable
private fun Drops(
    motion: LavaPinMotion,
    colors: List<Color>,
    errorColor: Color,
    activeCell: Int?,
    modifier: Modifier
) {
    val effects = remember { LavaEffectCache(ControlLight) }
    val paints = remember(colors) { colors.map { LavaDropPaint(it) } }
    val errorPaint = remember(errorColor) { LavaDropPaint(errorColor) }

    fun DrawScope.cellCenter(index: Int, shift: Float): Offset {
        val cell = size.width / colors.size
        return Offset((index + 0.5f + shift) * cell, size.height - cell / 2f)
    }

    Box(
        modifier.drawBehind {
            @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
            val cell = size.width / colors.size
            colors.forEachIndexed { index, own ->
                val color = lerp(own, errorColor, motion.alarm)
                val center = cellCenter(index, motion.shake)
                val isActive = index == activeCell
                val line = if (isActive) 2.5.dp.toPx() else 1.5.dp.toPx()
                drawCircle(color.copy(alpha = 0.16f), cell * RING_RADIUS, center)
                drawCircle(color.copy(alpha = if (isActive) 1f else 0.5f), cell * RING_RADIUS - line / 2f, center, style = Stroke(line))
            }
        }
    )
    Box(
        modifier
            .graphicsLayer { renderEffect = effects.forBlobRadius(size.width / colors.size * DROP_RADIUS) }
            .drawBehind {
                @Suppress("UNUSED_VARIABLE") val redrawTick = motion.tick
                val cell = size.width / colors.size
                val radius = cell * DROP_RADIUS
                val isMelted = effects.forBlobRadius(radius) != null
                fun paint(index: Int) = when (motion.alarm) {
                    0f -> paints[index]
                    1f -> errorPaint
                    else -> LavaDropPaint(lerp(colors[index], errorColor, motion.alarm))
                }
                motion.drops.forEachIndexed { index, drop ->
                    if (drop.size == 0f) return@forEachIndexed
                    val paint = paint(index)
                    val home = cellCenter(index, motion.shake)
                    val head = home + Offset(0f, drop.y * cell)
                    val tail = head - Offset(0f, (abs(drop.velocity) * 0.05f).coerceAtMost(0.35f) * cell * if (drop.velocity < 0f) -1f else 1f)
                    drawStretchedDrop(head, tail, radius * drop.size, paint, paint, isMelted)
                    drawSplash(drop.splashTime, home, cell, paint, isMelted)
                    if (motion.union > 0f && index > 0) {
                        val bridge = (cellCenter(index - 1, motion.shake) + home) / 2f
                        drawDrop(paint, bridge, radius * 0.8f * motion.union, isMelted)
                    }
                }
            }
    )
}

/** Droplets that jump up where a drop has landed, and fall back. */
private fun DrawScope.drawSplash(time: Float, center: Offset, cell: Float, paint: LavaDropPaint, isMelted: Boolean) {
    if (time >= LavaPinMotion.SPLASH_SECONDS) return
    val fraction = time / LavaPinMotion.SPLASH_SECONDS
    for (side in intArrayOf(-1, 1)) {
        val at = center + Offset(side * (0.2f + 0.3f * fraction), -0.25f - 1.8f * fraction * (1f - fraction)) * cell
        drawDrop(paint, at, cell * 0.2f * (1f - fraction * fraction), isMelted)
    }
}

/** Of a cell with enough space. */
private val CellWidth = 52.dp

/** The cells are at the bottom, with space above for the drops to fall. */
private const val HEIGHT_IN_CELLS = 1.7f
private const val RING_RADIUS = 0.42f
private const val DROP_RADIUS = 0.38f
