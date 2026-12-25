package io.github.amjad_awad_allah.lavalamp

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Colors of the liquid and what is behind it. Build it from the colors of the app theme to make the lamp follow
 * light and dark mode, or start from a preset with [LavaLampStyle.toColors].
 *
 * @param blobs Colors handed out to the blobs in turn. Must not be empty. The first also tints the pool at the bottom of the glass bottle, the last the one at the top.
 * @param background Color behind the lamp. Not drawn with [LavaBackground.Transparent].
 * @param chamberBackdrop Tint inside the glass bottle.
 */
@Immutable
class LavaLampColors(
    blobs: List<Color>,
    val background: Color,
    val chamberBackdrop: Color = background
) {
    val blobs: List<Color> = blobs.toList()

    init {
        require(blobs.isNotEmpty()) { "LavaLampColors: blobs must not be empty" }
    }

    override fun equals(other: Any?): Boolean =
        this === other || other is LavaLampColors &&
            blobs == other.blobs && background == other.background && chamberBackdrop == other.chamberBackdrop

    override fun hashCode(): Int = (blobs.hashCode() * 31 + background.hashCode()) * 31 + chamberBackdrop.hashCode()
}

/** The colors of this preset, for example to combine them with another background. */
fun LavaLampStyle.toColors(): LavaLampColors = LavaLampColors(colors, backgroundColor, chamberBackdrop)
