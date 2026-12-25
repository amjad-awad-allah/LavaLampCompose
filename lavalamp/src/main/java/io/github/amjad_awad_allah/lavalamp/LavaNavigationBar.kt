package io.github.amjad_awad_allah.lavalamp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Colors of a [LavaNavigationBar]. [LavaNavigationBarDefaults.colors] derives legible ones from any palette; colors
 * passed here are used as they are.
 *
 * @param container Color of the bar.
 * @param blobs Colors of the liquid behind the selected item. Must not be empty; more than three are ignored.
 * @param selectedContent Color handed to the selected item, which is drawn on the liquid.
 * @param content Color handed to the other items, which are drawn on the [container].
 */
@Immutable
class LavaNavigationBarColors(
    val container: Color,
    blobs: List<Color>,
    val selectedContent: Color,
    val content: Color
) {
    val blobs: List<Color> = blobs.toList()

    init {
        require(blobs.isNotEmpty()) { "LavaNavigationBarColors: blobs must not be empty" }
    }

    override fun equals(other: Any?): Boolean =
        this === other || other is LavaNavigationBarColors && container == other.container && blobs == other.blobs &&
            selectedContent == other.selectedContent && content == other.content

    override fun hashCode(): Int =
        ((container.hashCode() * 31 + blobs.hashCode()) * 31 + selectedContent.hashCode()) * 31 + content.hashCode()
}

/** Default values of [LavaNavigationBar]. */
object LavaNavigationBarDefaults {
    /** Color of the bar when none is given. */
    val ContainerColor: Color = Color(0xFF1B1B2B)

    /**
     * Builds colors from [palette], for example the colors of the app theme. The liquid is darkened or lightened as
     * far as needed for the selected item to stay readable on it.
     *
     * @param container Color of the bar, for example the surface color of the theme. The other items are drawn in
     * black or white on it, whichever is more readable.
     */
    fun colors(
        palette: List<Color> = LavaLampStyle.CYBERPUNK.colors,
        container: Color = ContainerColor
    ): LavaNavigationBarColors = cache.getOrCompute(palette, container) { colors ->
        val selectedContent = legibleContentColor(colors)
        LavaNavigationBarColors(
            container = container,
            blobs = colors.map { it.legibleBehind(selectedContent) },
            selectedContent = selectedContent,
            content = if (contrast(container, Color.White) >= contrast(container, Color.Black)) Color.White else Color.Black
        )
    }

    private val cache = LavaPaletteCache<LavaNavigationBarColors>()
}

/**
 * A bar to switch between the main screens of an app: a drop of liquid flows to the selected item.
 *
 * ```
 * LavaNavigationBar(selectedIndex = tab, itemCount = tabs.size, onItemClick = { tab = it }) { index, contentColor ->
 *     Icon(tabs[index].icon, contentDescription = null, tint = contentColor)
 *     Text(tabs[index].name, color = contentColor)
 * }
 * ```
 *
 * It only draws new frames while the liquid moves. On API 30 and lower the drop has a plain edge.
 *
 * @param selectedIndex Item that the liquid is behind.
 * @param itemCount Number of items. Works best with three to five.
 * @param onItemClick Called with the index of the clicked item, also if it is selected already.
 * @param modifier Use it for the place of the bar and for rounded corners, with `Modifier.clip`.
 * @param colors See [LavaNavigationBarDefaults.colors] for legible colors from a palette.
 * @param contentPadding Space around the items that the bar still colors. Pass
 * `WindowInsets.navigationBars.asPaddingValues()` in an app that draws edge to edge.
 * @param reducedMotion Moves the drop without stretching or swinging, for users who are sensitive to motion. It
 * changes places at once if animations are turned off in the system settings.
 * @param item Icon and label of an item, one below the other. Receives the color to draw them in. An item without a
 * text needs a content description for screen readers.
 */
@Composable
fun LavaNavigationBar(
    selectedIndex: Int,
    itemCount: Int,
    onItemClick: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    colors: LavaNavigationBarColors = LavaNavigationBarDefaults.colors(),
    contentPadding: PaddingValues = PaddingValues(),
    reducedMotion: Boolean = false,
    item: @Composable ColumnScope.(index: Int, contentColor: Color) -> Unit
) {
    require(itemCount > 0) { "LavaNavigationBar: itemCount must be positive (provided: $itemCount)" }
    require(selectedIndex in 0 until itemCount) {
        "LavaNavigationBar: selectedIndex must be from 0 to ${itemCount - 1} (provided: $selectedIndex)"
    }

    val drop = rememberLavaDrop(selectedIndex.toFloat(), reducedMotion)
    Box(modifier.fillMaxWidth().background(colors.container).padding(contentPadding).height(68.dp)) {
        Drop(drop, itemCount, colors.blobs, Modifier.matchParentSize())
        Row(Modifier.matchParentSize().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            repeat(itemCount) { index ->
                val isSelected = index == selectedIndex
                val interactions = remember { MutableInteractionSource() }
                val isFocused by interactions.collectIsFocusedAsState()
                // Changes with the liquid behind the item instead of the click, or it would be unreadable on the way
                val isOnLiquid by remember(drop, index) { derivedStateOf { drop.isNear(index) } }
                val color = if (isOnLiquid) colors.selectedContent else colors.content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(isSelected, interactions, indication = null, role = Role.Tab) { onItemClick(index) }
                        .then(if (isFocused) Modifier.border(2.dp, colors.content, RoundedCornerShape(16.dp)) else Modifier),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item(index, color)
                }
            }
        }
    }
}

@Composable
private fun Drop(drop: LavaDropMotion, itemCount: Int, colors: List<Color>, modifier: Modifier) {
    val effects = remember { LavaEffectCache(LegibleLight) }
    val paints = remember(colors) { List(3) { LavaDropPaint(colors[it % colors.size]) } }
    Box(
        modifier
            .clipToBounds()
            .graphicsLayer { renderEffect = effects.forBlobRadius(size.height * RADIUS) }
            .drawBehind {
                @Suppress("UNUSED_VARIABLE") val redrawTick = drop.tick
                val radius = size.height * RADIUS
                val cell = size.width / itemCount
                val isMelted = effects.forBlobRadius(radius) != null
                // Wider than high if there is room, for labels
                val spread = (cell / 2f - radius).coerceIn(0f, radius * 0.7f)
                fun place(position: Float, shift: Float) = Offset((position + 0.5f) * cell + shift, size.height / 2f)
                scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
                    if (isMelted) {
                        for ((paint, shift) in listOf(paints[1] to -spread, paints[2] to spread, paints[0] to 0f)) {
                            drawStretchedDrop(place(drop.head, shift), place(drop.tail, shift), radius, paint, paint, true)
                        }
                    } else {
                        // Without melting, three drops would look like three circles, so it is one that gets longer
                        drawLine(
                            color = colors[0],
                            start = place(min(drop.head, drop.tail), -spread),
                            end = place(max(drop.head, drop.tail), spread),
                            strokeWidth = 2f * radius * SOLID_SCALE,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
    )
}

private fun LavaDropMotion.isNear(index: Int): Boolean {
    @Suppress("UNUSED_VARIABLE") val movement = tick
    return abs(head - index) < 0.4f || abs(tail - index) < 0.35f
}

private const val RADIUS = 0.42f
