package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

/**
 * A floating button that splits into drops, one for each action.
 *
 * ```
 * var isOpen by remember { mutableStateOf(false) }
 * LavaFloatingMenu(
 *     isExpanded = isOpen,
 *     onExpandedChange = { isOpen = it },
 *     itemCount = actions.size,
 *     onItemClick = { actions[it].run() },
 *     modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
 *     item = { index, color -> Icon(actions[index].icon, actions[index].name, tint = color) }
 * ) { color -> Icon(Icons.Default.Add, "More actions", tint = color) }
 * ```
 *
 * It always takes the space of the open menu, with the button at the bottom. Touches between the drops and above the
 * closed button reach what is behind it. It only draws new frames while the liquid moves. On API 30 and lower the
 * drops have plain edges.
 *
 * @param isExpanded Whether the drops are out.
 * @param onExpandedChange Called to open or close the menu: by the button, by the Escape key, and after an action was
 * chosen. To close it on a touch elsewhere or on the back gesture, handle those in your screen.
 * @param itemCount Number of actions. Works best with two to five.
 * @param onItemClick Called with the index of the chosen action. The first one is next to the button.
 * @param modifier Place of the menu. Its size is fixed.
 * @param colors See [LavaButtonDefaults.colors] for legible colors from a palette. The button takes the first color of
 * the liquid and the drops the ones after it. The container color is not used.
 * @param reducedMotion Lets the drops come out without stretching or swinging, for users who are sensitive to motion.
 * They are there at once if animations are turned off in the system settings.
 * @param item Icon of an action. Receives the color to draw it in. Needs a content description for screen readers.
 * @param content Icon of the button. Receives the color to draw it in. Needs a content description for screen readers.
 */
@Composable
fun LavaFloatingMenu(
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    itemCount: Int,
    onItemClick: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    colors: LavaButtonColors = LavaButtonDefaults.colors(),
    reducedMotion: Boolean = false,
    item: @Composable BoxScope.(index: Int, contentColor: Color) -> Unit,
    content: @Composable BoxScope.(contentColor: Color) -> Unit
) {
    require(itemCount > 0) { "LavaFloatingMenu: itemCount must be positive (provided: $itemCount)" }

    // The drops leave one after the other
    var released by remember { mutableIntStateOf(if (isExpanded) itemCount else 0) }
    LaunchedEffect(isExpanded, itemCount) {
        val target = if (isExpanded) itemCount else 0
        val timeScale = currentCoroutineContext()[MotionDurationScale]?.scaleFactor ?: 1f
        while (released != target) {
            released = if (released < target) released + 1 else released - 1
            delay((STAGGER_MILLIS * timeScale).toLong())
        }
    }
    // Distance from the button in steps of one drop
    val drops = List(itemCount) { index ->
        key(index) { rememberLavaDrop(if (index < released) index + 1f else 0f, reducedMotion) }
    }

    Box(
        modifier = modifier
            .size(ButtonSize + Margin * 2, ButtonSize + ItemStep * itemCount + Margin * 2)
            .onPreviewKeyEvent { event ->
                val isClosing = isExpanded && event.key == Key.Escape
                if (isClosing && event.type == KeyEventType.KeyUp) onExpandedChange(false)
                isClosing
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Drops(drops, colors.blobs, Modifier.matchParentSize())
        MenuButton(
            size = ButtonSize,
            focusColor = colors.content,
            onClick = { onExpandedChange(!isExpanded) },
            modifier = Modifier.padding(Margin).semantics {
                if (isExpanded) collapse { onExpandedChange(false); true } else expand { onExpandedChange(true); true }
            }
        ) { content(colors.content) }
        drops.forEachIndexed { index, drop ->
            if (isExpanded || index < released || !drop.isSettled) {
                key(index) {
                    MenuButton(
                        size = ItemSize,
                        focusColor = colors.content,
                        isEnabled = isExpanded,
                        onClick = {
                            onItemClick(index)
                            onExpandedChange(false)
                        },
                        modifier = Modifier.padding(Margin).graphicsLayer {
                            @Suppress("UNUSED_VARIABLE") val redrawTick = drop.tick
                            translationY = -(drop.head * ItemStep.toPx() + (ButtonSize - ItemSize).toPx() / 2f)
                            // Not yet to be seen while the drop is part of the button
                            alpha = (drop.head * 2f / (index + 1f) - 0.8f).coerceIn(0f, 1f)
                        }
                    ) { item(index, colors.content) }
                }
            }
        }
    }
}

@Composable
private fun MenuButton(
    size: Dp,
    focusColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val isPressed by interactions.collectIsPressedAsState()
    Box(
        modifier = modifier
            .size(size)
            .clickable(interactions, indication = null, enabled = isEnabled, role = Role.Button, onClick = onClick)
            .then(if (isFocused) Modifier.border(3.dp, focusColor, CircleShape) else Modifier)
            .graphicsLayer {
                scaleX = if (isPressed) 0.85f else 1f
                scaleY = scaleX
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun Drops(drops: List<LavaDropMotion>, colors: List<Color>, modifier: Modifier) {
    val effects = remember { LavaEffectCache(LegibleLight) }
    val paints = remember(colors) { colors.map { LavaDropPaint(it) } }
    Box(
        modifier
            .graphicsLayer { renderEffect = effects.forBlobRadius(ItemSize.toPx() / 2f) }
            .drawBehind {
                val isMelted = effects.forBlobRadius(ItemSize.toPx() / 2f) != null
                val home = Offset(size.width / 2f, size.height - (Margin + ButtonSize / 2).toPx())
                fun place(position: Float) = home - Offset(0f, position * ItemStep.toPx())
                for (index in drops.indices.reversed()) {
                    val drop = drops[index]
                    @Suppress("UNUSED_VARIABLE") val redrawTick = drop.tick
                    if (drop.head == 0f && drop.tail == 0f) continue
                    val paint = paints[(index + 1) % paints.size]
                    // The circles that melt look a little smaller than they are
                    val radius = ItemSize.toPx() / 2f / SOLID_SCALE
                    drawStretchedDrop(place(drop.head), place(drop.tail), radius, paint, paint, isMelted)
                }
                drawDrop(paints[0], home, ButtonSize.toPx() / 2f / 0.92f, isMelted)
            }
    )
}

private val ButtonSize = 64.dp

/** Keeps the edge of the button away from that of the layer, where melting would flatten it. */
private val Margin = 8.dp
private val ItemSize = 48.dp
private val ItemStep = 64.dp
private const val STAGGER_MILLIS = 45f
